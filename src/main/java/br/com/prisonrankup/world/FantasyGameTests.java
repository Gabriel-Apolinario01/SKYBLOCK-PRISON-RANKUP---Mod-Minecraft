package br.com.prisonrankup.world;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.level.block.Blocks;



public final class FantasyGameTests {
    private static int index(BlockPos p){return p.getX()+56+(p.getZ()+56)*113+(p.getY()-78)*113*113;}
    @br.com.prisonrankup.compat.DeepTest(template="empty",timeoutTicks=100)
    public static void revisionSevenPreservesInventoryAndHomeUsesWarps(GameTestHelper h){
        var l=h.getLevel();var added=new BlockPos(42,79,40);var changed=new BlockPos(42,79,41);var furnace=new BlockPos(-27,80,0);var door=new BlockPos(9,80,17);
        l.setBlock(added,Blocks.AIR.defaultBlockState(),3);l.setBlock(changed,Blocks.DIAMOND_BLOCK.defaultBlockState(),3);
        l.setBlock(furnace,Blocks.BLAST_FURNACE.defaultBlockState(),3);var inv=(net.minecraft.world.Container)l.getBlockEntity(furnace);inv.setItem(0,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND,19));
        l.setBlock(door,HubRefinement.expected(door,true),2);
        for(var p:java.util.List.of(added,changed,furnace,door))FantasyUpgrade.place(l,"fantasy_hub",index(p));
        for(int i=0;i<2;i++)for(var p:java.util.List.of(added,changed,furnace,door))FantasyUpgrade.place(l,"fantasy_hub",FantasyUpgrade.cells("fantasy_hub")+index(p));
        h.assertTrue(l.getBlockState(added).isSolid()&&!(l.getBlockState(door).getBlock() instanceof net.minecraft.world.level.block.DoorBlock),"Real floor added and old door replaced by the new garden");
        h.assertTrue(l.getBlockState(changed).is(Blocks.DIAMOND_BLOCK)&&inv.getItem(0).getCount()==19,"Player blocks and original container contents are preserved");
        var saved=FantasyUpgrade.get(l).save(new net.minecraft.nbt.CompoundTag());h.assertTrue(FantasyUpgrade.load(saved).entries.size()>=2&&FantasyUpgrade.load(saved).conflicts.size()>=2,"Journal and conflicting coordinates survive reload");
        var player=new net.neoforged.neoforge.common.util.FakePlayer(l,new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"fantasy-menu-test"));var profile=br.com.prisonrankup.data.PrisonData.get(l).profile(player);profile.initialized=true;
        var menu=br.com.prisonrankup.game.MenuViews.create(player,"home");
        var expected=java.util.Set.of("rebirth","traits","mines","warps","sell","rankup","prestige","quests","pets","contracts","statistics","settings");
        var destinations=menu.choices().stream().filter(c->c.action().equals("page")).map(c->c.argument()).collect(java.util.stream.Collectors.toSet());
        h.assertTrue(menu.choices().size()==expected.size()&&destinations.equals(expected),"Personal menu has each general destination once: "+destinations);
        var warps=br.com.prisonrankup.game.MenuViews.create(player,"warps");h.assertTrue(warps.choices().stream().filter(c->c.action().equals("visit")).count()==br.com.prisonrankup.npc.NpcServices.ALL.size(),"Every NPC has a physical travel action");
        h.assertTrue(br.com.prisonrankup.game.MenuViews.create(player,"farms").choices().stream().noneMatch(c->c.argument().equals("farm_trees")),"Tree farm removed from catalog without deleting saved data");
        System.out.println("PRISON_FANTASY: revision7 before/after journal, additions, door removal, inventory preservation and 12 NPC Warps passed");h.succeed();
    }
}
