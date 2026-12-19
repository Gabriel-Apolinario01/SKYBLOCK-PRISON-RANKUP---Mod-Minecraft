package br.com.prisonrankup.farm;
import br.com.prisonrankup.data.PrisonData;
import br.com.prisonrankup.game.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.item.*;



public final class CropEconomyGameTests {
    @br.com.prisonrankup.compat.DeepTest(template="empty",timeoutTicks=100)
    public static void pricesDeliveryUnlockAndSaleConfirmation(GameTestHelper h){
        var level=br.com.prisonrankup.world.PrisonWorld.level(h.getLevel().getServer());var player=new net.neoforged.neoforge.common.util.FakePlayer(level,new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"crop-shop-test"));var p=PrisonData.get(level).profile(player);p.initialized=true;p.rank=3;p.highestRank=3;p.money=10000;
        var at=br.com.prisonrankup.npc.NpcServices.find("farms").visitor();player.snapTo(at.getX()+.5,at.getY(),at.getZ()+.5,0,0);
        CropPurchases.buy(player,"potato");h.assertTrue(p.money==9990&&player.getInventory().countItem(Items.POTATO)==1,"Potato costs exactly $10 for one item");
        h.assertTrue(InventorySales.sell(player)==10&&p.money==10000&&player.getInventory().countItem(Items.POTATO)==0,"Potato resale returns $10 and removes exactly one item");
        boolean denied=false;try{CropPurchases.buy(player,"carrot");}catch(IllegalArgumentException ex){denied=true;}h.assertTrue(denied&&p.money==10000,"Locked carrot purchase cannot spend Money");
        p.rank=8;p.highestRank=8;CropPurchases.buy(player,"carrot");h.assertTrue(p.money==9800&&player.getInventory().countItem(Items.CARROT)==1,"Unlocked carrot costs $200 per unit");
        h.assertTrue(InventorySales.sell(player)==200&&p.money==10000,"Carrot resale returns the same $200 unit price");
        for(var o:ShopService.offers()){String item=net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(o.item().get()).toString();h.assertTrue(o.price()>=InventorySales.PRICES.getOrDefault(item,0L)*o.count(),"No direct buy/sell arbitrage for "+o.id());}
        player.getInventory().add(new ItemStack(Items.POTATO,2));SaleConfirmation.prepare(player,"inventory");player.getInventory().add(new ItemStack(Items.POTATO,1));denied=false;try{SaleConfirmation.require(player,"inventory");}catch(IllegalArgumentException ex){denied=true;}h.assertTrue(denied,"Changing quantities invalidates an old sale quote");
        SaleConfirmation.prepare(player,"inventory");SaleConfirmation.require(player,"inventory");h.assertTrue(InventorySales.sell(player)==30,"Fresh legacy confirmation sells exactly three potatoes");
        denied=false;try{SaleConfirmation.require(player,"inventory");}catch(IllegalArgumentException ex){denied=true;}h.assertTrue(denied,"Confirmation cannot be replayed");
        System.out.println("PRISON_CROP_ECONOMY: exact potato/carrot prices, real items, rank gate, all shop resale prices, stale quote and replay rejection passed");h.succeed();
    }
}
