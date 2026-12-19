package br.com.prisonrankup.equipment;

import br.com.prisonrankup.core.*;
import br.com.prisonrankup.data.PrisonData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.*;
import net.neoforged.neoforge.event.entity.living.*;
import net.neoforged.bus.api.SubscribeEvent;

public final class EquipmentCombat {
    @SubscribeEvent public static void defend(LivingIncomingDamageEvent e) {
        if(!(e.getEntity() instanceof ServerPlayer player)||!(e.getSource().getEntity() instanceof net.minecraft.world.entity.LivingEntity))return;
        var sword=EquipmentItems.held(player);if(sword!=null)e.setAmount(SwordEnchants.incoming(sword,e.getAmount()));
    }
    @SubscribeEvent public static void damage(LivingIncomingDamageEvent e) {
        if(!(e.getSource().getDirectEntity() instanceof ServerPlayer player)||!(e.getEntity() instanceof net.minecraft.world.entity.monster.Monster))return;
        var s=EquipmentItems.held(player);if(s==null)return;
        float amount=SwordEnchants.damage(s);
        if(s.skill>0&&player.getRandom().nextInt(100)<s.skill*3)amount*=1.5F;
        e.setAmount(amount);
        var level=player.level();var target=e.getEntity();
        level.sendParticles(ParticleTypes.CRIT,target.getX(),target.getY()+1,target.getZ(),8,.3,.3,.3,.05);
        level.playSound(null,target.blockPosition(),SoundEvents.PLAYER_ATTACK_CRIT,SoundSource.PLAYERS,.5F,1.1F);
        gainXp(PrisonData.get(level).profile(player),s,1);EquipmentItems.update(player.getMainHandItem(),s);PrisonData.get(level).setDirty();
    }
    @SubscribeEvent public static void kill(LivingDeathEvent e) {
        if(!(e.getSource().getEntity() instanceof ServerPlayer player)||!(e.getEntity() instanceof net.minecraft.world.entity.monster.Monster))return;
        reward(player,25);
    }
    public static void reward(ServerPlayer player,int xp) {
        var s=EquipmentItems.held(player);if(s==null)return;
        var p=PrisonData.get(player.level()).profile(player);
        int fraction=s.xpFraction+xp*SwordEnchants.xpBonus(p,s);
        long next=Balance.add(s.xp,xp+fraction/100,"Sword XP"),kills=Balance.add(s.kills,1,"Sword kills"),total=Balance.add(p.swordKills,1,"Battles");
        s.xp=next;s.xpFraction=fraction%100;s.kills=kills;p.swordKills=total;EquipmentItems.update(player.getMainHandItem(),s);PrisonData.get(player.level()).setDirty();
    }
    public static void gainXp(PlayerProfile p,SwordData s,int amount){EquipmentRules.gainSwordXp(p,s,amount);}

}
