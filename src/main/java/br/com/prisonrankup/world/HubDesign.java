package br.com.prisonrankup.world;

import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;

/** Purpose-built courtyard: east gate, north cellblock, west foundry, service arcade. */
final class HubDesign {
    static BlockState block(int x,int y,int z) {
        int ax=Math.abs(x),az=Math.abs(z);
        if(y<79)return Blocks.AIR.defaultBlockState();
        if(y==79) {
            if(ax<=3||az<=3||ax>=24&&ax<=27||az>=24&&az<=27)return (az==0&&x>0?net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(br.com.prisonrankup.compat.Ids.of("minecraft:yellow_concrete")):Blocks.POLISHED_ANDESITE).defaultBlockState();
            if(ax<=8&&az<=8)return ((ax+az)%4==0?net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(br.com.prisonrankup.compat.Ids.of("minecraft:copper_block")):Blocks.DEEPSLATE_TILES).defaultBlockState();
            return ((x+z)&7)==0?Blocks.CRACKED_STONE_BRICKS.defaultBlockState():Blocks.STONE_BRICKS.defaultBlockState();
        }
        // Four watchtowers with roof overhang, lit upper windows and crenellations.
        if(ax>=27&&az>=27) {
            if(y==91||y==98)return Blocks.POLISHED_DEEPSLATE.defaultBlockState();
            if(y==99&&(ax%2==0||az%2==0))return Blocks.STONE_BRICK_WALL.defaultBlockState();
            if(y<=97&&(ax==27||ax==32||az==27||az==32))return (y>=93&&y<=95?Blocks.IRON_BARS:Blocks.DEEPSLATE_BRICKS).defaultBlockState();
            if(y==94&&ax==29&&az==29)return Blocks.SEA_LANTERN.defaultBlockState();
        }
        // Monumental east gate: ten blocks of headroom under the crossbeam.
        if(x>=29&&az<=8) {
            if(az>=6&&y<=96||y>=90&&y<=92)return Blocks.POLISHED_DEEPSLATE.defaultBlockState();
            if(y==95&&az<=5)return (az%2==0?Blocks.SEA_LANTERN:net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(br.com.prisonrankup.compat.Ids.of("minecraft:cut_copper"))).defaultBlockState();
            if(az<=5&&y<90)return Blocks.AIR.defaultBlockState();
        }
        if((ax==32||az==32)&&y<=91)return (y>=89?Blocks.IRON_BARS:Blocks.STONE_BRICKS).defaultBlockState();
        if((ax==30||az==30)&&y==88)return Blocks.STONE_BRICK_SLAB.defaultBlockState();
        // Main prison: barred cell fronts and a high central arch facing the courtyard.
        if(z>=17&&z<=26&&ax<=23) {
            if(y==89)return Blocks.DEEPSLATE_TILE_SLAB.defaultBlockState();
            if(y<=88&&(z==26||ax==23||ax>5&&x%6==0))return Blocks.STONE_BRICKS.defaultBlockState();
            if(z==17&&ax>=6&&y<=85)return (ax%6==3&&y<=82?Blocks.AIR:Blocks.IRON_BARS).defaultBlockState();
            if(y==80&&z==24&&ax>6&&ax%6==2)return net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(br.com.prisonrankup.compat.Ids.of("minecraft:gray_wool")).defaultBlockState();
            if(y==87&&z==24&&ax%6==3)return Blocks.SEA_LANTERN.defaultBlockState();
            if(ax==5&&y<=92||y==92&&ax<=5)return Blocks.CHISELED_STONE_BRICKS.defaultBlockState();
        }
        // A real ground-level forge, with coherent overhead copper pipes.
        if(x<=-27&&z>=-10&&z<=10&&y<=85)return (y==80?Blocks.BLAST_FURNACE:y==84?net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(br.com.prisonrankup.compat.Ids.of("minecraft:cut_copper")):Blocks.POLISHED_BASALT).defaultBlockState();
        if(x==-26&&az<=12&&y==87)return net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(br.com.prisonrankup.compat.Ids.of("minecraft:cut_copper")).defaultBlockState();
        if(x==-26&&az==12&&y<=87)return (y%3==0?net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(br.com.prisonrankup.compat.Ids.of("minecraft:exposed_copper")):net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(br.com.prisonrankup.compat.Ids.of("minecraft:cut_copper"))).defaultBlockState();
        // Service arcade alcoves. NPCs stand at z=-19; the avenue is z=-15.
        if(z>=-25&&z<=-18&&ax<=25) {
            if(y==87)return Blocks.DEEPSLATE_TILE_SLAB.defaultBlockState();
            if(z==-25&&y<=86)return Blocks.STONE_BRICKS.defaultBlockState();
            if(x%8==0&&y<=86&&z==-23)return Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState();
            if(y==86&&z==-21&&Math.floorMod(x,8)==4)return Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING,true);
        }
        if(ax==22&&(az==9||az==15)&&y<=84)return (y==84?Blocks.SEA_LANTERN:Blocks.POLISHED_DEEPSLATE).defaultBlockState();
        if(z==-8&&ax>=10&&ax<=16&&y==80)return Blocks.STONE_BRICK_SLAB.defaultBlockState();
        if(ax==18&&az==4&&y==80)return Blocks.FLOWER_POT.defaultBlockState();
        return Blocks.AIR.defaultBlockState();
    }
}
