package br.com.prisonrankup.world;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;

/** Resolve actual neighbour shapes and notify neighbours; flags=2 alone leaves stale bars. */
final class GeneratedConnections {
    static void place(ServerLevel level,BlockPos pos,BlockState state){
        level.setBlock(pos,Block.updateFromNeighbourShapes(state,level,pos),3);
    }
    static void repair(ServerLevel level,BlockPos pos){
        var state=level.getBlockState(pos);
        if(state.getBlock() instanceof IronBarsBlock||state.getBlock() instanceof FenceBlock||state.getBlock() instanceof WallBlock)
            place(level,pos,state);
    }
}
