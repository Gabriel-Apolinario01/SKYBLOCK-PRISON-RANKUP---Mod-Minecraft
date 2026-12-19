package br.com.prisonrankup.data;

import br.com.prisonrankup.core.PlayerProfile;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;
import java.util.HashMap;
import java.util.Map;
import java.nio.charset.StandardCharsets;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.level.storage.LevelResource;

/** Save-scoped authority, deliberately anchored to the always-loaded overworld. */
public final class PrisonData extends SavedData {
    public static final int SCHEMA = 2;
    static final SavedDataType<PrisonData> TYPE = br.com.prisonrankup.compat.SaveTypes.of(
        "prisonrankup_players", PrisonData::new, PrisonData::load, data -> data.save(new CompoundTag()));
    public static final Gson JSON = new GsonBuilder().disableHtmlEscaping().create();
    private final Map<String, PlayerProfile> players = new HashMap<>();
    private int nextPlot;

    public static PrisonData get(ServerLevel level) {
        var server = level.getServer();
        var storage = server.overworld().getDataStorage();
        var data = storage.get(TYPE);
        if (data != null) return data;
        // Minecraft also returns null on a read error. Never allocate a new prison over an existing file.
        PlayerProgressFiles.requireNewWorld(server.getWorldPath(LevelResource.ROOT));
        data = new PrisonData();
        storage.set(TYPE, data);
        return data;
    }
    public boolean islandTreesUnlocked(int islandId) {
        return players.values().stream().anyMatch(p -> p.plotId == islandId && p.initialized
            && br.com.prisonrankup.farm.CropEconomy.unlocked(p, "trees"));
    }
    boolean hasStartedPlayers() { return players.values().stream().anyMatch(p -> p.initialized); }

    boolean coversBuilds(java.util.Set<String> builds) {
        var missing = new java.util.HashSet<>(builds);
        for (var profile : players.values()) {
            // A visitor may have an island reserved before starting their prison.
            missing.remove("island:" + profile.plotId);
            for (int plot : br.com.prisonrankup.core.PlotPurchases.owned(profile))
                missing.remove("plot:" + plot);
        }
        return missing.isEmpty();
    }
    public PlayerProfile profile(ServerPlayer player) {
        String id = player.getUUID().toString();
        PlayerProfile profile = players.get(id);
        if (profile == null) {
            profile = new PlayerProfile();
            profile.rankRevision=6;profile.toolRevision=8;profile.spawnerStorageRevision=1;
            profile.plotId = nextPlot++;
            players.put(id, profile);
            setDirty();
        }
        return profile;
    }
    public static PrisonData load(CompoundTag tag) {
        int version = tag.getIntOr("schema",0);
        if (version < 1 || version > SCHEMA) {
            throw new IllegalStateException("Sky Prison: incompatible player schema: " + version + ". Restore a backup or use the matching mod version.");
        }
        PrisonData result = new PrisonData();
        result.nextPlot = tag.getIntOr("nextPlot",0);
        CompoundTag all = tag.getCompound("players").orElseThrow(() -> new IllegalStateException("Missing Sky Prison player registry."));
        for (String id : all.keySet()) {
            java.util.UUID.fromString(id);
            String json = version == 1 ? all.getString(id).orElseThrow() :
                new String(all.getByteArray(id).orElseThrow(), StandardCharsets.UTF_8);
            var fields = com.google.gson.JsonParser.parseString(json).getAsJsonObject();
            if (!fields.has("initialized") || !fields.has("plotId"))
                throw new IllegalStateException("Incomplete Sky Prison player profile: " + id);
            PlayerProfile profile = JSON.fromJson(fields, PlayerProfile.class);
            if (profile == null || profile.money < 0 || profile.tokens < 0 || profile.gems < 0
                || profile.rank < 0 || profile.rank > 25 || profile.prestige < 0 || profile.plotId < 0) {
                throw new IllegalStateException("Sky Prison: invalid player data for UUID " + id + "; restore a backup.");
            }
            result.players.put(id, profile);
            // Additive schema-1 migration: old profiles had no lifetime pet counter.
            if(!fields.has("petsObtained")&&profile.pets!=null)
                profile.petsObtained=profile.pets.size();
            if(profile.enchants!=null&&profile.enchants.containsKey("unbreaking")) {
                int old=profile.enchants.remove("unbreaking");
                if(old<0||old>10)throw new IllegalArgumentException("Invalid legacy Unbreaking level.");
                profile.refundTokens+=50L*old*(old+1)*(2L*old+1)/6;
            }
            profile.pickaxeWear=0;
            if(!fields.has("farmEconomyRevision")){
                // Legacy modules were always planted. Preserve that crop and its saved maturity once.
                profile.farmPlanted.addAll(profile.farmLevels.keySet());profile.farmEconomyRevision=1;
                result.setDirty();
            }
            if(profile.automations!=null&&profile.automations.remove("auto_repair")){profile.enabledAutomation.remove("auto_repair");profile.refundMoney+=10000;}
            br.com.prisonrankup.core.Ranks.migrate(profile);
            br.com.prisonrankup.equipment.ToolProgression.migrate(profile);profile.validate();
            if(br.com.prisonrankup.spawner.SpawnerStorage.migrate(profile))result.setDirty();
            result.nextPlot = Math.max(result.nextPlot, profile.plotId + 1);
            for(int plot:profile.additionalPlots)result.nextPlot=Math.max(result.nextPlot,plot+1);
        }
        var owners = new java.util.HashSet<Integer>();
        for (var profile : result.players.values()) {
            // Deleting the primary Plot never releases its island ID.
            if (!owners.add(profile.plotId)) throw new IllegalStateException("Duplicate island ID: " + profile.plotId);
            for (int plot : profile.additionalPlots)
                if (!owners.add(plot)) throw new IllegalStateException("Duplicate Plot ID: " + plot);
        }
        if (version != SCHEMA) result.setDirty();
        return result;
    }
    public int buyPlot(ServerPlayer player) {
        var p=profile(player);br.com.prisonrankup.core.PlotPurchases.validatePurchase(p);
        if(nextPlot>200000)throw new IllegalArgumentException("No free Plot IDs remain.");
        long cost=br.com.prisonrankup.core.PlotPurchases.price(p);int id=nextPlot;
        p.money-=cost;p.additionalPlots.add(id);nextPlot++;setDirty();return id;
    }
    public void commit(ServerPlayer player, PlayerProfile expected, PlayerProfile replacement) {
        String id=player.getUUID().toString();
        if(players.get(id)!=expected)throw new IllegalStateException("Player transaction changed during commit.");
        replacement.validate();players.put(id,replacement);setDirty();
    }
    public CompoundTag save(CompoundTag tag) {
        tag.putInt("schema", SCHEMA);
        tag.putInt("nextPlot", nextPlot);
        CompoundTag all = new CompoundTag();
        players.forEach((id, profile) -> all.putByteArray(id, JSON.toJson(profile).getBytes(StandardCharsets.UTF_8)));
        tag.put("players", all);
        return tag;
    }
}
