package br.com.prisonrankup.world;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;

/** Physical, lit pedestrian connection from the hub to each quarry entrance. */
final class PrisonRoad {
    private final int start, length;
    PrisonRoad(int rank) {
        start = rank == 0 ? 33 : PrisonWorld.MINES.get(rank-1).centerX()+17;
        length = PrisonWorld.MINES.get(rank).centerX()-16-start;
    }
    int volume() { return length*9*7; }
    void place(ServerLevel level, int index) {
        int x=index%length, z=index/length%9-4, y=78+index/(length*9);
        var block = y == 79 ? (Math.abs(z)==4 ? Blocks.DEEPSLATE_BRICKS : z==0 ? net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(br.com.prisonrankup.compat.Ids.of("minecraft:yellow_concrete")) : Blocks.STONE_BRICKS)
            : y == 78 ? Blocks.DEEPSLATE_BRICKS
            : Math.abs(z)==4 && y<=81 ? Blocks.IRON_BARS
            : x%16==8 && Math.abs(z)==3 ? (y==84 ? Blocks.SEA_LANTERN : Blocks.POLISHED_DEEPSLATE) : null;
        if (block != null) GeneratedConnections.place(level,new BlockPos(start+x,y,z),block.defaultBlockState());
    }
}
