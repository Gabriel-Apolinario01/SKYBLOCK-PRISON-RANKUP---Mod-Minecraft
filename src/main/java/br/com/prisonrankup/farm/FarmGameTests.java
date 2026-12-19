package br.com.prisonrankup.farm;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.level.block.*;




public final class FarmGameTests {
    @br.com.prisonrankup.compat.DeepTest(template="empty",timeoutTicks=100)
    public static void cropsHaveRealSupportsAndGrowth(GameTestHelper helper) {
        var level=helper.getLevel();
        BlockPos cane=helper.absolutePos(new BlockPos(2,2,2)),cocoa=cane.offset(6,0,0),wheat=cane.offset(12,0,0);
        FarmModule.place(level,cane,"sugar_cane");FarmModule.place(level,cocoa,"cocoa");FarmModule.place(level,wheat,"wheat");
        var legacy=cane.offset(18,0,0);
        for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++) {
            level.setBlock(legacy.offset(x,-1,z),(x==0&&z==0?Blocks.WATER:Blocks.DIRT).defaultBlockState(),3);
            level.setBlock(legacy.offset(x,0,z),(x==0&&z==0?Blocks.BARREL:Blocks.JUNGLE_LOG).defaultBlockState(),3);
        }
        var storage=(net.minecraft.world.level.block.entity.BarrelBlockEntity)level.getBlockEntity(legacy);
        storage.setItem(0,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND,13));
        FarmModule.repairLegacy(level,legacy,"cocoa");FarmModule.repairLegacy(level,legacy,"cocoa");
        helper.assertTrue(level.getBlockState(legacy.north()).is(Blocks.COCOA)&&level.getBlockEntity(legacy)==storage&&storage.getItem(0).getCount()==13,"Legacy cocoa migration is idempotent and preserves stored items");
        helper.runAfterDelay(25,()->{
            int canes=0,pods=0;
            for(BlockPos p:BlockPos.betweenClosed(cane.offset(-1,0,-1),cane.offset(1,0,1)))if(level.getBlockState(p).is(Blocks.SUGAR_CANE)) {
                helper.assertTrue(level.getBlockState(p).canSurvive(level,p),"Each planted cane needs adjacent water");canes++;
            }
            for(BlockPos p:BlockPos.betweenClosed(cocoa.offset(-1,0,-1),cocoa.offset(1,0,1)))if(level.getBlockState(p).is(Blocks.COCOA)) {
                helper.assertTrue(level.getBlockState(p).canSurvive(level,p),"Every cocoa pod must attach to jungle wood");pods++;
            }
            helper.assertTrue(canes==4&&pods==4,"Cane and cocoa survive neighbour and fluid ticks");
            FarmModule.growth(level,cocoa,1200);FarmModule.growth(level,wheat,1200);
            helper.assertTrue(level.getBlockState(cocoa.north()).getValue(CocoaBlock.AGE)==2&&level.getBlockState(wheat.north()).getValue(CropBlock.AGE)==7,"Harvestable stage matches persisted farm progress");
            FarmModule.growth(level,cocoa,0);FarmModule.growth(level,wheat,0);
            helper.assertTrue(level.getBlockState(cocoa.north()).getValue(CocoaBlock.AGE)==0&&level.getBlockState(wheat.north()).getValue(CropBlock.AGE)==0,"Visual plants reset after harvest");
            helper.assertTrue(level.getBlockState(cane).is(Blocks.BARREL)&&level.getBlockState(cocoa).is(Blocks.BARREL),"Functional storage remains in each module");
            System.out.println("PRISON_FARMS: 4 supported cane stalks, 4 attached cocoa pods, real mature/reset crops passed");
            helper.succeed();
        });
    }
}
