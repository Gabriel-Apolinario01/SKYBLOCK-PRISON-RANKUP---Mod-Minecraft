package br.com.prisonrankup.world;

import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.*;

/** Galleries frame the far side of the pit and change silhouette with the mine's theme. */
final class MineDecor {
    static final int VOLUME=33*7*11;
    static void place(ServerLevel level,int rank,int index){
        var state=legacy(rank,index);if(state!=null)MapUpgradeBackup.place(level,new BlockPos(PrisonWorld.MINES.get(rank).centerX()+index%33-16,79+index/(33*7),10+index/33%7),state);
    }
    static net.minecraft.world.level.block.state.BlockState legacy(int rank,int index){
        int x=index%33-16,z=10+index/33%7,y=79+index/(33*7);var mine=PrisonWorld.MINES.get(rank);
        int style=rank%5;var stone=rank<5?Blocks.STONE_BRICKS:rank<10?Blocks.DEEPSLATE_BRICKS:rank<15?Blocks.PRISMARINE_BRICKS:rank<20?Blocks.RED_NETHER_BRICKS:Blocks.PURPUR_BLOCK;
        var trim=rank==0?Blocks.STRIPPED_OAK_LOG:stone;
        net.minecraft.world.level.block.state.BlockState state=null;
        if(y==79)state=(z==10?net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(br.com.prisonrankup.compat.Ids.of("minecraft:yellow_concrete")):stone).defaultBlockState();
        if(Math.abs(x)%8==6&&z==15&&y<=84+style/2)state=trim.defaultBlockState();
        if(z==15&&y==85+style/2)state=(style%2==0?stone:net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(br.com.prisonrankup.compat.Ids.of("minecraft:cut_copper"))).defaultBlockState();
        if(y==84+style/2&&z==14&&x%8==0)state=Blocks.SEA_LANTERN.defaultBlockState();
        if(y==80&&z>=13&&Math.abs(x)>=8&&Math.abs(x)<=11)state=rank==0?Blocks.OAK_LOG.defaultBlockState():mine.material(Math.abs(x*31+z),2);
        if(y==81&&z==14&&(x==-9||x==9))state=rank==0?Blocks.OAK_LOG.defaultBlockState():rank%3==0?Blocks.RAW_IRON_BLOCK.defaultBlockState():trim.defaultBlockState();
        return state;
    }
}
