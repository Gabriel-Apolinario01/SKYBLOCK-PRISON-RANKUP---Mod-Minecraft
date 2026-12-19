package br.com.prisonrankup.boss;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.level.Level;
import net.minecraft.network.syncher.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.world.BossEvent;
import net.minecraft.nbt.CompoundTag;

/** Anchored encounter with bounded scripted attacks, synchronized form and boss bar. */
public final class GoblinKingEntity extends Zombie {
    private static final EntityDataAccessor<Integer> FORM=SynchedEntityData.defineId(GoblinKingEntity.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> ENCOUNTER_HEALTH=SynchedEntityData.defineId(GoblinKingEntity.class,EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> ENCOUNTER_MAX=SynchedEntityData.defineId(GoblinKingEntity.class,EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> FINISHING=SynchedEntityData.defineId(GoblinKingEntity.class,EntityDataSerializers.BOOLEAN);
    private final ServerBossEvent bar=new ServerBossEvent(java.util.UUID.randomUUID(),Component.literal("Boss"),BossEvent.BossBarColor.PURPLE,BossEvent.BossBarOverlay.PROGRESS);
    public GoblinKingEntity(EntityType<? extends Zombie> type, Level level) { super(type, level); }
    @Override protected void defineSynchedData(SynchedEntityData.Builder builder){super.defineSynchedData(builder);builder.define(FORM,1);builder.define(ENCOUNTER_HEALTH,100F);builder.define(ENCOUNTER_MAX,100F);builder.define(FINISHING,false);}
    public BossCatalog.Kind kind(){return BossCatalog.ALL.get(Math.max(0,Math.min(10,entityData.get(FORM))));}
    public void form(String kind){entityData.set(FORM,BossCatalog.index(kind));}
    public void finishing(boolean value){entityData.set(FINISHING,value);}
    public boolean finishing(){return entityData.get(FINISHING);}
    public float encounterHealth(){return entityData.get(ENCOUNTER_HEALTH);}
    public float encounterMaximum(){return entityData.get(ENCOUNTER_MAX);}
    public void maximum(float health){entityData.set(ENCOUNTER_MAX,health);}
    public void healthBar(float health){entityData.set(ENCOUNTER_HEALTH,health);bar.setName(Component.literal(kind().name()+" • "+(int)Math.ceil(health)+"/"+(int)(float)entityData.get(ENCOUNTER_MAX)));bar.setProgress(Math.max(0,Math.min(1,health/entityData.get(ENCOUNTER_MAX))));}
    @Override public void startSeenByPlayer(ServerPlayer player){super.startSeenByPlayer(player);bar.addPlayer(player);}
    @Override public void stopSeenByPlayer(ServerPlayer player){super.stopSeenByPlayer(player);bar.removePlayer(player);}
    @Override public void remove(RemovalReason reason){bar.removeAllPlayers();super.remove(reason);}
    @Override public void tick(){super.tick();if(level().isClientSide()){if(finishing())deathTime=Math.min(20,deathTime+1);}else BossManager.entityTick(this);}
    @Override public void addAdditionalSaveData(net.minecraft.world.level.storage.ValueOutput tag){super.addAdditionalSaveData(tag);tag.putString("PrisonBossForm",kind().id());}
    @Override public void readAdditionalSaveData(net.minecraft.world.level.storage.ValueInput tag){super.readAdditionalSaveData(tag);form(tag.getStringOr("PrisonBossForm","goblin_king"));}
    // EntityType.Builder allows this encounter in Peaceful; scripted damage remains server controlled.
    @Override protected boolean isSunSensitive() { return false; }
    @Override public boolean removeWhenFarAway(double distance) { return false; }
    @Override public boolean isPushable() { return false; }
}
