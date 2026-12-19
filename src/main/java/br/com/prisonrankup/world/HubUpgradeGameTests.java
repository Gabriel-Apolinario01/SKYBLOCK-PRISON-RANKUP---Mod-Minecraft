package br.com.prisonrankup.world;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.level.block.Blocks;



public final class HubUpgradeGameTests {
    private static int index(BlockPos p){return p.getX()+32+(p.getZ()+32)*65+(p.getY()-78)*65*65;}
    @br.com.prisonrankup.compat.DeepTest(template="empty",timeoutTicks=100)
    public static void hubJournalPreservesChangedBlocksAndContainers(GameTestHelper h){
        var level=h.getLevel();var generated=new BlockPos(2,80,20);var changed=new BlockPos(0,80,20);var container=new BlockPos(1,80,20);
        level.setBlock(generated,HubRefinement.expected(generated,false),3);level.setBlock(changed,Blocks.DIAMOND_BLOCK.defaultBlockState(),3);level.setBlock(container,Blocks.CHEST.defaultBlockState(),3);
        var chest=(net.minecraft.world.level.block.entity.ChestBlockEntity)level.getBlockEntity(container);chest.setItem(0,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND,27));
        for(var p:java.util.List.of(generated,changed,container))HubRefinement.place(level,index(p));
        var saved=HubRefinement.get(level).save(new net.minecraft.nbt.CompoundTag());
        h.assertTrue(saved.getCompoundOrEmpty("changes").getCompoundOrEmpty(Long.toString(generated.asLong())).getCompoundOrEmpty("before").getStringOr("Name","").equals("minecraft:air"),"Air additions have a recoverable before state");
        for(int round=0;round<2;round++)for(var p:java.util.List.of(generated,changed,container))HubRefinement.place(level,HubRefinement.CELLS+index(p));
        h.assertTrue(level.getBlockState(generated).is(Blocks.IRON_BARS),"The generated gate is physically updated");
        h.assertTrue(level.getBlockState(changed).is(Blocks.DIAMOND_BLOCK)&&level.getBlockEntity(container)==chest&&chest.getItem(0).getCount()==27,"Player materials and container contents survive repeated updates");
        h.assertTrue(HubRefinement.load(saved).conflicts.size()>=2,"Specific conflicting coordinates persist in the migration journal");h.succeed();
    }
}
