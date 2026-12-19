package br.com.prisonrankup.world;

import java.util.BitSet;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/** Structure cursors and the provenance of every reward-bearing mine block. */
final class PrisonWorldData extends SavedData {
    static final int SCHEMA = 1;
    final Map<String, Integer> structures = new LinkedHashMap<>();
    final Map<Integer, MineState> mines = new LinkedHashMap<>();
    int mapRevision=9;
    static final class MineState {
        final BitSet natural = new BitSet(Mine.VOLUME);
        int cursor = -1;
        int cycle;
        long nextReset;
    }
    static PrisonWorldData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(br.com.prisonrankup.compat.SaveTypes.of("prisonrankup_world",PrisonWorldData::new,PrisonWorldData::load,data->data.save(new CompoundTag())));
    }
    boolean ready(String key) { return structures.getOrDefault(key, 0) == -1; }
    void request(String key) {
        if (!structures.containsKey(key)) { structures.put(key, 0); setDirty(); }
    }
    static PrisonWorldData load(CompoundTag tag) {
        PrisonWorldData data = new PrisonWorldData();
        int schema = tag.getIntOr("schema",0);
        if (schema > SCHEMA) throw new IllegalStateException("PRISON world schema " + schema + " is newer than " + SCHEMA);
        CompoundTag structures = tag.getCompoundOrEmpty("structures");
        // Compound keys have no stable order. A reopened migration must finish its old
        // blueprint before applying the next revision's before/after journal.
        for (var saved : tag.getListOrEmpty("structureOrder")) {
            String key=saved.asString().orElseThrow();
            if(structures.contains(key))data.structures.put(key,structures.getIntOr(key,0));
        }
        structures.keySet().stream().sorted(java.util.Comparator.comparingInt(PrisonWorldData::generationOrder).thenComparing(java.util.Comparator.naturalOrder()))
            .forEach(key->data.structures.putIfAbsent(key,structures.getIntOr(key,0)));
        data.mapRevision=tag.contains("mapRevision")?tag.getIntOr("mapRevision",0):2;
        boolean upgradePalette=data.mapRevision<3;
        if(upgradePalette) {
            if(data.structures.containsKey("hub"))data.structures.put("hub",0);
            for(String key:java.util.List.copyOf(data.structures.keySet())) {
                if(key.startsWith("plot:"))data.request("house_removal:"+key.substring(5));
                if(key.startsWith("mine:"))data.request("letter:"+key.substring(5));
            }
            data.mapRevision=3;data.setDirty();
        }
        if(data.mapRevision<4){
            if(data.structures.containsKey("hub"))data.request("market");
            for(String key:java.util.List.copyOf(data.structures.keySet()))if(key.startsWith("mine:")){
                String id=key.substring(5);data.request("road_detail:"+id);data.request("mine_decor:"+id);
            }
            data.mapRevision=4;data.setDirty();
        }
        if(data.mapRevision<5){if(data.structures.containsKey("hub"))data.request("service_access");data.mapRevision=5;data.setDirty();}
        if(data.mapRevision<6){if(data.structures.containsKey("hub"))data.request("hub_finish_6");for(String key:java.util.List.copyOf(data.structures.keySet()))if(key.startsWith("road:"))data.request("road_safety:"+key.substring(5));data.mapRevision=6;data.setDirty();}
        if(data.mapRevision<7){
            if(data.structures.containsKey("hub"))data.request("fantasy_hub");
            for(String key:java.util.List.copyOf(data.structures.keySet())){
                if(key.startsWith("road:"))data.request("fantasy_road:"+key.substring(5));
                if(key.startsWith("mine:"))data.request("fantasy_mine:"+key.substring(5));
                if(key.startsWith("plot:"))data.request("fantasy_plot:"+key.substring(5));
            }data.mapRevision=7;data.setDirty();
        }
        if(data.mapRevision<8){
            if(data.structures.containsKey("hub"))data.request("deep_hub");
            for(String key:java.util.List.copyOf(data.structures.keySet())){
                if(key.startsWith("mine:"))data.request("deep_mine:"+key.substring(5));
                if(key.startsWith("plot:"))data.request("deep_plot:"+key.substring(5));
            }data.mapRevision=8;data.setDirty();
        }
        for(String key:java.util.List.copyOf(data.structures.keySet()))if(key.startsWith("deep_plot:"))data.request("deep_finish:"+key.substring(10));
        if(data.mapRevision<9){
            if(data.structures.containsKey("hub"))data.request("polish_hub");
            for(String key:java.util.List.copyOf(data.structures.keySet())){
                if(key.startsWith("mine:"))data.request("polish_mine:"+key.substring(5));
                if(key.startsWith("plot:"))data.request("polish_plot:"+key.substring(5));
            }data.mapRevision=9;data.setDirty();
        }
        for(String key:java.util.List.copyOf(data.structures.keySet()))if(key.startsWith("polish_plot:"))data.request("polish_caps:"+key.substring(12));
        CompoundTag mines = tag.getCompoundOrEmpty("mines");
        for (String key : mines.keySet()) {
            int rank;
            try { rank = Integer.parseInt(key); } catch (NumberFormatException ignored) { continue; }
            if (rank < 0 || rank >= PrisonWorld.MINES.size()) continue;
            CompoundTag saved = mines.getCompoundOrEmpty(key);
            MineState state = new MineState();
            state.cursor = saved.getIntOr("cursor",-1);
            if (state.cursor < -1 || state.cursor > Mine.VOLUME) state.cursor = 0;
            state.cycle = saved.getIntOr("cycle",0);
            state.nextReset = saved.getLongOr("nextReset",0L);
            // Resume through the ordinary refill path, which evacuates players first.
            if(upgradePalette&&rank<2)state.nextReset=0;
            state.natural.or(BitSet.valueOf(saved.getLongArray("natural").orElseGet(()->new long[0])));
            state.natural.clear(Mine.VOLUME, Math.max(Mine.VOLUME, state.natural.length()));
            data.mines.put(rank, state);
        }
        return data;
    }
    public CompoundTag save(CompoundTag tag) {
        tag.putInt("schema", SCHEMA);
        tag.putInt("mapRevision",mapRevision);
        CompoundTag savedStructures = new CompoundTag();
        structures.forEach(savedStructures::putInt);
        tag.put("structures", savedStructures);
        var order=new net.minecraft.nbt.ListTag();
        structures.keySet().forEach(key->order.add(net.minecraft.nbt.StringTag.valueOf(key)));
        tag.put("structureOrder",order);
        CompoundTag savedMines = new CompoundTag();
        mines.forEach((rank, state) -> {
            CompoundTag saved = new CompoundTag();
            saved.putInt("cursor", state.cursor);
            saved.putInt("cycle", state.cycle);
            saved.putLong("nextReset", state.nextReset);
            saved.putLongArray("natural", state.natural.toLongArray());
            savedMines.put(Integer.toString(rank), saved);
        });
        tag.put("mines", savedMines);
        return tag;
    }
    private static int generationOrder(String key){
        if(key.startsWith("polish_caps:"))return 10;
        if(key.startsWith("polish_"))return 9;
        if(key.startsWith("deep_finish:"))return 8;
        if(key.startsWith("deep_"))return 7;
        if(key.startsWith("fantasy_"))return 6;
        if(key.equals("hub_finish_6")||key.startsWith("road_safety:"))return 5;
        if(key.equals("service_access"))return 4;
        if(key.equals("market")||key.startsWith("road_detail:")||key.startsWith("mine_decor:"))return 3;
        if(key.startsWith("letter:")||key.startsWith("house_removal:"))return 2;
        return 1;
    }
}
