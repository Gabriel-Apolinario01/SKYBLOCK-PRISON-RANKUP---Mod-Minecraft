package br.com.prisonrankup.world;
import net.minecraft.core.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;

/** Stable geometry for the themed route, mine galleries and small Plot furnishing cleanup. */
final class FantasyRoutes {
    static Block stone(int rank){return rank<5?Blocks.STONE_BRICKS:rank<10?Blocks.DEEPSLATE_BRICKS:rank<15?Blocks.PRISMARINE_BRICKS:rank<20?Blocks.RED_NETHER_BRICKS:Blocks.PURPUR_BLOCK;}
    static BlockState road(int rank,BlockPos p){
        var road=new RoadRefinement(rank);int x=p.getX()-road.start,z=p.getZ(),y=p.getY(),m=x%24;boolean bay=m>=7&&m<=17;int edge=bay?6:4;
        if(Math.abs(z)>edge)return Blocks.AIR.defaultBlockState();
        boolean border=Math.abs(z)==edge||bay&&(m==7||m==17)&&Math.abs(z)>=4;
        if(y==78)return stone(rank).defaultBlockState();
        if(y==79)return (border?Blocks.SMOOTH_STONE:z==0?Blocks.SMOOTH_SANDSTONE:Math.floorMod(x+z,5)==0?Blocks.MOSSY_STONE_BRICKS:Blocks.STONE_BRICKS).defaultBlockState();
        if(border&&y<=81)return Blocks.STONE_BRICK_WALL.defaultBlockState();
        if(bay&&m==12){
            int az=Math.abs(z);
            if(az==5&&y<=85)return (y==80?stone(rank):Blocks.STRIPPED_SPRUCE_LOG).defaultBlockState();
            if(az<=4&&y==88-az/2)return Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING,z<0?Direction.SOUTH:Direction.NORTH);
            if(az==2&&y==86)return Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING,true);
        }
        return Blocks.AIR.defaultBlockState();
    }
    static BlockState mineBefore(int rank,BlockPos p){int x=p.getX()-PrisonWorld.MINES.get(rank).centerX(),z=p.getZ(),y=p.getY();
        var base=new PrisonBlueprint("mine:"+rank).mine(x,y,z);
        if(z>=10&&z<=16&&y<=89){var detail=MineDecor.legacy(rank,x+16+(z-10)*33+(y-79)*33*7);if(detail!=null)base=detail;}
        return base==null?Blocks.AIR.defaultBlockState():base;
    }
    static BlockState mineAfter(int rank,BlockPos p){int x=p.getX()-PrisonWorld.MINES.get(rank).centerX(),z=p.getZ(),y=p.getY(),ax=Math.abs(x),az=Math.abs(z);
        var before=mineBefore(rank,p);
        if(y==79&&(ax>8||az>8)&&!(x==9&&z==0))return (ax==10||az==10?Blocks.SMOOTH_SANDSTONE:stone(rank)).defaultBlockState();
        // Tall illuminated glyph panels are intentionally untouched.
        if(x==-16&&y>=85)return before;
        if(ax==16&&az<=4&&y>=83){if(az==4&&y<=85)return Blocks.STONE_BRICK_WALL.defaultBlockState();return Blocks.AIR.defaultBlockState();}
        if(ax==13&&az==13){if(y<=82)return Blocks.COBBLESTONE_WALL.defaultBlockState();if(y==83)return Blocks.LANTERN.defaultBlockState();return Blocks.AIR.defaultBlockState();}
        if(z==14&&y==83&&ax<=6)return Blocks.AIR.defaultBlockState();
        // A roofed viewing pergola replaces the isolated copper bar and floating lights.
        if(z>=13){
            if(y==79)return stone(rank).defaultBlockState();
            if(z==15&&ax%8==6&&y<=84)return Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState();
            if(y==85&&z==15)return Blocks.SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS,Direction.Axis.X);
            if(y==86&&z>=14)return Blocks.SPRUCE_SLAB.defaultBlockState();
            if(y==85&&z==14&&x%8==0)return Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING,true);
            if(y>=80)return Blocks.AIR.defaultBlockState();
        }
        return before;
    }
    static BlockState plotAfter(BlockPos local,BlockState old){int x=local.getX(),y=local.getY(),z=local.getZ();
        // Only the four original corner lamps and the decorative tree are touched.
        if(Math.abs(x)==23&&Math.abs(z)==23&&y>=80&&y<=83)return (y==83?Blocks.LANTERN:Blocks.COBBLESTONE_WALL).defaultBlockState();
        if((x==16&&z==-14&&old.is(Blocks.OAK_LOG))||old.is(Blocks.OAK_LEAVES))return Blocks.AIR.defaultBlockState();
        return old;
    }
}
