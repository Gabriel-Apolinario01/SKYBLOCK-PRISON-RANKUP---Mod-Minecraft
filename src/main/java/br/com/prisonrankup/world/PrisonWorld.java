package br.com.prisonrankup.world;

import java.util.ArrayList;

import java.util.HashMap;

import java.util.Iterator;

import java.util.List;

import java.util.Map;

import java.util.UUID;

import java.util.WeakHashMap;

import net.minecraft.core.BlockPos;

import net.minecraft.core.registries.Registries;

import net.minecraft.network.chat.Component;

import net.minecraft.resources.ResourceKey;

import net.minecraft.resources.Identifier;

import net.minecraft.server.MinecraftServer;

import net.minecraft.server.level.ServerLevel;

import net.minecraft.server.level.ServerPlayer;

import net.minecraft.world.level.Level;

import net.minecraft.world.level.block.Blocks;

import net.minecraft.world.phys.Vec3;

public final class PrisonWorld {

    public static final ResourceKey<Level> KEY = ResourceKey.create(Registries.DIMENSION,

        br.com.prisonrankup.compat.Ids.of("prisonrankup", "prison"));

    public static final int WORK_PER_TICK = 4096;

    public static final long RESET_TICKS = 12_000;

    public static final BlockPos HUB_SPAWN = SchematicCatalog.lobbyArrival();

    public static final List<Mine> MINES = List.of(

        new Mine(0, "Timber Yard", 5, Blocks.OAK_LOG, Blocks.SPRUCE_LOG, Blocks.BIRCH_LOG),

        new Mine(1, "Stone Mine", 9, Blocks.STONE, Blocks.ANDESITE, Blocks.COBBLESTONE),

        new Mine(2, "Coal Mine", 15, Blocks.DEEPSLATE, Blocks.COAL_ORE, Blocks.COAL_BLOCK),

        new Mine(3, "Iron Mine", 24, Blocks.STONE, Blocks.IRON_ORE, Blocks.IRON_BLOCK),

        new Mine(4, "Gold Mine", 38, Blocks.TERRACOTTA, Blocks.GOLD_ORE, Blocks.GOLD_BLOCK),

        new Mine(5, "Redstone Mine", 60, Blocks.DEEPSLATE, Blocks.REDSTONE_ORE, Blocks.REDSTONE_BLOCK),

        new Mine(6, "Lapis Mine", 94, Blocks.CALCITE, Blocks.LAPIS_ORE, Blocks.LAPIS_BLOCK),

        new Mine(7, "Diamond Mine", 145, Blocks.TUFF, Blocks.DIAMOND_ORE, Blocks.DIAMOND_BLOCK),

        new Mine(8, "Emerald Mine", 220, Blocks.MOSSY_COBBLESTONE, Blocks.EMERALD_ORE, Blocks.EMERALD_BLOCK),

        new Mine(9, "Obsidian Mine", 330, Blocks.OBSIDIAN, Blocks.CRYING_OBSIDIAN, Blocks.AMETHYST_BLOCK),

        new Mine(10, "Crystal Vault", 500, Blocks.CALCITE, Blocks.AMETHYST_BLOCK, Blocks.LAPIS_BLOCK),

        new Mine(11, "Copper Foundry", 740, net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(br.com.prisonrankup.compat.Ids.of("minecraft:copper_block")), net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(br.com.prisonrankup.compat.Ids.of("minecraft:exposed_copper")), Blocks.RAW_COPPER_BLOCK),

        new Mine(12, "Ocean Prison", 1100, Blocks.PRISMARINE, Blocks.DARK_PRISMARINE, Blocks.SEA_LANTERN),

        new Mine(13, "Frozen Cells", 1600, Blocks.PACKED_ICE, Blocks.BLUE_ICE, Blocks.QUARTZ_BLOCK),

        new Mine(14, "Desert Tomb", 2350, Blocks.SMOOTH_SANDSTONE, Blocks.CUT_RED_SANDSTONE, Blocks.GOLD_BLOCK),

        new Mine(15, "Nether Forge", 3400, Blocks.NETHERRACK, Blocks.NETHER_GOLD_ORE, Blocks.NETHER_QUARTZ_ORE),

        new Mine(16, "Basalt Works", 4900, Blocks.BASALT, Blocks.POLISHED_BASALT, Blocks.ANCIENT_DEBRIS),

        new Mine(17, "Crimson Keep", 7000, Blocks.CRIMSON_NYLIUM, Blocks.NETHER_WART_BLOCK, Blocks.RED_NETHER_BRICKS));

    private record Destination(String structure, BlockPos position, Integer mineRank, float yaw) {}

    private static final Map<MinecraftServer, Map<UUID, Destination>> WAITING = new WeakHashMap<>();

    private PrisonWorld() {}

    public static ServerLevel level(MinecraftServer server) { return server.getLevel(KEY); }

    public static List<String> mapUpdateStatus(MinecraftServer server) {

        var level = level(server); if (level == null) return List.of("Sky Prison realm is unavailable.");

        return SchematicWorldData.get(level).jobs.entrySet().stream().map(e -> e.getKey() + ": " +

            (!e.getValue().error.isEmpty() ? e.getValue().error : e.getValue().complete ? "Ready" : progress(e.getKey(), e.getValue()))).toList();

    }

    private static String progress(String key, SchematicWorldData.Job job) {

        int size = SchematicGeneration.definition(key).nonAir() - SchematicGeneration.definition(key).markers().size();

        return (job.checked < size ? "Checking " + job.checked * 100L / size : "Building " + job.cursor * 100L / size) + "%";

    }

    public static void enter(ServerPlayer player) { request(player, "hub", HUB_SPAWN, null, SchematicCatalog.lobbyYaw()); }

    public static void prepareStart(MinecraftServer server) {

        var level = level(server); if (level != null) SchematicWorldData.get(level).request("hub");

    }

    public static void goMine(ServerPlayer player, int rank) {

        br.com.prisonrankup.core.Balance.rankName(rank);

        if (rank > br.com.prisonrankup.data.PrisonData.get(player.level()).profile(player).rank)

            throw new IllegalArgumentException("This mine requires Rank " + (char)('A' + rank) + ".");

        request(player, "mine:" + rank, MINES.get(rank).spawn(), rank, SchematicCatalog.mine(rank).arrivalYaw());

    }

    public static BlockPos plotCenter(int id) { return SchematicCatalog.plotOrigin(id).offset(29, 129, 29); }

    public static BlockPos plotSpawn(int id) { return SchematicCatalog.plotOrigin(id).offset(SchematicCatalog.get("plot").marker("plot", "arrival").local()); }

    public static void goPlot(ServerPlayer player, int id) {
        if(!br.com.prisonrankup.core.PlotPurchases.owns(br.com.prisonrankup.data.PrisonData.get(player.level()).profile(player),id))throw new IllegalArgumentException("You do not own this Plot.");
        request(player, "plot:" + id, plotSpawn(id), null, SchematicCatalog.get("plot").marker("plot", "arrival").yaw());

    }

    /** Retained for legacy recovery geometry only. New gameplay uses plotCenter. */

    public static int plotBaseZ(int id) { SchematicCatalog.plotOrigin(id); return 256 + id * 128; }

    public static void expandPlot(ServerPlayer player) {

        var p = br.com.prisonrankup.data.PrisonData.get(player.level()).profile(player);

        var level = level(player.level().getServer()); if (level != null&&!p.primaryPlotDeleted) SchematicWorldData.get(level).request("plot:" + p.plotId);

    }

    public static BlockPos bossSpawn(int id) { return SchematicCatalog.arenaOrigin(id).offset(46, 18, 46); }

    public static BlockPos arenaArrival(int id) { return SchematicCatalog.arenaOrigin(id).offset(SchematicCatalog.get("arena").marker("arena", "arrival").local()); }

    public static void goArena(ServerPlayer player, int id) {

        request(player, "arena:" + id, arenaArrival(id), null, SchematicCatalog.get("arena").marker("arena", "arrival").yaw());

    }

    public static boolean newArena(int id) {

        var server = net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer();

        return server != null && isArenaReady(server, id);

    }

    public static void finishLegacyArena(MinecraftServer server, int id) {

        // Keep the old cleanup request recoverable; importing an old build requires the migration workflow.

        var level = level(server); if (level != null) PrisonWorldData.get(level).request("deep_finish:" + id);

    }

    public static boolean isBossArea(BlockPos pos, int id) {

        var origin = SchematicCatalog.arenaOrigin(id); int x = pos.getX() - origin.getX(), z = pos.getZ() - origin.getZ();

        return x >= 2 && x <= 90 && z >= 2 && z <= 90 && pos.getY() >= origin.getY() + 10 && pos.getY() <= origin.getY() + 55;

    }

    public static boolean isArenaReady(MinecraftServer server, int id) { var level = level(server); return level != null && SchematicWorldData.get(level).ready("arena:" + id); }

    public static boolean isPlotReady(MinecraftServer server, int id) { var level = level(server); return level != null && SchematicWorldData.get(level).ready("plot:" + id); }

    public static boolean isHubReady(MinecraftServer server) { var level = level(server); return level != null && SchematicWorldData.get(level).ready("hub"); }

    public static void goService(ServerPlayer player, BlockPos pos) {

        float yaw = br.com.prisonrankup.npc.NpcServices.ALL.stream().filter(s -> s.visitor().equals(pos)).map(s -> SchematicCatalog.visitorYaw(s.id())).findFirst().orElse(0F);

        request(player, "hub", pos, null, yaw);

    }

    public static boolean isPlotBuild(ServerPlayer player, BlockPos pos, int id) {

        if (!player.level().dimension().equals(KEY) || !isPlotReady(player.level().getServer(), id)) return false;

        var profile = br.com.prisonrankup.data.PrisonData.get(player.level()).profile(player);

        var center = plotCenter(id);

        return br.com.prisonrankup.core.PlotPurchases.owns(profile,id) && Math.abs(pos.getX() - center.getX()) <= 27 && Math.abs(pos.getZ() - center.getZ()) <= 27 && pos.getY() > SchematicCatalog.plotOrigin(id).getY() && pos.getY() <= 240 && !player.level().getBlockState(pos).is(Blocks.BEDROCK);
    }
    public static void goIsland(ServerPlayer player){
        int id=br.com.prisonrankup.data.PrisonData.get(player.level()).profile(player).plotId;
        request(player,"island:"+id,islandSpawn(id),null,islandYaw());
    }
    public static BlockPos islandSpawn(int id) { return SchematicCatalog.islandOrigin(id).offset(SchematicCatalog.get("island").marker("island","arrival").local()); }
    public static float islandYaw() { return SchematicCatalog.get("island").marker("island","arrival").yaw(); }
    public static void cancelPending(ServerPlayer player) {
        var pending = WAITING.get(player.level().getServer());
        if (pending != null) pending.remove(player.getUUID());
    }
    private static int readyIslandId(ServerLevel level,BlockPos pos){
        if(!level.dimension().equals(KEY))return -1;
        int col=Math.floorDiv(pos.getX()+12000000+4095,8192),row=Math.floorDiv(pos.getZ()+12000000+4095,8192);
        if(col<0||col>=512||row<0||row*512+col>200000)return -1;
        int id=row*512+col;var origin=SchematicCatalog.islandOrigin(id);
        boolean inside = Math.abs((long)pos.getX()-origin.getX())<=4095 && Math.abs((long)pos.getZ()-origin.getZ())<=4095;
        return inside && SchematicWorldData.get(level).ready("island:"+id) ? id : -1;
    }
    public static boolean isIslandArea(ServerLevel level,BlockPos pos){
        return readyIslandId(level,pos) >= 0;
    }
    public static boolean islandTreesLocked(ServerLevel level,BlockPos pos){
        int island = readyIslandId(level,pos);
        return island >= 0 && !br.com.prisonrankup.data.PrisonData.get(level).islandTreesUnlocked(island);
    }
    public static boolean onIsland(ServerPlayer player,BlockPos pos){
        if(!player.level().dimension().equals(KEY))return false;
        int id=br.com.prisonrankup.data.PrisonData.get(player.level()).profile(player).plotId;var at=SchematicCatalog.islandOrigin(id);
        return Math.abs((long)pos.getX()-at.getX())<=4095&&Math.abs((long)pos.getZ()-at.getZ())<=4095;
    }
    public static boolean isOwnedBuild(ServerPlayer player,BlockPos pos) {
        if(onIsland(player,pos)&&SchematicWorldData.get(player.level()).ready("island:"+br.com.prisonrankup.data.PrisonData.get(player.level()).profile(player).plotId))return !player.level().getBlockState(pos).is(Blocks.BEDROCK);
        return br.com.prisonrankup.core.PlotPurchases.owned(br.com.prisonrankup.data.PrisonData.get(player.level()).profile(player)).stream().anyMatch(id->isPlotBuild(player,pos,id));
    }
    public static Mine mineAt(BlockPos pos) {

        int rank = Math.floorDiv(pos.getX() - 4096, 4096);

        if (rank < 0 || rank >= MINES.size()) return null;

        var mine = MINES.get(rank); return mine.contains(pos) ? mine : null;

    }

    public static boolean canMine(ServerLevel level, BlockPos pos) {

        if (!level.dimension().equals(KEY)) return false;

        var mine = mineAt(pos); if (mine == null) return false;

        var state = SchematicWorldData.get(level).mines.get(mine.rank());

        return state != null && state.cursor == -1 && state.natural.get(mine.index(pos)) && mine.value(level.getBlockState(pos)) > 0;

    }

    public static boolean consume(ServerLevel level, BlockPos pos) {

        if (!canMine(level, pos)) return false; invalidate(level, pos); return true;

    }

    public static void invalidate(ServerLevel level, BlockPos pos) {

        if (!level.dimension().equals(KEY)) return;

        var mine = mineAt(pos); if (mine == null) return;

        var data = SchematicWorldData.get(level); var state = data.mines.get(mine.rank());

        if (state != null) { state.natural.clear(mine.index(pos)); data.setDirty(); }

    }

    private static void request(ServerPlayer player, String key, BlockPos target, Integer mineRank, float yaw) {

        var level = level(player.level().getServer());

        if (level == null) throw new IllegalArgumentException("Sky Prison realm is unavailable. Check your installation.");

        if(key.startsWith("plot:")&&PlotDeletion.retired(level,Integer.parseInt(key.substring(5))))throw new IllegalArgumentException("This Plot was deleted.");
        var data = SchematicWorldData.get(level); data.request(key);

        var destination = new Destination(key, target, mineRank, yaw);

        var pending = WAITING.computeIfAbsent(player.level().getServer(), ignored -> new HashMap<>());

        if (ready(data, destination)) { pending.remove(player.getUUID()); teleport(player, level, target, yaw); }

        else {

            var job = data.jobs.get(key);

            if (!job.error.isEmpty()) throw new IllegalArgumentException("Area generation paused: " + job.error);

            pending.put(player.getUUID(), destination);

            player.sendSystemMessage(Component.literal("Preparing your destination. You will arrive when it is ready."));

        }

    }

    private static boolean ready(SchematicWorldData data, Destination destination) {

        if (!data.ready(destination.structure())) return false;

        if (destination.mineRank() == null) return true;

        var state = data.mines.get(destination.mineRank()); return state != null && state.cursor == -1;

    }

    private static void teleport(ServerPlayer player, ServerLevel level, BlockPos target, float yaw) {

        player.teleportTo(level, target.getX() + .5, target.getY(), target.getZ() + .5, java.util.Set.of(), yaw, 0, true);

        player.setDeltaMovement(Vec3.ZERO); player.fallDistance = 0;

    }

    public static void tick(MinecraftServer server) {

        var level = level(server); if (level == null) return;

        var data = SchematicWorldData.get(level);

        long deadline = System.nanoTime() + 6_000_000;

        int budget = WORK_PER_TICK;

        for (var entry : data.mines.entrySet()) {

            if (budget <= 0 || System.nanoTime() >= deadline) break;

            var mine = MINES.get(entry.getKey()); var state = entry.getValue();

            var spawn = mine.spawn();

            boolean nearby = level.players().stream().anyMatch(p -> p.distanceToSqr(spawn.getX(), spawn.getY(), spawn.getZ()) < 128 * 128);

            if (state.cursor == -1 && nearby && (state.natural.cardinality() <= mine.volume() / 4 || level.getGameTime() >= state.nextReset)) beginRefill(level, mine, state);

            if (state.cursor < 0) continue;

            var future = SchematicTemplate.request(SchematicCatalog.mine(mine.rank()).id());

            if (!future.isDone()) continue;

            var template = future.join();
            SchematicGeneration.holdMine(level, mine);

            while (state.cursor < mine.volume() && budget > 0 && System.nanoTime() < deadline) {

                var pos = mine.position(state.cursor);

                if (!SchematicGeneration.chunkReady(level, pos)) break;

                // Preserve every original ladder, bedrock support and light inside the supplied pit.

                if (template.originalAir(pos.subtract(mine.origin()))) {

                    level.setBlock(pos, mine.material(state.cursor, state.cycle), 2 | 16 | 32); state.natural.set(state.cursor);

                }

                state.cursor++; budget--;

            }

            if (state.cursor == mine.volume()) {
                state.cursor = -1; state.nextReset = level.getGameTime() + RESET_TICKS;
                SchematicGeneration.releaseMine(level, mine);
                org.slf4j.LoggerFactory.getLogger(PrisonWorld.class).info("Sky Prison mine {} filled: {} natural blocks", (char)('A'+mine.rank()), state.natural.cardinality());
            }
            data.setDirty();
            break; // Finish one refill before loading another distant mine.

        }

        PlotDeletion.tick(level);
        budget=PlotBoundary.tick(level,data,budget,deadline);
        SchematicGeneration.tick(level, data, budget, deadline);

        var pending = WAITING.get(server);

        if (pending != null) {

            var iterator = pending.entrySet().iterator();

            while (iterator.hasNext()) {

                var entry = iterator.next(); var player = server.getPlayerList().getPlayer(entry.getKey());

                if (player == null) { iterator.remove(); continue; }
                if (!player.isAlive() || player.isRemoved()) { iterator.remove(); continue; }

                var destination = entry.getValue(); var job = data.jobs.get(destination.structure());

                if(job==null){iterator.remove();continue;}
                if (ready(data, destination)) { teleport(player, level, destination.position(), destination.yaw()); iterator.remove(); }

                else if (!job.error.isEmpty()) { player.sendSystemMessage(Component.literal("Area generation paused: " + job.error)); iterator.remove(); }

                else if (server.getTickCount() % 20 == 0) player.sendSystemMessage(Component.literal(job.complete ? destination.mineRank()==null ? "Finishing Plot walls..." : "Filling your mine: " + Math.min(100, data.mines.get(destination.mineRank()).cursor * 100L / MINES.get(destination.mineRank()).volume()) + "%" : progress(destination.structure(), job)), true);

            }

        }

        for (var player : new ArrayList<>(level.players())) {
            if (!player.isAlive() || player.isRemoved()) continue;

            if(data.ready("hub")&&SchematicCatalog.previousLobbyContains(player.blockPosition()))teleport(player,level,HUB_SPAWN,SchematicCatalog.lobbyYaw());

            if(player.getY()<level.getMinY()){if(onIsland(player,player.blockPosition()))goIsland(player);else if(data.ready("hub"))teleport(player,level,HUB_SPAWN,SchematicCatalog.lobbyYaw());}

            for (var entry : data.mines.entrySet()) {

                var mine = MINES.get(entry.getKey());

                if (entry.getValue().cursor >= 0 && mine.containsPlayer(player.blockPosition())) teleport(player, level, mine.spawn(), SchematicCatalog.mine(mine.rank()).arrivalYaw());

            }

            var occupied = MINES.stream().filter(m->{var o=m.origin();var d=SchematicCatalog.mine(m.rank()).dimensions();return player.getX()>=o.getX()-48&&player.getX()<=o.getX()+d[0]+48&&player.getZ()>=o.getZ()-48&&player.getZ()<=o.getZ()+d[2]+48;}).findFirst().orElse(null);

            if (occupied != null && occupied.rank() > br.com.prisonrankup.data.PrisonData.get(level).profile(player).rank){data.request("hub");if(data.ready("hub"))teleport(player, level, HUB_SPAWN, SchematicCatalog.lobbyYaw());else goIsland(player);}

        }

    }

    private static void beginRefill(ServerLevel level, Mine mine, PrisonWorldData.MineState state) {

        for (var player : level.players()) if (player.isAlive() && !player.isRemoved() && mine.containsPlayer(player.blockPosition())) {

            teleport(player, level, mine.spawn(), SchematicCatalog.mine(mine.rank()).arrivalYaw());

            player.sendSystemMessage(Component.literal("Mine " + (char)('A' + mine.rank()) + " is resetting."));

        }

        state.natural.clear(); state.cursor = 0; state.cycle++;

    }

}
