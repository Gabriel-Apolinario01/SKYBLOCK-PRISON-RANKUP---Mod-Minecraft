package br.com.prisonrankup.farm;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.*;

/** Compact, real planting beds. Place all supports before crops receive neighbour updates. */
final class FarmModule {
    /** Only the exact protected legacy bed is eligible; preserve unexpected blocks and storage. */
    static void repairLegacy(ServerLevel level,BlockPos at,String id) {
        if(!id.equals("sugar_cane")&&!id.equals("cocoa")||!level.getBlockState(at).is(Blocks.BARREL))return;
        for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++) {
            if(x==0&&z==0)continue;
            var pos=at.offset(x,0,z);var state=level.getBlockState(pos);
            if(!level.getBlockState(pos.below()).is(Blocks.DIRT))return;
            if(id.equals("cocoa")?!state.is(Blocks.JUNGLE_LOG):!state.isAir()&&!state.is(Blocks.SUGAR_CANE))return;
        }
        if(!level.getBlockState(at.below()).is(Blocks.WATER))return;
        place(level,at,id);
    }
    static Block machine(String id) {
        return switch(id) {
            case "auto_farmer" -> Blocks.COMPOSTER;
            case "auto_harvester" -> Blocks.OBSERVER;
            case "collector" -> Blocks.HOPPER;
            case "sell_chest" -> Blocks.CHEST;
            default -> throw new IllegalArgumentException("Unknown machine.");
        };
    }
    static void place(ServerLevel level,BlockPos at,String id) {
        boolean crop=java.util.Set.of("wheat","carrot","potato","beetroot").contains(id);
        for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++) {
            boolean water=x==0&&z==0||id.equals("sugar_cane")&&Math.abs(x)==1&&Math.abs(z)==1;
            var soil=water?Blocks.WATER.defaultBlockState():crop?Blocks.FARMLAND.defaultBlockState().setValue(FarmlandBlock.MOISTURE,7)
                :id.equals("nether_wart")?Blocks.SOUL_SAND.defaultBlockState():Blocks.DIRT.defaultBlockState();
            level.setBlock(at.offset(x,-1,z),soil,3);
        }
        if(!level.getBlockState(at).is(Blocks.BARREL))level.setBlock(at,Blocks.BARREL.defaultBlockState(),3);
        if(id.equals("cocoa")) {
            for(int x:new int[]{-1,1})for(int z:new int[]{-1,1})level.setBlock(at.offset(x,0,z),Blocks.JUNGLE_LOG.defaultBlockState(),3);
            for(Direction side:Direction.Plane.HORIZONTAL) {
                BlockPos pod=at.relative(side);
                level.setBlock(pod,Blocks.COCOA.defaultBlockState().setValue(CocoaBlock.FACING,side.getClockWise()),3);
            }
            return;
        }
        Block plant=switch(id) {
            case "wheat" -> Blocks.WHEAT;case "carrot" -> Blocks.CARROTS;case "potato" -> Blocks.POTATOES;
            case "beetroot" -> Blocks.BEETROOTS;case "pumpkin" -> Blocks.PUMPKIN;case "melon" -> Blocks.MELON;
            case "sugar_cane" -> Blocks.SUGAR_CANE;case "trees" -> Blocks.OAK_LOG;
            case "nether_wart" -> Blocks.NETHER_WART;default -> Blocks.HAY_BLOCK;
        };
        for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++) {
            if(x==0&&z==0||id.equals("sugar_cane")&&Math.abs(x)==1&&Math.abs(z)==1)continue;
            // All soil is already installed. Do not pop adjacent new crops while a freshly
            // generated Plot's asynchronous skylight updates are still being processed.
            level.setBlock(at.offset(x,0,z),plant.defaultBlockState(),2 | 16);
        }
    }
    static void growth(ServerLevel level,BlockPos at,int progress) {
        for(BlockPos pos:BlockPos.betweenClosed(at.offset(-1,0,-1),at.offset(1,0,1))) {
            var state=level.getBlockState(pos);var next=state;
            if(state.getBlock() instanceof CropBlock crop)next=crop.getStateForAge(Math.min(crop.getMaxAge(),progress*crop.getMaxAge()/1200));
            else if(state.is(Blocks.COCOA))next=state.setValue(CocoaBlock.AGE,Math.min(2,progress*2/1200));
            else if(state.is(Blocks.NETHER_WART))next=state.setValue(NetherWartBlock.AGE,Math.min(3,progress*3/1200));
            if(!state.equals(next))level.setBlock(pos,next,2);
        }
    }
}
