package br.com.prisonrankup.world;

import br.com.prisonrankup.core.*;
import br.com.prisonrankup.data.PrisonData;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.saveddata.SavedData;
import java.util.*;

/** A confirmed Plot deletion retires its ID and resumes bounded clearing after server restart. */
public final class PlotDeletion extends SavedData {
    final Map<Integer,Integer> cursors=new LinkedHashMap<>();
    static PlotDeletion get(ServerLevel level){return level.getDataStorage().computeIfAbsent(br.com.prisonrankup.compat.SaveTypes.of("deleted_plots07",PlotDeletion::new,PlotDeletion::load,PlotDeletion::save));}
    static PlotDeletion load(CompoundTag tag){var data=new PlotDeletion();for(String key:tag.keySet()){int id=Integer.parseInt(key),cursor=tag.getIntOr(key,0);SchematicCatalog.plotOrigin(id);if(cursor<0||cursor>volume())throw new IllegalStateException("Invalid Plot deletion cursor.");data.cursors.put(id,cursor);}return data;}
    CompoundTag save(){var tag=new CompoundTag();cursors.forEach((id,cursor)->tag.putInt(id.toString(),cursor));return tag;}
    static int height(){return Math.max(290,SchematicCatalog.get("plot").dimensions()[1]);}
    static int volume(){var d=SchematicCatalog.get("plot").dimensions();return d[0]*d[2]*height();}
    public static boolean retired(ServerLevel level,int id){return get(level).cursors.containsKey(id);}
    public static void delete(ServerPlayer player,int id){
        var data=PrisonData.get(player.level());var p=data.profile(player);
        if(!PlotPurchases.owns(p,id))throw new IllegalArgumentException("You do not own this Plot.");
        var level=PrisonWorld.level(player.level().getServer());var origin=SchematicCatalog.plotOrigin(id);var d=SchematicCatalog.get("plot").dimensions();
        for(var visitor:new ArrayList<>(level.players()))if(inside(visitor.blockPosition(),origin,d))PrisonWorld.goIsland(visitor);
        if(id==p.plotId){p.primaryPlotDeleted=true;p.farmLevels.clear();p.farmProgress.clear();p.farmStock.clear();p.farmSeeds.clear();p.farmPlanted.clear();p.machineLevels.clear();p.machineEnabled.clear();p.spawnerStacks.clear();p.spawnerLevels.clear();p.spawnerStock.clear();}
        else p.additionalPlots.remove(id);
        p.placedSpawners.entrySet().removeIf(e->inside(BlockPos.of(e.getValue().pos),origin,d));
        p.plantedCrops.keySet().removeIf(key->{if(!inside(BlockPos.of(key),origin,d))return false;p.cropNextGrowth.remove(key);return true;});
        var deletion=get(level);deletion.cursors.putIfAbsent(id,0);deletion.setDirty();
        var world=SchematicWorldData.get(level);world.jobs.remove("plot:"+id);world.setDirty();data.setDirty();
    }
    static boolean inside(BlockPos p,BlockPos origin,int[] d){return p.getX()>=origin.getX()&&p.getX()<origin.getX()+d[0]&&p.getZ()>=origin.getZ()&&p.getZ()<origin.getZ()+d[2];}
    public static void tick(ServerLevel level){
        var data=get(level);long end=System.nanoTime()+1_000_000;int budget=4096;
        for(var job:data.cursors.entrySet()){
            int cursor=job.getValue();if(cursor>=volume())continue;
            var origin=SchematicCatalog.plotOrigin(job.getKey());var d=SchematicCatalog.get("plot").dimensions();
            while(cursor<volume()&&budget-->0&&System.nanoTime()<end){
                // Clear top down, including containers and original bedrock, without spawning item entities.
                int layer=cursor/(d[0]*d[2]);var at=origin.offset(cursor%d[0],height()-1-layer,cursor/d[0]%d[2]);
                if(!SchematicGeneration.chunkReady(level,at))break;
                if(!level.isEmptyBlock(at))level.setBlock(at,Blocks.AIR.defaultBlockState(),2);cursor++;
                if(cursor%(d[0]*d[2])==0){var slice=new net.minecraft.world.phys.AABB(origin.getX(),at.getY(),origin.getZ(),origin.getX()+d[0],at.getY()+1,origin.getZ()+d[2]);level.getEntities((net.minecraft.world.entity.Entity)null,slice,e->!(e instanceof ServerPlayer)).forEach(net.minecraft.world.entity.Entity::discard);}
            }
            job.setValue(cursor);data.setDirty();break;
        }
    }
}
