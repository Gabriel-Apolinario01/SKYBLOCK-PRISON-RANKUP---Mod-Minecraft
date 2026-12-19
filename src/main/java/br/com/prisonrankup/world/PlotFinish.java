package br.com.prisonrankup.world;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Small, journaled acceptance fixes; original player storage and active legacy encounters stay intact. */
final class PlotFinish {
    static BlockState block(BlockPos p,BlockState before,boolean legacyEncounter){
        int x=p.getX(),y=p.getY(),z=p.getZ();
        if(x==26&&Math.abs(z)<=3&&y==85)return Blocks.POLISHED_DEEPSLATE.defaultBlockState();
        if(!legacyEncounter&&x>=8&&x<=16&&z>=8&&z<=16){
            if(y==79)return Blocks.GRASS_BLOCK.defaultBlockState();
            if((x==8||x==16)&&(z==8||z==16)&&y>=80&&y<=82)return Blocks.AIR.defaultBlockState();
        }
        return before;
    }
}
