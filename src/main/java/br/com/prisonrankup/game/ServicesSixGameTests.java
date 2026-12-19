package br.com.prisonrankup.game;

import br.com.prisonrankup.compat.*;
import br.com.prisonrankup.data.PrisonData;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.*;
import net.minecraft.world.inventory.ContainerInput;

public final class ServicesSixGameTests {
    @DeepTest(template="empty",timeoutTicks=100,batch="services_six")
    public static void escrowConfirmCancelAndRestartAreExact(GameTestHelper h) {
        var player=new net.neoforged.neoforge.common.util.FakePlayer(h.getLevel(),new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"sale-escrow-test"));
        var p=PrisonData.get(player.level()).profile(player);p.initialized=true;
        long expected=17*InventorySales.PRICES.get("minecraft:iron_ingot");
        var menu=new SellItemsMenu(1,player.getInventory(),player);player.containerMenu=menu;
        player.getInventory().setItem(9,new ItemStack(Items.IRON_INGOT,17));
        menu.clicked(54,0,ContainerInput.QUICK_MOVE,player);
        h.assertTrue(player.getInventory().getItem(9).isEmpty()&&p.saleEscrow.size()==1&&p.money==0,"Items move into persistent escrow without an early payment");
        menu.clicked(49,0,ContainerInput.PICKUP,player);
        h.assertTrue(p.money==expected&&p.saleEscrow.isEmpty(),"Confirmation consumes exactly the escrow and pays the shown amount");
        menu.clicked(49,0,ContainerInput.PICKUP,player);h.assertTrue(p.money==expected,"Repeated confirmation cannot pay twice");
        menu=new SellItemsMenu(2,player.getInventory(),player);player.containerMenu=menu;
        var named=new ItemStack(Items.IRON_INGOT,3);named.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,net.minecraft.network.chat.Component.literal("Keep this name"));
        player.getInventory().setItem(9,named);menu.clicked(54,0,ContainerInput.QUICK_MOVE,player);
        h.assertTrue(player.getInventory().getItem(9).getCount()==3&&p.saleEscrow.isEmpty(),"Named items cannot enter the sale area");
        player.getInventory().setItem(10,new ItemStack(Items.GOLD_INGOT,5));menu.clicked(55,0,ContainerInput.QUICK_MOVE,player);
        for(int i=0;i<36;i++)if(player.getInventory().getItem(i).isEmpty())player.getInventory().setItem(i,new ItemStack(Items.COBBLESTONE,64));
        menu.removed(player);player.containerMenu=player.inventoryMenu;
        h.assertTrue(p.pendingStacks.size()==1&&ItemStacks.load(p.pendingStacks.get(0)).getCount()==5&&p.saleEscrow.isEmpty()&&p.money==expected,"Cancel with a full inventory keeps an exact pending delivery");
        p.saleEscrow.add(ItemStacks.save(new ItemStack(Items.BONE,7)));SellItemsMenu.recover(player);SellItemsMenu.recover(player);
        h.assertTrue(p.pendingStacks.size()==2&&p.saleEscrow.isEmpty(),"Interrupted session recovery is one-time");
        h.succeed();
    }
    @DeepTest(template="empty",timeoutTicks=100,batch="services_six")
    public static void independentPlotsAndRetiredServicesKeepTheirState(GameTestHelper h) {
        var level=br.com.prisonrankup.world.PrisonWorld.level(h.getLevel().getServer());
        var player=new net.neoforged.neoforge.common.util.FakePlayer(level,new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"services-six-test"));
        var data=PrisonData.get(level);var p=data.profile(player);p.initialized=true;p.money=100000;p.rank=17;p.highestRank=17;
        int primary=p.plotId,extra=data.buyPlot(player);h.assertTrue(extra!=primary&&p.plotId==primary&&p.additionalPlots.contains(extra)&&p.money==75000,"Purchase allocates another Plot without replacing the first");
        var restored=PrisonData.load(data.save(new net.minecraft.nbt.CompoundTag())).profile(player);
        h.assertTrue(restored.additionalPlots.contains(extra)&&restored.plotId==primary,"Both Plot identities persist");
        h.assertTrue(br.com.prisonrankup.npc.NpcServices.find("enchants")==null&&br.com.prisonrankup.npc.NpcServices.find("prestige")==null,"Retired NPCs are absent");
        var home=MenuViews.create(player,"home");
        h.assertTrue(home.choices().stream().noneMatch(c->c.label().equals("Backpack")||c.argument().equals("achievements")),"Backpack and Achievements removed from Home");
        h.assertTrue(home.choices().stream().anyMatch(c->c.argument().equals("prestige")),"Prestige stays in the main menu");
        h.assertTrue(MenuViews.create(player,"warps").choices().stream().noneMatch(c->java.util.Set.of("prestige","enchants","enchanter").contains(c.argument())),"Retired services have no Warps");
        h.assertTrue(MenuViews.create(player,"sell").choices().stream().noneMatch(c->c.action().equals("farmsell")||c.action().equals("visit")),"Sell has no crop review or service warp");
        long before=p.money;boolean rejected=false;
        try{GameActions.open(player,"enchanter");}catch(IllegalArgumentException expected){rejected=true;}
        h.assertTrue(rejected&&p.money==before,"Old Enchanter packets fail safely without a charge");
        h.assertTrue(MenuViews.create(player,"pickaxe").choices().stream().anyMatch(c->c.argument().equals("enchants")),"Pickaxe enchantment system remains available");
        h.succeed();
    }
}
