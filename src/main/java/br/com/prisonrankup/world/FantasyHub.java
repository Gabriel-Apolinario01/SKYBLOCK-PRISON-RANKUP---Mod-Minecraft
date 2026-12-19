package br.com.prisonrankup.world;

import br.com.prisonrankup.npc.NpcServices;
import net.minecraft.core.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;

/** Open guild square, with separate service pavilions and pedestrian gardens. No doors. */
final class FantasyHub {
    static BlockState block(BlockPos p){
        int x=p.getX(),z=p.getZ(),y=p.getY(),ax=Math.abs(x),az=Math.abs(z);
        if(ax>56||az>56||ax+az>100)return Blocks.AIR.defaultBlockState();
        boolean edge=ax==56||az==56||ax+az==100;
        boolean road=ax<=3||az<=3||ax>=26&&ax<=29&&az<=29||az>=23&&az<=26&&ax<=43;
        for(var s:NpcServices.REVISION8){var v=s.visitor();if(s.front().getAxis()==Direction.Axis.Z&&Math.abs(x-v.getX())<=2&&az>=23&&az<=36||s.front().getAxis()==Direction.Axis.X&&Math.abs(z-v.getZ())<=2&&ax>=26&&ax<=43)road=true;}
        if(y==78)return Blocks.STONE_BRICKS.defaultBlockState();
        if(y==79){
            boolean garden=ax>=9&&ax<=21&&az>=8&&az<=18;
            Block base=edge?Blocks.MOSSY_STONE_BRICKS:garden?Blocks.GRASS_BLOCK:road?(Math.floorMod(x+z,7)==0?Blocks.COBBLESTONE:Blocks.STONE_BRICKS):Blocks.ANDESITE;
            if(ax==4||az==4)base=Blocks.SMOOTH_STONE;
            for(var s:NpcServices.REVISION8)if(Math.abs(x-s.pos().getX())<=5&&Math.abs(z-s.pos().getZ())<=5)base=Blocks.SPRUCE_PLANKS;
            return base.defaultBlockState();
        }
        if(x==56&&az>=4&&az<=6&&y<=81)return Blocks.STONE_BRICK_WALL.defaultBlockState();
        if(edge&&!(x==56&&az<=6)&&y<=81)return (y==80?Blocks.MOSSY_STONE_BRICKS:Blocks.STONE_BRICK_WALL).defaultBlockState();
        // Garden beds stay outside the radial paths and every service arrival.
        if(ax>=9&&ax<=21&&az>=8&&az<=18&&y==80){
            if(ax==9||ax==21||az==8||az==18)return Blocks.AZALEA_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT,true);
            if(Math.floorMod(x*7+z*11,19)==0)return ((x+z)%2==0?Blocks.CORNFLOWER:Blocks.OXEYE_DAISY).defaultBlockState();
        }
        for(int lx:new int[]{-26,26})for(int lz:new int[]{-12,12}){var lamp=lamp(x-lx,y,z-lz);if(lamp!=null)return lamp;}
        for(int lx:new int[]{-12,12})for(int lz:new int[]{-24,24}){var lamp=lamp(x-lx,y,z-lz);if(lamp!=null)return lamp;}
        // Low heraldic dais behind the spawn; the spawn and main axes remain clear.
        int dz=z-10;if(Math.abs(x)<=4&&Math.abs(dz)<=3&&y==80)return Blocks.STONE_BRICK_SLAB.defaultBlockState();
        if(x==0&&dz==0&&y<=84)return (y==84?Blocks.AMETHYST_CLUSTER:Blocks.CHISELED_STONE_BRICKS).defaultBlockState();
        for(var s:NpcServices.REVISION8){var station=station(s,x-s.pos().getX(),y,z-s.pos().getZ());if(station!=null)return station;}
        return Blocks.AIR.defaultBlockState();
    }
    static BlockState lamp(int x,int y,int z){
        if(z!=0)return null;
        if(x==0&&y>=80&&y<=82)return (y==80?Blocks.MOSSY_COBBLESTONE:Blocks.COBBLESTONE_WALL).defaultBlockState();
        if(x==0&&y==83)return Blocks.SPRUCE_FENCE.defaultBlockState();
        if((x==0||x==1)&&y==84)return Blocks.SPRUCE_SLAB.defaultBlockState();
        if(x==1&&y==83)return Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING,true);
        return null;
    }
    static BlockState station(NpcServices.Service s,int dx,int y,int dz){
        var f=s.front();int x=f.getStepZ()*dx-f.getStepX()*dz,z=f.getStepX()*dx+f.getStepZ()*dz;
        if(Math.abs(x)>4||z< -4||z>2||y<80||y>89)return null;
        boolean nature=java.util.Set.of("pets","farms","plot").contains(s.id());
        Block roof=switch(s.id()){case "enchants","prestige","crates"->Blocks.DARK_PRISMARINE;case "pets","farms","plot"->Blocks.MOSS_BLOCK;case "swords","pickaxe","spawners"->Blocks.DEEPSLATE_TILES;default->Blocks.SPRUCE_PLANKS;};
        BlockState state=null;
        if(Math.abs(x)==3&&(z==-3||z==1)&&y<=85)state=(y==80?Blocks.STONE_BRICKS:Blocks.STRIPPED_SPRUCE_LOG).defaultBlockState();
        if(y==85&&(z==-3||z==1)&&Math.abs(x)<=3)state=Blocks.SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS,Direction.Axis.X);
        if(y==89-Math.min(3,Math.abs(x))&&z<=2)state=roof.defaultBlockState();
        if(y==80&&z==1&&Math.abs(x)<=2)state=Blocks.SPRUCE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE,SlabType.TOP);
        if(y==80&&z==-3&&Math.abs(x)<=2)state=display(s.id(),x).defaultBlockState();
        if(y==81&&z==-3&&Math.abs(x)==2)state=(nature?Blocks.FLOWERING_AZALEA:Blocks.BOOKSHELF).defaultBlockState();
        if(y==84&&z==1&&Math.abs(x)==2)state=Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING,true);
        if(state==null)return null;
        return state.rotate(switch(f){case NORTH->Rotation.CLOCKWISE_180;case EAST->Rotation.COUNTERCLOCKWISE_90;case WEST->Rotation.CLOCKWISE_90;default->Rotation.NONE;});
    }
    private static Block display(String id,int x){return switch(id){
        case "swords","pickaxe","mines"->x==0?Blocks.ANVIL:Blocks.SMITHING_TABLE;
        case "enchants","prestige"->x==0?Blocks.ENCHANTING_TABLE:Blocks.CHISELED_BOOKSHELF;
        case "farms"->x==0?Blocks.COMPOSTER:Blocks.HAY_BLOCK;
        case "pets"->x==0?Blocks.MOSS_BLOCK:Blocks.FLOWERING_AZALEA;
        case "crates"->x==0?Blocks.ENDER_CHEST:Blocks.AMETHYST_BLOCK;
        case "supplies","shop"->x==0?Blocks.CRAFTING_TABLE:Blocks.BARREL;
        case "spawners"->x==0?Blocks.CHISELED_STONE_BRICKS:Blocks.CRYING_OBSIDIAN;
        case "bosses"->x==0?Blocks.LODESTONE:Blocks.POLISHED_BLACKSTONE_BRICKS;
        case "quests","rankup"->x==0?Blocks.LECTERN:Blocks.BOOKSHELF;
        default->x==0?Blocks.CARTOGRAPHY_TABLE:Blocks.BARREL;
    };}
}
