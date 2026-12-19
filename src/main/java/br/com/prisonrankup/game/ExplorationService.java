package br.com.prisonrankup.game;

import br.com.prisonrankup.data.PrisonData;
import br.com.prisonrankup.world.PrisonWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;

/** Records only areas the player physically visits; also renders the equipped cosmetic. */
public final class ExplorationService {
    public static void tickSecond(ServerPlayer player) {
        if(!player.isAlive()||!player.level().dimension().equals(PrisonWorld.KEY))return;
        var data=PrisonData.get(player.level());var p=data.profile(player);var pos=player.blockPosition();
        int count=p.explored.size();
        if(pos.distSqr(PrisonWorld.HUB_SPAWN)<30*30)p.explored.add("hub");
        var mine=PrisonWorld.mineAt(pos);
        if(mine!=null&&p.rank>=mine.rank())p.explored.add("mine_"+mine.rank());
        if(p.plotId>=0&&PrisonWorld.isPlotReady(player.level().getServer(),p.plotId)&&Math.abs(pos.getX()-PrisonWorld.plotCenter(p.plotId).getX())<25&&Math.abs(pos.getZ()-PrisonWorld.plotCenter(p.plotId).getZ())<25) {
            p.explored.add("plot");
            if(pos.distSqr(PrisonWorld.bossSpawn(p.plotId))<6*6)p.explored.add("arena");
            if(pos.distSqr(new BlockPos(PrisonWorld.plotCenter(p.plotId).getX()-12,80,PrisonWorld.plotCenter(p.plotId).getZ()+12))<7*7)p.explored.add("farm");
        }
        if(p.plotId>=0&&PrisonWorld.isBossArea(pos,p.plotId))p.explored.add("arena");
        if(count!=p.explored.size())data.setDirty();
        if(!p.activeCosmetic.isEmpty()) {
            var cosmetic=br.com.prisonrankup.collection.Cosmetics.get(p.activeCosmetic);
            boolean show=!cosmetic.id().equals("kill_void")&&(!cosmetic.id().startsWith("trail_")||player.position().distanceToSqr(new net.minecraft.world.phys.Vec3(player.xo,player.yo,player.zo))>0.0001);
            if(show)player.level().sendParticles(cosmetic.particle(),player.getX(),player.getY()+.8,player.getZ(),5,.4,.4,.4,.01);
        }
    }
}
