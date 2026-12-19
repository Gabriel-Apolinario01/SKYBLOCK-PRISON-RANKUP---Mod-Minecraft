package br.com.prisonrankup.world;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.status.ChunkStatus;

/** Resumable sparse placement: preflight, asynchronous chunk loading, then bounded server-thread writes. */
public final class SchematicGeneration {
    private static final net.neoforged.neoforge.registries.DeferredRegister<net.minecraft.server.level.TicketType> TICKETS =
        net.neoforged.neoforge.registries.DeferredRegister.create(net.minecraft.core.registries.Registries.TICKET_TYPE, "prisonrankup");
    private static final java.util.function.Supplier<net.minecraft.server.level.TicketType> GENERATION = TICKETS.register("generation",
        () -> new net.minecraft.server.level.TicketType(200, net.minecraft.server.level.TicketType.FLAG_LOADING | net.minecraft.server.level.TicketType.FLAG_KEEP_DIMENSION_ACTIVE));
    public static void register(net.neoforged.bus.api.IEventBus bus) { TICKETS.register(bus); }
    static SchematicCatalog.Definition definition(String key) {
        if (key.equals("hub")) return SchematicCatalog.get("lobby");
        if(key.startsWith("island:")){SchematicCatalog.islandOrigin(number(key));return SchematicCatalog.get("island");}
        if (key.startsWith("mine:")) return SchematicCatalog.mine(number(key));
        if (key.startsWith("plot:")) { SchematicCatalog.plotOrigin(number(key)); return SchematicCatalog.get("plot"); }
        if (key.startsWith("arena:")) { SchematicCatalog.arenaOrigin(number(key)); return SchematicCatalog.get("arena"); }
        throw new IllegalArgumentException("Unknown generation job: " + key);
    }
    static BlockPos origin(String key) {
        if (key.equals("hub")) return SchematicCatalog.lobbyOrigin();
        if(key.startsWith("island:"))return SchematicCatalog.islandOrigin(number(key));
        if (key.startsWith("mine:")) return SchematicCatalog.mineOrigin(number(key));
        if (key.startsWith("plot:")) return SchematicCatalog.plotOrigin(number(key));
        if (key.startsWith("arena:")) return SchematicCatalog.arenaOrigin(number(key));
        throw new IllegalArgumentException("Unknown generation job: " + key);
    }
    private static int number(String key) { return Integer.parseInt(key.substring(key.indexOf(':') + 1)); }
    public static boolean chunkReady(ServerLevel level, BlockPos at) {
        var source = level.getChunkSource();
        source.addTicketWithRadius(GENERATION.get(), new net.minecraft.world.level.ChunkPos(at.getX()>>4,at.getZ()>>4), 0);
        if (source.hasChunk(at.getX() >> 4, at.getZ() >> 4)) return true;
        source.getChunkFuture(at.getX() >> 4, at.getZ() >> 4, ChunkStatus.FULL, true);
        return false;
    }
    /** Keep the whole pit available while the saved, layer-based refill cursor advances. */
    static void holdMine(ServerLevel level, Mine mine) {
        var source = level.getChunkSource();
        for (int x=mine.minimum().getX()>>4;x<=mine.maximum().getX()>>4;x++)
            for (int z=mine.minimum().getZ()>>4;z<=mine.maximum().getZ()>>4;z++) {
                source.addTicketWithRadius(GENERATION.get(), new net.minecraft.world.level.ChunkPos(x,z), 0);
                if (!source.hasChunk(x,z)) source.getChunkFuture(x,z,ChunkStatus.FULL,true);
            }
    }
    static void releaseMine(ServerLevel level, Mine mine) {
        for (int x=mine.minimum().getX()>>4;x<=mine.maximum().getX()>>4;x++)
            for (int z=mine.minimum().getZ()>>4;z<=mine.maximum().getZ()>>4;z++)
                level.getChunkSource().removeTicketWithRadius(GENERATION.get(),new net.minecraft.world.level.ChunkPos(x,z),0);
    }
    static int tick(ServerLevel level, SchematicWorldData data, int budget, long deadline) {
        for (var entry : data.jobs.entrySet()) {
            var job = entry.getValue();
            if (job.complete || !job.error.isEmpty()) continue;
            long started = System.nanoTime();
            try {
                var future = SchematicTemplate.request(definition(entry.getKey()).id());
                if (!future.isDone()) break;
                var template = future.join(); template.resolve(level);
                var origin = origin(entry.getKey());
                while (budget > 0 && System.nanoTime() < deadline) {
                    boolean checking = job.checked < template.size();
                    int cursor = checking ? job.checked : job.cursor;
                    if (cursor == template.size()) {
                        validateArrivals(level, entry.getKey());
                        job.complete = true;
                        if (entry.getKey().startsWith("mine:")) {
                            var state = new PrisonWorldData.MineState(); state.cursor = 0; state.cycle = 1;
                            data.mines.put(number(entry.getKey()), state);
                        }
                        break;
                    }
                    BlockPos pos = template.position(cursor, origin);
                    if (!chunkReady(level, pos)) break;
                    if (checking) {
                        var existing = level.getBlockState(pos);
                        boolean respawnAnchor = entry.getKey().startsWith("island:")
                            && pos.equals(PrisonWorld.islandSpawn(number(entry.getKey())).below())
                            && existing.is(net.minecraft.world.level.block.Blocks.BEDROCK) && template.matchesState(cursor, existing);
                        if (!existing.isAir() && !respawnAnchor) throw new IllegalStateException("Existing block at " + pos.toShortString() + "; structure preserved, generation paused.");
                        job.checked++;
                    } else { template.place(level, job.cursor, origin); job.cursor++; }
                    budget--;
                }
            } catch (RuntimeException failure) {
                job.error = failure.getMessage() == null ? failure.getClass().getSimpleName() : failure.getMessage();
                org.slf4j.LoggerFactory.getLogger(SchematicGeneration.class).error("Sky Prison generation paused: {}", entry.getKey(), failure);
            }
            job.workNanos += System.nanoTime() - started; data.setDirty();
            break; // One decoded template and one active structure at a time.
        }
        return budget;
    }
    private static void validateArrivals(ServerLevel level, String key) {
        var definition = definition(key); var origin = origin(key);
        for (var marker : definition.markers()) {
            var feet = origin.offset(marker.local());
            if (!level.getBlockState(feet).isAir() || !level.getBlockState(feet.above()).isAir() ||
                level.getBlockState(feet.below()).getCollisionShape(level, feet.below()).isEmpty())
                throw new IllegalStateException("Unsafe " + marker.role() + " marker: " + marker.id());
        }
        if (key.startsWith("mine:")) {
            var feet = origin.offset(definition.mineArrival());
            if (!level.getBlockState(feet).isAir() || !level.getBlockState(feet.above()).isAir() ||
                level.getBlockState(feet.below()).getCollisionShape(level, feet.below()).isEmpty())
                throw new IllegalStateException("Unsafe mine arrival: " + key);
        }
    }
}
