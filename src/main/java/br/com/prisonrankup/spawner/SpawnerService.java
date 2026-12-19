package br.com.prisonrankup.spawner;

import br.com.prisonrankup.core.PlayerProfile;
import br.com.prisonrankup.data.PrisonData;
import br.com.prisonrankup.world.PrisonWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;

public final class SpawnerService {
    public static BlockPos position(PlayerProfile p,String id){int slot=SpawnerRules.TYPES.indexOf(SpawnerRules.type(id));return new BlockPos(PrisonWorld.plotCenter(p.plotId).getX()+7+slot*5,80,PrisonWorld.plotCenter(p.plotId).getZ()-22);}
    public static String at(PlayerProfile p,BlockPos pos){return p.spawnerStacks.keySet().stream().filter(id->position(p,id).equals(pos)).findFirst().orElse(null);}
    public static void change(ServerPlayer player,String action,String id) {
        var data=PrisonData.get(player.level());var p=data.profile(player);
        br.com.prisonrankup.game.GameActions.requireService(player,"spawners");
        PrisonWorld.expandPlot(player);
        if(!PrisonWorld.isPlotReady(player.level().getServer(),p.plotId))throw new IllegalArgumentException("Preparing your Plot. Try again shortly; you have not been charged.");
        var pos=position(p,id);
        if(action.equals("stack")) {
            if(!p.spawnerStacks.containsKey(id)&&(!player.level().isEmptyBlock(pos)||!player.level().isEmptyBlock(pos.above())))throw new IllegalArgumentException("Reserved space is occupied. Your build was kept.");
            SpawnerRules.stack(p,id);player.level().setBlock(pos,Blocks.SPAWNER.defaultBlockState(),3);
            if(player.level().getBlockEntity(pos) instanceof net.minecraft.world.level.block.entity.SpawnerBlockEntity block) {
                var tag=block.saveWithoutMetadata(player.registryAccess());tag.putShort("SpawnCount",(short)0);tag.putShort("MaxNearbyEntities",(short)0);tag.putShort("RequiredPlayerRange",(short)0);tag.putShort("Delay",(short)32767);
                var spawnData=new net.minecraft.nbt.CompoundTag();var mob=new net.minecraft.nbt.CompoundTag();
                mob.putString("id",switch(id){case "bone"->"minecraft:skeleton";case "nether"->"minecraft:blaze";case "void"->"minecraft:enderman";default->"minecraft:zombie";});
                spawnData.put("entity",mob);tag.put("SpawnData",spawnData);br.com.prisonrankup.compat.EntityNbt.loadBlock(block,tag);block.setChanged();
                player.level().sendBlockUpdated(pos,Blocks.SPAWNER.defaultBlockState(),Blocks.SPAWNER.defaultBlockState(),3);
            }
        } else if(action.equals("upgrade"))SpawnerRules.upgrade(p,id);
        else if(action.equals("remove")){SpawnerRules.remove(p,id);if(player.level().getBlockState(pos).is(Blocks.SPAWNER))player.level().removeBlock(pos,false);}
        else throw new IllegalArgumentException("Invalid action.");
        data.setDirty();
    }
    public static void tick(MinecraftServer server) {
        if(server.getTickCount()%20!=0)return;var level=PrisonWorld.level(server);if(level==null)return;
        for(var player:server.getPlayerList().getPlayers()) {
            var data=PrisonData.get(player.level());var p=data.profile(player);
            if(!p.initialized||p.spawnerStacks.isEmpty()||!level.isPositionEntityTicking(PrisonWorld.plotSpawn(p.plotId)))continue;
            if(p.spawnerStacks.keySet().stream().anyMatch(id->!level.getBlockState(position(p,id)).is(Blocks.SPAWNER)))continue;
            try{SpawnerRules.tickSecond(p);data.setDirty();}catch(IllegalArgumentException ex){br.com.prisonrankup.game.GameActions.tell(player,ex.getMessage());}
        }
    }
}
