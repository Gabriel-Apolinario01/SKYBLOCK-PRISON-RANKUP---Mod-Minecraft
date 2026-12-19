package br.com.prisonrankup.world;

import java.util.*;
import net.minecraft.nbt.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/** 0.6 jobs are separate from the archived procedural-map cursors. */
final class SchematicWorldData extends SavedData {
    static final class Job {
        String hash, error = "";
        int checked, cursor;
        int plotWallCursor;
        boolean complete;
        long workNanos;
        Job(String hash) { this.hash = hash; }
    }
    final Map<String, Job> jobs = new LinkedHashMap<>();
    final Map<Integer, PrisonWorldData.MineState> mines = new LinkedHashMap<>();
    private CompoundTag archivedLobby06 = new CompoundTag();

    static SchematicWorldData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(br.com.prisonrankup.compat.SaveTypes.of(
            "schematic_world06", SchematicWorldData::new, SchematicWorldData::load, SchematicWorldData::save));
    }
    void request(String key) {
        String hash = SchematicGeneration.definition(key).sha256();
        Job previous = jobs.get(key);
        if (previous == null) { jobs.put(key, new Job(hash)); setDirty(); }
        else if (!previous.hash.equals(hash)) throw new IllegalStateException("Structure changed. A backed-up migration is required: " + key);
    }
    boolean ready(String key) { Job job = jobs.get(key); return job != null && job.complete && (!key.startsWith("plot:")||job.plotWallCursor==PlotBoundary.VOLUME); }
    static SchematicWorldData load(CompoundTag tag) {
        if (tag.getIntOr("schema", 0) != 1) throw new IllegalStateException("Unsupported schematic save schema.");
        var result = new SchematicWorldData();
        result.archivedLobby06 = tag.getCompoundOrEmpty("archivedLobby06").copy();
        for (Tag value : tag.getListOrEmpty("jobs")) {
            CompoundTag saved = (CompoundTag) value;
            String key = saved.getStringOr("key", "");
            var definition = SchematicGeneration.definition(key);
            var job = new Job(saved.getStringOr("hash", ""));
            job.checked = saved.getIntOr("checked", 0); job.cursor = saved.getIntOr("cursor", 0);
            job.complete = saved.getBooleanOr("complete", false); job.error = saved.getStringOr("error", "");
            job.workNanos = saved.getLongOr("workNanos", 0);
            job.plotWallCursor=saved.getIntOr("plotWallCursor",0);
            if(job.plotWallCursor<0||job.plotWallCursor>PlotBoundary.VOLUME)throw new IllegalStateException("Invalid Plot wall repair cursor.");
            boolean previousLobby = key.equals("hub") && job.hash.equals(SchematicCatalog.PREVIOUS_LOBBY_HASH);
            int size = previousLobby ? SchematicCatalog.PREVIOUS_LOBBY_SIZE : definition.nonAir() - definition.markers().size();
            if (job.checked < 0 || job.checked > size || job.cursor < 0 || job.cursor > size ||
                (job.complete && (job.cursor != size || job.checked != size))) throw new IllegalStateException("Invalid generation cursor: " + key);
            if (previousLobby) {
                // Only the lobby job changes. Its old blocks and complete job record remain recoverable.
                result.archivedLobby06 = saved.copy();
                job = new Job(definition.sha256());
                result.setDirty();
            } else if (!definition.sha256().equals(job.hash)) job.error = "Schematic hash changed; recovery migration required.";
            if (result.jobs.put(key, job) != null) throw new IllegalStateException("Duplicate generation job.");
        }
        var savedMines = tag.getCompoundOrEmpty("mines");
        for (String key : savedMines.keySet()) {
            int rank = Integer.parseInt(key);
            var mine = PrisonWorld.MINES.get(rank);
            var saved = savedMines.getCompoundOrEmpty(key);
            var state = new PrisonWorldData.MineState();
            state.cursor = saved.getIntOr("cursor", -1); state.cycle = saved.getIntOr("cycle", 0);
            state.nextReset = saved.getLongOr("nextReset", 0);
            state.natural.or(BitSet.valueOf(saved.getLongArray("natural").orElseGet(() -> new long[0])));
            if (state.cursor < -1 || state.cursor > mine.volume() || state.natural.length() > mine.volume())
                throw new IllegalStateException("Invalid mine provenance: " + key);
            result.mines.put(rank, state);
        }
        return result;
    }
    CompoundTag save() {
        var root = new CompoundTag(); root.putInt("schema", 1);
        if (!archivedLobby06.isEmpty()) root.put("archivedLobby06", archivedLobby06.copy());
        var list = new ListTag();
        jobs.forEach((key, job) -> {
            var tag = new CompoundTag(); tag.putString("key", key); tag.putString("hash", job.hash);
            tag.putInt("checked", job.checked); tag.putInt("cursor", job.cursor); tag.putBoolean("complete", job.complete);
            tag.putString("error", job.error); tag.putLong("workNanos", job.workNanos); list.add(tag);
            tag.putInt("plotWallCursor",job.plotWallCursor);
        });
        root.put("jobs", list);
        var savedMines = new CompoundTag();
        mines.forEach((rank, state) -> {
            var tag = new CompoundTag(); tag.putInt("cursor", state.cursor); tag.putInt("cycle", state.cycle);
            tag.putLong("nextReset", state.nextReset); tag.putLongArray("natural", state.natural.toLongArray());
            savedMines.put(Integer.toString(rank), tag);
        });
        root.put("mines", savedMines); return root;
    }
}
