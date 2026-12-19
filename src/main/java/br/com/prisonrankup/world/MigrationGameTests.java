package br.com.prisonrankup.world;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;




public final class MigrationGameTests {
    @br.com.prisonrankup.compat.DeepTest(template="empty",timeoutTicks=100)
    public static void legacyHouseRemovalPreservesStorageAndPlayerBlocks(GameTestHelper helper) {
        var level=PrisonWorld.level(helper.getLevel().getServer());int plot=124;
        int base=PrisonWorld.plotBaseZ(plot);
        var wall=new BlockPos(-18,81,base-12);var roof=new BlockPos(-12,84,base-12);
        var changed=new BlockPos(-6,81,base-12);var chest=new BlockPos(-16,80,base-16);
        level.setBlock(wall,Blocks.OAK_PLANKS.defaultBlockState(),3);
        level.setBlock(roof,Blocks.OAK_SLAB.defaultBlockState(),3);
        level.setBlock(changed,Blocks.DIAMOND_BLOCK.defaultBlockState(),3);
        level.setBlock(chest,Blocks.CHEST.defaultBlockState(),3);
        var storage=(ChestBlockEntity)level.getBlockEntity(chest);
        var precious=new ItemStack(Items.DIAMOND,37);precious.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,net.minecraft.network.chat.Component.literal("Preservar"));
        storage.setItem(0,precious);
        for(int round=0;round<2;round++)for(int i=0;i<PlotHouseRemoval.VOLUME;i++)PlotHouseRemoval.place(level,plot,i);
        helper.assertTrue(level.isEmptyBlock(wall)&&level.isEmptyBlock(roof),"Legacy generated wall and roof must disappear");
        helper.assertTrue(level.getBlockState(changed).is(Blocks.DIAMOND_BLOCK),"Player's different material must survive migration");
        helper.assertTrue(level.getBlockEntity(chest)==storage&&ItemStack.isSameItemSameComponents(storage.getItem(0),precious)&&storage.getItem(0).getCount()==37,"Storage and named items survive repeated removal");
        var old=new CompoundTag();old.putInt("schema",1);old.putInt("mapRevision",2);
        var structures=new CompoundTag();structures.putInt("hub",-1);structures.putInt("plot:124",-1);structures.putInt("mine:0",-1);old.put("structures",structures);
        var mine=new CompoundTag();mine.putInt("cursor",-1);mine.putLong("nextReset",999999);var mines=new CompoundTag();mines.put("0",mine);old.put("mines",mines);
        var migrated=PrisonWorldData.load(old);
        helper.assertTrue(migrated.ready("plot:124")&&migrated.structures.containsKey("house_removal:124")&&migrated.structures.containsKey("letter:0"),"Migration queues only necessary structures and keeps the existing plot ready");
        helper.assertTrue(migrated.mines.get(0).nextReset==0,"Old stone Mine A is scheduled for safe wood refill");
        migrated.structures.put("house_removal:124",-1);migrated.structures.put("hub",-1);
        var again=PrisonWorldData.load(migrated.save(new CompoundTag()));
        helper.assertTrue(again.ready("hub")&&again.ready("house_removal:124"),"Reload cannot replay completed migrations");
        System.out.println("PRISON_MIGRATION: old house removed twice, named storage preserved, palette queued, migration idempotent");
        helper.succeed();
    }
}
