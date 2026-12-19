package br.com.prisonrankup.world;

import br.com.prisonrankup.data.PrisonData;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.level.storage.LevelData;
import net.minecraft.world.phys.Vec3;

/** Resolve the destination before vanilla constructs the respawned player and sends its dimension. */
public final class IslandRespawn {
    private IslandRespawn() {}

    public static void setDefault(ServerPlayer player) {
        var profile = PrisonData.get(player.level()).profile(player);
        player.setRespawnPosition(new ServerPlayer.RespawnConfig(
            LevelData.RespawnData.of(PrisonWorld.KEY, PrisonWorld.islandSpawn(profile.plotId), PrisonWorld.islandYaw(), 0F), true), false);
    }

    /** Migrate old saves without replacing a bed, anchor or command-set respawn point. */
    public static void installIfMissing(ServerPlayer player) {
        if (PrisonData.get(player.level()).profile(player).initialized && player.getRespawnConfig() == null) setDefault(player);
    }

    public static boolean usesIslandDefault(ServerPlayer player) {
        var profile = PrisonData.get(player.level()).profile(player);
        var config = player.getRespawnConfig();
        return profile.initialized && config != null && config.forced()
            && config.respawnData().dimension().equals(PrisonWorld.KEY)
            && config.respawnData().pos().equals(PrisonWorld.islandSpawn(profile.plotId));
    }

    /** Short-lived asynchronous tickets overlap chunk loading with the death screen. */
    public static void prepare(ServerPlayer player) {
        if (!PrisonData.get(player.level()).profile(player).initialized) return;
        var server = player.level().getServer();
        var config = player.getRespawnConfig();
        var island = PrisonWorld.level(server);
        if (island != null) warm(island, PrisonWorld.islandSpawn(PrisonData.get(player.level()).profile(player).plotId));
        if (config != null && !usesIslandDefault(player)) {
            var bedLevel = server.getLevel(config.respawnData().dimension());
            if (bedLevel != null) warm(bedLevel, config.respawnData().pos());
        }
    }

    private static void warm(ServerLevel level, BlockPos feet) {
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++)
            SchematicGeneration.chunkReady(level, feet.offset(x * 16, 0, z * 16));
    }

    /** Null leaves uninitialized players (or an unavailable realm) on the vanilla path. */
    public static TeleportTransition fallback(ServerPlayer player, TeleportTransition.PostTeleportTransition post, boolean missingBed) {
        var profile = PrisonData.get(player.level()).profile(player);
        if (!profile.initialized) return null;
        var level = PrisonWorld.level(player.level().getServer());
        if (level == null) return null;
        var feet = PrisonWorld.islandSpawn(profile.plotId);
        SchematicWorldData.get(level).request("island:" + profile.plotId);
        // This is the schematic's single permanent support. It also makes a death during
        // first-time generation safe; the importer accepts only this exact bedrock cell.
        if (level.getBlockState(feet.below()).isAir()) level.setBlock(feet.below(), Blocks.BEDROCK.defaultBlockState(), 3);
        var position = safePosition(level, feet);
        PrisonWorld.cancelPending(player);
        installIfMissing(player);
        return new TeleportTransition(level, position, Vec3.ZERO, PrisonWorld.islandYaw(), 0F,
            missingBed, false, java.util.Set.of(), post);
    }

    private static Vec3 safePosition(ServerLevel level, BlockPos feet) {
        // Keep player builds intact. If the marker is obstructed, find a safe surface
        // above it, with vanilla collision/danger checks instead of deleting blocks.
        for (int y = feet.getY(); y < level.getMaxY() - 1; y++) {
            var safe = DismountHelper.findSafeDismountLocation(EntityTypes.PLAYER, level, feet.atY(y), true);
            if (safe != null) return safe;
        }
        for (int radius = 1; radius <= 3; radius++) for (int x = -radius; x <= radius; x++) for (int z = -radius; z <= radius; z++) {
            if (Math.max(Math.abs(x), Math.abs(z)) != radius) continue;
            for (int y = feet.getY(); y < level.getMaxY() - 1; y++) {
                var safe = DismountHelper.findSafeDismountLocation(EntityTypes.PLAYER, level, feet.offset(x, 0, z).atY(y), true);
                if (safe != null) return safe;
            }
        }
        throw new IllegalStateException("No safe respawn space near your Island bedrock.");
    }
}
