package br.com.prisonrankup.world;

import br.com.prisonrankup.npc.NpcServices;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;

/** Fifteen compact stations, preserving two clear blocks in front of every NPC. */
final class MarketStalls {
    static final int VOLUME=15*7*6*7;
    static void place(ServerLevel level,int cursor){
        int n=cursor/(7*6*7),i=cursor%(7*6*7),x=i%7-3,z=i/7%6-2,y=80+i/(7*6);
        var service=NpcServices.LEGACY.get(n);var pos=service.pos().offset(x,y-80,z);
        var state=legacyState(service,x,y,z);if(state!=null)MapUpgradeBackup.place(level,pos,state);
    }
    static BlockState legacyState(NpcServices.Service service,int x,int y,int z){
        if(x< -3||x>3||z< -2||z>3||y<80||y>86)return null;
        // Side stations sit close together; back and side details never enter the neighboring queue.
        if(y<=82&&x==0&&z>=0)return null;
        BlockState state=null;boolean nature=java.util.Set.of("pets","farms").contains(service.id());
        Block wool=switch(service.id()) {case "crates","prestige","enchants"->net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(br.com.prisonrankup.compat.Ids.of("minecraft:purple_wool"));case "farms","pets"->net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(br.com.prisonrankup.compat.Ids.of("minecraft:green_wool"));case "shop","supplies"->net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(br.com.prisonrankup.compat.Ids.of("minecraft:orange_wool"));default->net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(br.com.prisonrankup.compat.Ids.of("minecraft:cyan_wool"));};
        if(Math.abs(x)==2&&(z==-2||z==1)&&y<=84)state=Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState();
        if(y==85&&Math.abs(x)<=3&&z>=-2&&z<=1)state=(Math.floorMod(x,2)==0?wool:net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(br.com.prisonrankup.compat.Ids.of("minecraft:white_wool"))).defaultBlockState();
        if(y==84&&z==2&&Math.abs(x)<=3)state=wool.defaultBlockState();
        if(y==80&&z==1&&Math.abs(x)==1)state=Blocks.SPRUCE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE,net.minecraft.world.level.block.state.properties.SlabType.TOP);
        if(y==80&&z==-2&&Math.abs(x)<=1)state=display(service.id());
        if(y==81&&z==-2&&x==-1)state=(nature?Blocks.FLOWERING_AZALEA:net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(br.com.prisonrankup.compat.Ids.of("minecraft:iron_chain"))).defaultBlockState();
        if(y==84&&z==0&&x==1)state=Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING,true);
        if(nature&&y==85&&x==3&&z>=-1&&z<=1)state=Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT,true);
        return state;
    }
    static BlockState display(String id){return (switch(id){
        case "mines"->Blocks.CARTOGRAPHY_TABLE;case "pickaxe"->Blocks.SMITHING_TABLE;case "swords"->Blocks.GRINDSTONE;
        case "enchants"->Blocks.BOOKSHELF;case "crates"->Blocks.ENDER_CHEST;case "farms"->Blocks.HAY_BLOCK;
        case "pets"->Blocks.MOSS_BLOCK;case "shop"->Blocks.BRICKS;case "supplies"->Blocks.MELON;
        case "bosses"->Blocks.CHISELED_POLISHED_BLACKSTONE;case "prestige"->Blocks.CHISELED_QUARTZ_BLOCK;
        case "spawners"->Blocks.CHISELED_DEEPSLATE;case "quests"->Blocks.BOOKSHELF;default->Blocks.CRAFTING_TABLE;
    }).defaultBlockState();}
}
