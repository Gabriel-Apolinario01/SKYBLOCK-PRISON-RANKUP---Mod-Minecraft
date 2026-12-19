package br.com.prisonrankup.boss;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/** Per-save ledger in the overworld; never a static cache shared by different saves. */
public final class BossSavedData extends SavedData {
    public static final int SCHEMA = 3;
    final BossLedger ledger = new BossLedger();
    public BossLedger.Encounter pending(java.util.UUID owner){return ledger.pending(owner);}

    public static BossSavedData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(br.com.prisonrankup.compat.SaveTypes.of("prisonrankup_bosses",BossSavedData::new,BossSavedData::load,data->data.save(new CompoundTag())));
    }
    public static BossSavedData load(CompoundTag root) {
        int schema = root.getIntOr("Schema",0);
        if (schema < 1 || schema > SCHEMA)
            throw new IllegalStateException("Unsupported boss data schema " + schema + "; expected " + SCHEMA);
        BossSavedData data = new BossSavedData();
        for (Tag tag : root.getListOrEmpty("Encounters")) {
            CompoundTag row = (CompoundTag) tag;
            BossLedger.Encounter e = new BossLedger.Encounter(row.read("Id",net.minecraft.core.UUIDUtil.CODEC).orElseThrow(), row.read("Owner",net.minecraft.core.UUIDUtil.CODEC).orElseThrow(),
                    row.getIntOr("Plot",0), new BossLedger.Reward(row.getLongOr("Money",0L), row.getLongOr("Tokens",0L),
                    row.getLongOr("Gems",0L), row.getIntOr("Iron",0)), BossLedger.State.valueOf(row.getStringOr("State","")));
            e.arenaRevision=row.getIntOr("ArenaRevision",0);
            e.kind=row.contains("Kind")?row.getStringOr("Kind",""):"goblin_king";
            var kind=BossCatalog.get(e.kind);
            e.health=row.contains("Health")?row.getFloatOr("Health",0F):kind.health();
            e.maxHealth=row.getFloatOr("MaxHealth",kind.health());e.trialTier=row.getIntOr("TrialTier",0);e.attackCycles=row.getIntOr("AttackCycles",0);
            e.deathTicks=row.getIntOr("DeathTicks",0);e.attackTicks=row.getIntOr("AttackTicks",0);
            if(!Float.isFinite(e.health)||e.health<0||e.health>e.maxHealth||!Float.isFinite(e.maxHealth)||e.maxHealth<kind.health()||e.maxHealth>1000000||e.trialTier<0||e.trialTier>5||e.attackCycles<0||e.attackCycles>3||e.deathTicks<0||e.deathTicks>30||e.attackTicks<0||e.attackTicks>80)throw new IllegalStateException("Invalid boss combat state "+e.id);
            if (data.ledger.encounters.putIfAbsent(e.id, e) != null)
                throw new IllegalStateException("Duplicate boss encounter " + e.id);
        }
        for (Tag tag : root.getListOrEmpty("Starter")) {
            CompoundTag row = (CompoundTag) tag;
            data.ledger.starter.put(row.read("Owner",net.minecraft.core.UUIDUtil.CODEC).orElseThrow(), row.getIntOr("Flags",0) & 3);
        }
        return data;
    }
    public boolean legacyEncounter(int plot){return ledger.encounters.values().stream().anyMatch(e->e.plot==plot&&e.arenaRevision<8&&e.state!=BossLedger.State.CLAIMED);}
    public CompoundTag save(CompoundTag root) {
        root.putInt("Schema", SCHEMA);
        ListTag encounters = new ListTag();
        for (BossLedger.Encounter e : ledger.encounters.values()) {
            CompoundTag row = new CompoundTag();
            row.store("Id",net.minecraft.core.UUIDUtil.CODEC,e.id);
            row.store("Owner",net.minecraft.core.UUIDUtil.CODEC,e.owner);
            row.putInt("Plot", e.plot);
            row.putString("State", e.state.name());
            row.putInt("ArenaRevision",e.arenaRevision);row.putString("Kind",e.kind);row.putFloat("Health",e.health);row.putInt("DeathTicks",e.deathTicks);row.putInt("AttackTicks",e.attackTicks);
            row.putFloat("MaxHealth",e.maxHealth);row.putInt("TrialTier",e.trialTier);row.putInt("AttackCycles",e.attackCycles);
            row.putLong("Money", e.reward.money());
            row.putLong("Tokens", e.reward.tokens());
            row.putLong("Gems", e.reward.gems());
            row.putInt("Iron", e.reward.iron());
            encounters.add(row);
        }
        root.put("Encounters", encounters);
        ListTag starter = new ListTag();
        ledger.starter.forEach((owner, flags) -> {
            CompoundTag row = new CompoundTag();
            row.store("Owner",net.minecraft.core.UUIDUtil.CODEC,owner);
            row.putInt("Flags", flags);
            starter.add(row);
        });
        root.put("Starter", starter);
        return root;
    }
}
