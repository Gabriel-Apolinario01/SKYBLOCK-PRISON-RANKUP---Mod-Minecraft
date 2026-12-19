package br.com.prisonrankup.world;
import net.minecraft.core.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;

final class CastlePlot {
    static BlockState block(BlockPos p,BlockState before,boolean legacy){
        int x=p.getX(),z=p.getZ(),y=p.getY(),ax=Math.abs(x),az=Math.abs(z);
        // Revision 8 accidentally extended the north/south wall across the annex's empty sides.
        if(x>26&&az>=24)return Blocks.AIR.defaultBlockState();
        if(!legacy&&x>=8&&x<=16&&z>=8&&z<=16){
            if(y==79)return Blocks.GRASS_BLOCK.defaultBlockState();
            if((x==8||x==16)&&(z==8||z==16)&&y>=80&&y<=82)return Blocks.AIR.defaultBlockState();
        }
        if(x==26&&az<=3&&y>=80&&y<=86)return y>=85?Blocks.POLISHED_DEEPSLATE.defaultBlockState():Blocks.AIR.defaultBlockState();
        // Shallow exterior buttresses and supported corbels give depth without taking build space.
        boolean side=(ax>=26&&ax<=28&&az<=26)||(az>=26&&az<=28&&ax<=26);
        if(side){
            boolean eastDoor=x>=26&&az<=3; if(eastDoor)return y==79?Blocks.STONE_BRICKS.defaultBlockState():Blocks.AIR.defaultBlockState();
            int along=ax>=26?z:x,depth=Math.max(ax,az)-26;
            boolean pier=Math.floorMod(along+2,8)<=1||Math.abs(along)>=24;
            if(y<=79)return Blocks.COBBLED_DEEPSLATE.defaultBlockState();
            if(depth==0){
                if(y<=85)return y==80||y==84?Blocks.POLISHED_ANDESITE.defaultBlockState():DeepHub.stone(x,y,z);
                if(y==86)return (Math.floorMod(along,4)<=1?Blocks.STONE_BRICKS:Blocks.STONE_BRICK_SLAB).defaultBlockState();
                if(y==87&&Math.floorMod(along,4)<=1)return Blocks.STONE_BRICKS.defaultBlockState();
                return Blocks.AIR.defaultBlockState();
            }
            if(pier&&y<=85)return (y==80||y==84?Blocks.POLISHED_ANDESITE:Blocks.COBBLED_DEEPSLATE).defaultBlockState();
            if(depth==1&&y==84)return Blocks.STONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.HALF,Half.TOP).setValue(StairBlock.FACING,ax>az?(x<0?Direction.WEST:Direction.EAST):(z<0?Direction.NORTH:Direction.SOUTH));
            if(depth==1&&y==85)return Blocks.STONE_BRICK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE,SlabType.TOP);
        }
        // Interior ribs cover the same generated wall band, with inset masonry between them.
        if((ax==25&&az<=26||az==25&&ax<=26)&&y>=80&&y<=84){
            int along=ax==25?z:x;if(Math.floorMod(along+2,8)<=1)return y==84?Blocks.STONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.HALF,Half.TOP):Blocks.POLISHED_ANDESITE.defaultBlockState();
        }
        return before;
    }
}
