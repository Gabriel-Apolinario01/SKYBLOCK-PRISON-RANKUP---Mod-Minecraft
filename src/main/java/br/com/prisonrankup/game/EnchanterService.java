package br.com.prisonrankup.game;

import br.com.prisonrankup.compat.*;
import br.com.prisonrankup.data.PrisonData;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.*;

/** Ordinary equipment enchantments, quoted against the exact held stack and server registry. */
public final class EnchanterService {
    public record Offer(String id,String name,int level,long price) {}
    private record Quote(String id,String stack,long expires) {}
    private static final Map<UUID,Quote> QUOTES=new HashMap<>();
    private static boolean eligible(ItemStack stack) {
        var id=net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem());
        return stack.getCount()==1&&id.getNamespace().equals("minecraft")&&(stack.is(ItemTags.ARMOR_ENCHANTABLE)||stack.is(Items.BOW)||stack.is(Items.CROSSBOW)||stack.is(Items.BOOK)||stack.is(Items.ENCHANTED_BOOK));
    }
    private static boolean compatible(ItemStack stack,Holder<Enchantment> enchantment) {
        if(!eligible(stack)||enchantment.is(EnchantmentTags.CURSE))return false;
        if(!stack.is(Items.BOOK)&&!stack.is(Items.ENCHANTED_BOOK)&&!stack.supportsEnchantment(enchantment))return false;
        var existing=EnchantmentHelper.getEnchantmentsForCrafting(stack);
        return existing.getLevel(enchantment)<enchantment.value().getMaxLevel()&&existing.keySet().stream().allMatch(e->e.equals(enchantment)||Enchantment.areCompatible(e,enchantment));
    }
    public static List<Offer> offers(ServerPlayer player) {
        var result=new ArrayList<Offer>();var stack=player.getMainHandItem();
        for(var e:player.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).listElements().toList())if(compatible(stack,e)) {
            int level=EnchantmentHelper.getEnchantmentsForCrafting(stack).getLevel(e)+1;
            String id=e.key().identifier().toString();String name=ShopService.title(e.key().identifier().getPath());
            long price=(e.value().getWeight()<=2?2500L:750L)*level*level;
            result.add(new Offer(id,name,level,price));
        }
        result.sort(Comparator.comparing(Offer::name));return result;
    }
    public static Offer prepare(ServerPlayer player,String id) {
        GameActions.requireService(player,"enchants");
        var offer=offers(player).stream().filter(o->o.id.equals(id)).findFirst().orElseThrow(()->new IllegalArgumentException("Hold one compatible armor piece, bow or book."));
        QUOTES.put(player.getUUID(),new Quote(id,ItemStacks.save(player.getMainHandItem()),player.level().getGameTime()+600));return offer;
    }
    public static void buy(ServerPlayer player,String id) {
        GameActions.requireService(player,"enchants");var quote=QUOTES.remove(player.getUUID());
        if(quote==null||!quote.id.equals(id)||quote.expires<player.level().getGameTime()||!quote.stack.equals(ItemStacks.save(player.getMainHandItem())))throw new IllegalArgumentException("Your held item changed. Review the enchantment again.");
        var offer=offers(player).stream().filter(o->o.id.equals(id)).findFirst().orElseThrow(()->new IllegalArgumentException("This enchantment is incompatible."));
        var data=PrisonData.get(player.level());var p=data.profile(player);
        if(p.money<offer.price)throw new IllegalArgumentException("Requires $"+offer.price+".");
        var enchantment=player.registryAccess().getOrThrow(net.minecraft.resources.ResourceKey.create(Registries.ENCHANTMENT,Ids.of(id)));
        var original=player.getMainHandItem();var next=original.is(Items.BOOK)?original.transmuteCopy(Items.ENCHANTED_BOOK):original.copy();
        EnchantmentHelper.updateEnchantments(next,values->values.set(enchantment,offer.level));
        ItemStacks.save(next);p.money-=offer.price;player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,next);data.setDirty();
    }
    public static void logout(ServerPlayer player){QUOTES.remove(player.getUUID());}
}
