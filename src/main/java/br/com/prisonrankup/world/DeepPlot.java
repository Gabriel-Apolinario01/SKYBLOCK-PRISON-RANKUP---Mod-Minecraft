package br.com.prisonrankup.world;

import net.minecraft.core.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;

public final class DeepPlot {
    public static BlockState block(BlockPos p,BlockState old){
        int x=p.getX(),y=p.getY(),z=p.getZ(),ax=Math.abs(x),az=Math.abs(z);
        // The protected wall line and annex never replace the interior player's builds.
        if(ax==26||az==26){
            if(x==26&&az<=3&&y>=80&&y<=85)return Blocks.AIR.defaultBlockState();
            if(y==79)return Blocks.COBBLED_DEEPSLATE.defaultBlockState();
            if(y>=80&&y<=86){
                if(y==86)return Math.floorMod(x+z,3)==0?Blocks.STONE_BRICK_WALL.defaultBlockState():Blocks.AIR.defaultBlockState();
                if(y==85)return Blocks.POLISHED_DEEPSLATE.defaultBlockState();
                if((ax==26&&z%8==0||az==26&&x%8==0))return Blocks.CHISELED_STONE_BRICKS.defaultBlockState();
                return DeepHub.stone(x,y,z);
            }
        }
        if((ax==25&&az%8==0||az==25&&ax%8==0)&&y==84)return Blocks.LANTERN.defaultBlockState();
        if(x>=27&&x<=64&&az<=4){
            if(y==78)return Blocks.COBBLED_DEEPSLATE.defaultBlockState();
            if(y==79)return (az==4?Blocks.POLISHED_DEEPSLATE:Blocks.STONE_BRICKS).defaultBlockState();
            if(az==4&&y<=82)return Blocks.STONE_BRICK_WALL.defaultBlockState();
            if(x==59||x==60){
                int arch=89-(az>=3?3:az==2?1:0);
                if(az==4&&y<=89||y>=arch&&y<=90)return Blocks.POLISHED_DEEPSLATE.defaultBlockState();
            }
        }
        int dx=Math.abs(x-80);
        if(x>=64&&x<=96&&az<=16){
            if(y==78)return Blocks.COBBLED_DEEPSLATE.defaultBlockState();
            if(y==79)return (dx==16||az==16?Blocks.CHISELED_POLISHED_BLACKSTONE:dx<=2&&az<=2?Blocks.CRYING_OBSIDIAN:(x+z)%7==0?Blocks.CRACKED_DEEPSLATE_BRICKS:Blocks.DEEPSLATE_BRICKS).defaultBlockState();
            if((dx==16||az==16)&&!(x==64&&az<=3)&&y<=86)return y==86?Blocks.DEEPSLATE_BRICK_WALL.defaultBlockState():DeepHub.stone(x,y,z);
            if(dx==14&&az==14&&y==80)return Blocks.SHROOMLIGHT.defaultBlockState();
        }
        if(x>26)return Blocks.AIR.defaultBlockState();
        if(ax==23&&az==23&&y>=80&&y<=83)return Blocks.AIR.defaultBlockState();
        if(x>=-16&&x<=-8&&z>=8&&z<=16){if(y==79)return Blocks.GRASS_BLOCK.defaultBlockState();if(y==80)return Blocks.AIR.defaultBlockState();}
        if(old!=null&&(old.getBlock() instanceof SignBlock||old.is(Blocks.OAK_LEAVES)||x==16&&z==-14&&old.is(Blocks.OAK_LOG)))return Blocks.AIR.defaultBlockState();
        return old;
    }
    public static boolean annex(BlockPos pos,int plot){int z=pos.getZ()-PrisonWorld.plotBaseZ(plot);return pos.getX()>=27&&pos.getX()<=96&&Math.abs(z)<=16;}
}
