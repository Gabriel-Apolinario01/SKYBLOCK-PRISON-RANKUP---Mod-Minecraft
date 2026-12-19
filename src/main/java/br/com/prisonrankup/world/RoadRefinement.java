package br.com.prisonrankup.world;

import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.*;

/** Broader passing bays, supporting arches and integrated lamps along the original route. */
final class RoadRefinement {
    final int rank,start,length;
    RoadRefinement(int rank){this.rank=rank;start=rank==0?33:PrisonWorld.MINES.get(rank-1).centerX()+17;length=PrisonWorld.MINES.get(rank).centerX()-16-start;}
    int volume(){return length*13*11;}
    void place(ServerLevel level,int i){
        var state=legacy(i);if(state!=null)MapUpgradeBackup.place(level,new BlockPos(start+i%length,78+i/(length*13),i/length%13-6),state);
    }
    net.minecraft.world.level.block.state.BlockState legacy(int i){
        int x=i%length,z=i/length%13-6,y=78+i/(length*13),m=x%24;boolean bay=m>=7&&m<=17;int edge=bay?6:4;
        if(Math.abs(z)>edge)return null;
        var material=rank<5?Blocks.STONE_BRICKS:rank<10?Blocks.POLISHED_DEEPSLATE:rank<15?Blocks.PRISMARINE_BRICKS:rank<20?Blocks.RED_NETHER_BRICKS:Blocks.PURPUR_BLOCK;
        var state=y==78?material.defaultBlockState():y==79?(Math.abs(z)==edge?material:z==0?net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(br.com.prisonrankup.compat.Ids.of("minecraft:yellow_concrete")):Blocks.POLISHED_ANDESITE).defaultBlockState():Blocks.AIR.defaultBlockState();
        if(y>=80&&(Math.abs(z)==edge||bay&&(m==7||m==17)&&Math.abs(z)>=4)&&y<=81)state=Blocks.IRON_BARS.defaultBlockState();
        if(bay&&m==12) {
            if(Math.abs(z)==5&&y>=80&&y<=85)state=material.defaultBlockState();
            if(Math.abs(z)<=5&&y==86-Math.abs(z)/3)state=material.defaultBlockState();
            if(Math.abs(z)==3&&y==84)state=Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING,true);
        }
        return state;
    }
}
