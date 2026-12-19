package br.com.prisonrankup.data;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

/** Recovery copies live in the same world as the authoritative overworld SavedData. */
public final class PlayerProgressFiles {
    static final String PRIMARY = "dimensions/minecraft/overworld/data/prisonrankup/prisonrankup_players.dat";
    private static Path recovery(Path world) { return world.resolve(PRIMARY + ".backup"); }
    private PlayerProgressFiles() {}

    static void requireNewWorld(Path world) {
        if (!Files.notExists(world.resolve(PRIMARY)) || !Files.notExists(recovery(world)))
            throw new IllegalStateException("Sky Prison could not load existing progress. Original files kept at " + world.resolve(PRIMARY));
    }

    private static final class NewerSave extends IllegalStateException {
        NewerSave() { super("This Sky Prison save was written by a newer version."); }
    }

    private static PrisonData read(Path path) throws IOException {
        var data = readPayload(path);
        if (data.getIntOr("schema", 0) > PrisonData.SCHEMA) throw new NewerSave();
        return PrisonData.load(data);
    }

    private static CompoundTag readPayload(Path path) throws IOException {
        try (var input = new BufferedInputStream(Files.newInputStream(path))) {
            input.mark(2);
            boolean compressed = input.read() == 0x1f && input.read() == 0x8b;
            input.reset();
            CompoundTag root = compressed ? NbtIo.readCompressed(input, NbtAccounter.unlimitedHeap()) :
                NbtIo.read(new DataInputStream(input));
            return root.getCompound("data").orElseThrow();
        }
    }

    private static java.util.Set<String> savedBuilds(Path world) throws IOException {
        var map = world.resolve("dimensions/prisonrankup/prison/data/prisonrankup/schematic_world06.dat");
        if (Files.notExists(map)) return java.util.Set.of();
        var builds = new java.util.HashSet<String>();
        for (var entry : readPayload(map).getList("jobs").orElseThrow(() -> new IOException("Missing schematic jobs"))) {
            if (!(entry instanceof CompoundTag job)) throw new IOException("Invalid schematic job");
            var key = job.getString("key").orElseThrow(() -> new IOException("Missing schematic job key"));
            if (key.startsWith("island:") || key.startsWith("plot:")) builds.add(key);
        }
        return builds;
    }

    /** Runs before any level can cache a failed read as an absent registry. */
    public static void prepare(Path world) {
        Path primary = world.resolve(PRIMARY), backup = recovery(world);
        try {
            var builds = savedBuilds(world);
            if (Files.notExists(primary) && Files.notExists(backup)) {
                if (!builds.isEmpty())
                    throw new IllegalStateException("Missing player data for existing Sky Prison builds. Restore the world backup: " + primary);
                return;
            }
            if (!Files.notExists(primary)) {
                PrisonData current;
                try {
                    current = read(primary);
                } catch (NewerSave newer) {
                    throw newer;
                } catch (Exception damaged) {
                    if (Files.notExists(backup))
                        throw new IllegalStateException("Unreadable Sky Prison progress. Restore a world backup. Original kept at " + primary, damaged);
                    restore(primary, backup, builds);
                    return;
                }
                if (!current.hasStartedPlayers() && !builds.isEmpty()) {
                    if (Files.notExists(backup))
                        throw new IllegalStateException("Existing Sky Prison islands have no started profiles. Restore the world backup before continuing: " + primary);
                    restore(primary, backup, builds);
                } else if (!current.coversBuilds(builds)) {
                    throw new IllegalStateException("Sky Prison builds have missing owners. Restore a consistent world backup: " + primary);
                } else if (current.hasStartedPlayers() && Files.notExists(backup)) {
                    copyAtomically(primary, backup);
                }
                return;
            }
            restore(primary, backup, builds);
        } catch (IOException failure) {
            throw new IllegalStateException("Sky Prison could not prepare the player save at " + primary, failure);
        }
    }

    private static void restore(Path primary, Path backup, java.util.Set<String> builds) throws IOException {
        var recovered = read(backup);
        if (!recovered.hasStartedPlayers())
            throw new IllegalStateException("Sky Prison recovery file contains no started players: " + backup);
        if (!recovered.coversBuilds(builds))
            throw new IllegalStateException("Sky Prison checkpoint lacks owners for existing builds. Restore a consistent world backup: " + backup);
        if (Files.exists(primary)) {
            Path damaged = primary.resolveSibling(primary.getFileName() + ".damaged-" + UUID.randomUUID());
            Files.copy(primary, damaged);
        }
        copyAtomically(backup, primary);
        com.mojang.logging.LogUtils.getLogger().warn("Sky Prison restored player progress from {}", backup);
    }

    private static void copyAtomically(Path from, Path to) throws IOException {
        var temporary = Files.createTempFile(to.getParent(), "sky-prison-progress-", ".tmp");
        try {
            Files.copy(from, temporary, StandardCopyOption.REPLACE_EXISTING);
            Files.move(temporary, to, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    public static void checkpoint(MinecraftServer server) {
        if (server.overworld() == null) return;
        var data = server.overworld().getDataStorage().get(PrisonData.TYPE);
        if (data == null || !data.hasStartedPlayers()) return;
        Path destination = recovery(server.getWorldPath(LevelResource.ROOT));
        try {
            Files.createDirectories(destination.getParent());
            var temporary = Files.createTempFile(destination.getParent(), "sky-prison-checkpoint-", ".tmp");
            try {
                var root = new CompoundTag();
                root.put("data", data.save(new CompoundTag()));
                NbtUtils.addCurrentDataVersion(root);
                NbtIo.writeCompressed(root, temporary);
                read(temporary);
                Files.move(temporary, destination, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } finally {
                Files.deleteIfExists(temporary);
            }
        } catch (IOException | RuntimeException failure) {
            // Native world saving must still run if the independent checkpoint cannot be written.
            com.mojang.logging.LogUtils.getLogger().error("Sky Prison could not update recovery copy {}", destination, failure);
        }
    }
}
