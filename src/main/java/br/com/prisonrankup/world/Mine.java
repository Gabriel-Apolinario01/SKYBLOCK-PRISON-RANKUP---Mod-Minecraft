package br.com.prisonrankup.world;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Immutable mine definition. Mutable state always belongs to a particular save. */
public final class Mine {
    public static final int WIDTH = 17;
    public static final int HEIGHT = 14;
    public static final int VOLUME = WIDTH * WIDTH * HEIGHT;
    private final int rank;
    private final String name;
    private final Block[] palette;
    private final long baseValue;
    private final BlockPos origin, minimum, maximum, spawn;
    private final int width, length, volume;

    Mine(int rank, String name, long baseValue, Block... palette) {
        this.rank = rank;
        this.name = name;
        this.baseValue = baseValue;
        this.palette = palette.clone();
        var definition = SchematicCatalog.mine(rank);
        origin = SchematicCatalog.mineOrigin(rank);
        var lo = definition.pitMin(); var hi = definition.pitMax();
        minimum = origin.offset(lo[0]+1,lo[1]+1,lo[2]+1);
        maximum = origin.offset(hi[0]-1,hi[1],hi[2]-1);
        spawn = origin.offset(definition.mineArrival());
        width = maximum.getX()-minimum.getX()+1;
        length = maximum.getZ()-minimum.getZ()+1;
        volume = width*length*(maximum.getY()-minimum.getY()+1);
    }

    public int rank() { return rank; }
    public String name() { return name; }
    public long baseValue() { return baseValue; }
    public BlockPos origin() { return origin; }
    public BlockPos minimum() { return minimum; }
    public BlockPos maximum() { return maximum; }
    public int width() { return width; }
    public int length() { return length; }
    public int volume() { return volume; }
    public int centerX() { return (minimum().getX()+maximum().getX())/2; }
    public BlockPos spawn() { return spawn; }
    public boolean contains(BlockPos pos) {
        var a=minimum(); var b=maximum();
        return pos.getX()>=a.getX()&&pos.getX()<=b.getX()&&pos.getY()>=a.getY()&&pos.getY()<=b.getY()&&pos.getZ()>=a.getZ()&&pos.getZ()<=b.getZ();
    }
    public boolean containsPlayer(BlockPos pos) {
        var a=minimum(); var b=maximum();
        return pos.getX()>=a.getX()-1&&pos.getX()<=b.getX()+1&&pos.getZ()>=a.getZ()-1&&pos.getZ()<=b.getZ()+1&&pos.getY()>=a.getY()-1&&pos.getY()<=b.getY()+3;
    }
    public int index(BlockPos pos) {
        var a=minimum(); return (pos.getY()-a.getY())*width()*length()+(pos.getZ()-a.getZ())*width()+pos.getX()-a.getX();
    }
    public BlockPos position(int index) {
        if(index<0||index>=volume())throw new IllegalArgumentException("Invalid mine block index.");
        return minimum().offset(index%width(),index/(width()*length()),index/width()%length());
    }
    /** 65/25/10 palette weights, deterministic across an interrupted refill. */
    BlockState material(int index, int cycle) {
        long n = (long) index * 0x9E3779B97F4A7C15L ^ (long) cycle * 0xBF58476D1CE4E5B9L ^ rank;
        n = (n ^ n >>> 30) * 0xBF58476D1CE4E5B9L;
        n = (n ^ n >>> 27) * 0x94D049BB133111EBL;
        int roll = (int) Long.remainderUnsigned(n ^ n >>> 31, 100);
        return palette[roll < 65 ? 0 : roll < 90 ? 1 : 2].defaultBlockState();
    }
    public long value(BlockState state) {
        // Repeated palette entries intentionally use the first matching price.
        for (int i = 0; i < palette.length; i++)
            if (state.is(palette[i])) return baseValue * (i + 1L);
        return 0;
    }
    public boolean canMine(ServerLevel level, BlockPos pos) { return PrisonWorld.canMine(level, pos); }
    public boolean consume(ServerLevel level, BlockPos pos) { return PrisonWorld.consume(level, pos); }
}
