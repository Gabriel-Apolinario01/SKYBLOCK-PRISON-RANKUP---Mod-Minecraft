package br.com.prisonrankup.world;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;

/** Complete safe rail corners at widened bays, including existing completed roads. */
final class RoadSafety {
    final RoadRefinement road;
    RoadSafety(int rank){road=new RoadRefinement(rank);}
    int volume(){return road.length*13*3;}
    void place(ServerLevel level,int i){int x=i%road.length,z=i/road.length%13-6,y=79+i/(road.length*13),m=x%24;boolean bay=m>=7&&m<=17;int edge=bay?6:4;
        var pos=new BlockPos(road.start+x,y,z);if(Math.abs(z)>edge)return;
        if(y==79&&level.isEmptyBlock(pos))MapUpgradeBackup.place(level,pos,Blocks.POLISHED_ANDESITE.defaultBlockState());
        if(y>=80&&(Math.abs(z)==edge||bay&&(m==7||m==17)&&Math.abs(z)>=4)&&level.isEmptyBlock(pos))MapUpgradeBackup.place(level,pos,Blocks.IRON_BARS.defaultBlockState());
        GeneratedConnections.repair(level,pos);
    }
}
