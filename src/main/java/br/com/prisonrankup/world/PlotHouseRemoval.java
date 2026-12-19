package br.com.prisonrankup.world;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.*;

/** Bounded one-time migration. Never remove a container, machine, or changed material. */
final class PlotHouseRemoval {
    static final int VOLUME=13*13*6;
    static void place(ServerLevel level,int plot,int cursor) {
        int x=-18+cursor%13,z=-18+cursor/13%13,y=79+cursor/(13*13);
        var pos=new BlockPos(x,y,PrisonWorld.plotBaseZ(plot)+z);
        if(level.getBlockEntity(pos)!=null)return;
        var state=level.getBlockState(pos);Block expected=null;
        if(y==79)expected=Blocks.OAK_PLANKS;
        else if(y==84)expected=Blocks.OAK_SLAB;
        else if(x==-18||x==-6||z==-18||z==-6) {
            if(z==-6&&x>=-13&&x<=-11&&y<=82)return;
            expected=(x==-18||x==-6)&&(z==-18||z==-6)?Blocks.OAK_LOG:y==82?Blocks.GLASS_PANE:Blocks.OAK_PLANKS;
        } else if(y==83&&x==-12&&z==-12)expected=Blocks.LANTERN;
        if(expected!=null&&state.is(expected))level.setBlock(pos,(y==79?Blocks.POLISHED_ANDESITE:Blocks.AIR).defaultBlockState(),2);
    }
}
