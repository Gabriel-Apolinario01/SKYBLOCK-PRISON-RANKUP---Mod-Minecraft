package br.com.prisonrankup.npc;

import br.com.prisonrankup.game.GameActions;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerPlayer;

public final class ServiceNpc extends Villager {
    public ServiceNpc(EntityType<? extends Villager> type,Level level) {super(type,level);setNoAi(true);setInvulnerable(true);setPersistenceRequired();}
    @Override public InteractionResult mobInteract(Player player,InteractionHand hand) {
        if(hand!=InteractionHand.MAIN_HAND)return InteractionResult.SUCCESS;
        if(player instanceof ServerPlayer server&&player.distanceToSqr(this)<=36) {
            var service=NpcServices.find(getPersistentData().getStringOr("PrisonService",""));
            if(service!=null)GameActions.openNpc(server,service.page());
        }
        return InteractionResult.SUCCESS;
    }
    @Override public boolean hurtServer(net.minecraft.server.level.ServerLevel level,net.minecraft.world.damagesource.DamageSource source,float damage){return false;}
    @Override public boolean isPushable(){return false;}
    @Override protected void doPush(Entity entity){}
    @Override public boolean removeWhenFarAway(double distance){return false;}
}
