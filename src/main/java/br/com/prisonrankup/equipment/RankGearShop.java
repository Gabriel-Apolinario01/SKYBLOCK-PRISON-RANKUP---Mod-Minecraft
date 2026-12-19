package br.com.prisonrankup.equipment;

import br.com.prisonrankup.core.Balance;
import br.com.prisonrankup.data.PrisonData;
import br.com.prisonrankup.game.MenuStar;
import br.com.prisonrankup.npc.NpcServices;
import java.util.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;

public final class RankGearShop {
    public static void buy(ServerPlayer player,String argument){
        String[] parts=argument.split(":",-1);
        if(parts.length!=2||!Set.of("armor","bow").contains(parts[0]))throw new IllegalArgumentException("Invalid equipment offer.");
        boolean armor=parts[0].equals("armor");int rank;
        try{rank=Integer.parseInt(parts[1]);}catch(NumberFormatException ex){throw new IllegalArgumentException("Invalid Rank.");}
        if(!NpcServices.near(player,armor?"blacksmith":"archer"))throw new IllegalArgumentException("Visit the "+(armor?"Blacksmith":"Archer")+" to buy equipment.");
        var data=PrisonData.get(player.level());var p=data.profile(player);var offer=RankGear.get(rank);long cost=RankGear.price(rank,armor);
        if(!RankGear.canBuy(p,rank,armor))throw new IllegalArgumentException("Requires Rank "+Balance.rankName(rank)+" and $"+cost+".");
        List<String> pending=new ArrayList<>();
        for(String part:armor?List.of("helmet","chestplate","leggings","boots"):List.of("bow")){
            String id=armor?offer.material()+"_"+part:"bow";
            var item=BuiltInRegistries.ITEM.getValue(br.com.prisonrankup.compat.Ids.of("minecraft",id));
            var stack=new ItemStack(item);
            stack.set(DataComponents.CUSTOM_NAME,Component.literal("Rank "+Balance.rankName(rank)+" "+(armor?part.substring(0,1).toUpperCase(Locale.ROOT)+part.substring(1):"Bow")));
            stack.enchant(player.registryAccess().getOrThrow(armor?Enchantments.PROTECTION:Enchantments.POWER),armor?offer.protection():offer.power());
            // Individual rank durability provides a real upgrade even when material/enchant tier repeats.
            int durability=stack.getMaxDamage();stack.set(DataComponents.MAX_DAMAGE,Math.max(1,durability*(100+rank*15)/100));
            br.com.prisonrankup.compat.ItemData.mutable(stack).putInt("DeepGearRank",rank);
            pending.add(br.com.prisonrankup.compat.ItemStacks.save(stack));
        }
        // Every output is validated/serialized before the debit. Full inventory keeps the complete delivery.
        p.money-=cost;p.pendingStacks.addAll(pending);data.setDirty();MenuStar.deliver(player);
    }
}
