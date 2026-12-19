package br.com.prisonrankup.game;

import br.com.prisonrankup.core.*;
import br.com.prisonrankup.data.PrisonData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import java.util.*;

/** Explicit whitelist; named/enhanced/custom items never vanish through bulk sale. */
public final class InventorySales {
    public static final Map<String,Long> PRICES;
    static {var p=new LinkedHashMap<String,Long>();for(var f:br.com.prisonrankup.farm.FarmRules.FARMS)p.put(f.item(),f.unitPrice());p.putAll(Map.of("minecraft:bone",5L,"minecraft:rotten_flesh",3L,"minecraft:string",4L,"minecraft:gunpowder",6L,"minecraft:ender_pearl",40L,"minecraft:blaze_rod",25L,"minecraft:iron_ingot",10L,"minecraft:gold_ingot",15L,"minecraft:coal",4L));p.putAll(ResourcePrices.ALL);for(var t:br.com.prisonrankup.spawner.SpawnerCatalog.ALL)p.put(t.drop(),t.dropPrice()); for(var c:br.com.prisonrankup.farm.CropEconomy.catalog()){p.put(c.product(),c.sell());} PRICES=Collections.unmodifiableMap(p);}
    public static long sell(ServerPlayer player) {
        var p=PrisonData.get(player.level()).profile(player);long value=0;var slots=new ArrayList<Integer>();
        for(int i=0;i<36;i++){var stack=player.getInventory().getItem(i);if(stack.isEmpty()||br.com.prisonrankup.compat.ItemData.has(stack))continue;long price=PRICES.getOrDefault(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).toString(),0L);if(price>0){value=Balance.add(value,Balance.multiply(price,stack.getCount(),"Venda item"),"Inventory sale");slots.add(i);}}
        Economy.reward(p,value,0,0);slots.forEach(i->player.getInventory().setItem(i,net.minecraft.world.item.ItemStack.EMPTY));PrisonData.get(player.level()).setDirty();return value;
    }
    public static java.util.List<String> preview(ServerPlayer player){var lines=new ArrayList<String>();long total=0;for(var stack:player.getInventory().getNonEquipmentItems()){if(stack.isEmpty()||br.com.prisonrankup.compat.ItemData.has(stack))continue;long price=PRICES.getOrDefault(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).toString(),0L);if(price>0){long value=Balance.multiply(price,stack.getCount(),"Venda item");total=Balance.add(total,value,"Total");lines.add(stack.getHoverName().getString()+" ×"+stack.getCount()+" • $"+price+"/un = $"+value);}}lines.add(0,"Total: $"+total+" • plain items without names or upgrades");return lines;}
}
