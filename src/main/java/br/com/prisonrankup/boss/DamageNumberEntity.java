package br.com.prisonrankup.boss;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.Level;
import net.minecraft.nbt.CompoundTag;

/** Visual only: persists its short lifetime so saving cannot accumulate indicators. */
public final class DamageNumberEntity extends ArmorStand {
    private int remaining=24;
    public DamageNumberEntity(EntityType<? extends ArmorStand> type,Level level){super(type,level);setInvisible(true);entityData.set(DATA_CLIENT_FLAGS,(byte)CLIENT_FLAG_MARKER);setNoGravity(true);setInvulnerable(true);setCustomNameVisible(true);}
    @Override public void tick(){super.tick();if(!level().isClientSide()){setPos(getX(),getY()+.025,getZ());if(--remaining<=0)discard();}}
    @Override public void addAdditionalSaveData(net.minecraft.world.level.storage.ValueOutput tag){super.addAdditionalSaveData(tag);tag.putInt("PrisonLifetime",remaining);}
    @Override public void readAdditionalSaveData(net.minecraft.world.level.storage.ValueInput tag){super.readAdditionalSaveData(tag);remaining=Math.min(24,Math.max(1,tag.getIntOr("PrisonLifetime",0)));}
}
