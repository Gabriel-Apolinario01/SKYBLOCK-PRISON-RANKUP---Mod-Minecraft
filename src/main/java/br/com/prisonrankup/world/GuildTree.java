package br.com.prisonrankup.world;
import net.minecraft.core.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;

/** Original branched oak: visible roots, offset forks and overlapping irregular crowns. */
final class GuildTree {
    static BlockState block(BlockPos p,int gx,int gz){
        int x=(p.getX()-gx)*(gx<0?-1:1),z=(p.getZ()-gz)*(gz<0?-1:1),y=p.getY()-80;
        if(Math.abs(x)>7||Math.abs(z)>6||y<0||y>16)return null;
        if(y<=1&&Math.abs(x)+Math.abs(z)<=2&&Math.abs(x*z)<=1)return Blocks.DARK_OAK_WOOD.defaultBlockState();
        if(y<=8&&x>=0&&x<=1&&z>=0&&z<=1)return Blocks.DARK_OAK_WOOD.defaultBlockState();
        // Each canopy lobe is supported by a fork at a different height.
        if(y>=6&&y<=11&&x==-(y-6)/2&&z==0)return Blocks.DARK_OAK_WOOD.defaultBlockState();
        if(y>=7&&y<=12&&x==(y-7)/2+1&&z==(y-7)/3)return Blocks.DARK_OAK_WOOD.defaultBlockState();
        if(y>=8&&y<=13&&x==0&&z==-(y-8)/2)return Blocks.DARK_OAK_WOOD.defaultBlockState();
        int[][] lobes={{-3,11,0,4,3},{3,12,2,4,3},{0,14,-2,3,2},{1,10,-3,3,2}};
        for(var l:lobes){double r=(x-l[0])*(x-l[0])/(double)(l[3]*l[3])+(y-l[1])*(y-l[1])/(double)(l[4]*l[4])+(z-l[2])*(z-l[2])/(double)(l[3]*l[3]);
            if(r<=1&&!(r>.78&&Math.floorMod(x*19+z*7+y*13,9)==0))return (Math.floorMod(x*3+z+y,11)==0?Blocks.AZALEA_LEAVES:Blocks.OAK_LEAVES).defaultBlockState().setValue(LeavesBlock.PERSISTENT,true);
        }
        return null;
    }
}
