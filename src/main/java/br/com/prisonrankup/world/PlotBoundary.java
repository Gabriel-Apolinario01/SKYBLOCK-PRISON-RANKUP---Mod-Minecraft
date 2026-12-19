package br.com.prisonrankup.world;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;

/** Completes only the three missing rows under the supplied Plot's existing bedrock shell. */
final class PlotBoundary {
    static final int PERIMETER=216, VOLUME=PERIMETER*3;
    static BlockPos position(int plot,int index) {
        if(index<0||index>=VOLUME)throw new IllegalArgumentException("Invalid Plot wall cursor.");
        int side=index%PERIMETER,x,z;
        if(side<55){x=2+side;z=2;}
        else if(side<110){x=2+side-55;z=56;}
        else if(side<163){x=2;z=3+side-110;}
        else{x=56;z=3+side-163;}
        return SchematicCatalog.plotOrigin(plot).offset(x,1+index/PERIMETER,z);
    }
    static int tick(ServerLevel level,SchematicWorldData data,int budget,long deadline) {
        for(var entry:data.jobs.entrySet()) {
            var job=entry.getValue();
            if(!entry.getKey().startsWith("plot:")||!job.complete||job.plotWallCursor==VOLUME||!job.error.isEmpty())continue;
            int plot=Integer.parseInt(entry.getKey().substring(5));
            while(job.plotWallCursor<VOLUME&&budget>0&&System.nanoTime()<deadline) {
                var pos=position(plot,job.plotWallCursor);
                if(!SchematicGeneration.chunkReady(level,pos))break;
                var old=level.getBlockState(pos);
                if(!old.is(Blocks.BEDROCK)) {
                    // The source has dirt here. Also close holes already dug before this fix.
                    if(!old.isAir()&&!old.is(Blocks.DIRT)&&!old.is(Blocks.GRASS_BLOCK)) {
                        job.error="Plot wall repair found a player block at "+pos.toShortString()+"; block preserved.";
                        break;
                    }
                    level.setBlock(pos,Blocks.BEDROCK.defaultBlockState(),2 | 16 | 32);
                }
                job.plotWallCursor++;budget--;
            }
            data.setDirty();
            break;
        }
        return budget;
    }
}
