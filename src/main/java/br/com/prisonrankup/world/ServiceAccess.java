package br.com.prisonrankup.world;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;

final class ServiceAccess {
    static final int VOLUME=5;
    static void place(ServerLevel level,int index){
        BlockPos pos=new BlockPos(-22,80+index,9);var state=level.getBlockState(pos);
        if(state.is(Blocks.POLISHED_DEEPSLATE)||state.is(Blocks.SEA_LANTERN))MapUpgradeBackup.place(level,pos,Blocks.AIR.defaultBlockState());
    }
}
