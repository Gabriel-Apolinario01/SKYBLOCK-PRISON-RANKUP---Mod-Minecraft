package br.com.prisonrankup.farm;

import br.com.prisonrankup.core.Balance;
import br.com.prisonrankup.data.PrisonData;
import br.com.prisonrankup.game.*;
import net.minecraft.server.level.ServerPlayer;

/** The Farmer sells one planting item at the displayed crop price. */
public final class CropPurchases {
    public static void buy(ServerPlayer player,String id){
        buy(player,id,1);
    }
    public static void buy(ServerPlayer player,String id,int quantity){
        if(quantity!=1&&quantity!=64)throw new IllegalArgumentException("Choose 1 or 64 planting items.");
        GameActions.requireService(player,"farms");
        var crop=CropEconomy.catalog().stream().filter(c->c.id().equals(id)).findFirst().orElseThrow(()->new IllegalArgumentException("Unknown crop."));
        var data=PrisonData.get(player.level());var p=data.profile(player);
        if(p.rank<crop.rank())throw new IllegalArgumentException("Requires Rank "+Balance.rankName(crop.rank()));
        long price=Balance.multiply(crop.buy(),quantity,"Crop price");
        if(p.money<price)throw new IllegalArgumentException("Requires $"+price);
        int count=p.pendingItems.getOrDefault(crop.seed(),0);
        if(count>Integer.MAX_VALUE-quantity)throw new IllegalArgumentException("Pending delivery limit reached.");
        p.money-=price;p.pendingItems.put(crop.seed(),count+quantity);data.setDirty();ShopService.deliver(player);
    }
}
