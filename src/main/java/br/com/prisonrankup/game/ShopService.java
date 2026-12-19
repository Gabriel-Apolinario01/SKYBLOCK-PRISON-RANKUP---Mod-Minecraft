package br.com.prisonrankup.game;

import br.com.prisonrankup.boss.BossManager;
import br.com.prisonrankup.core.*;
import br.com.prisonrankup.data.PrisonData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.*;
import java.util.*;
import java.util.function.Supplier;

public final class ShopService {
    public record Offer(String id,String name,long price,int count,Supplier<Item> item) {}
    private static List<Offer> baseOffers() { var all=new ArrayList<Offer>(List.of(
        new Offer("iron_material","Iron Ingots ×8",160,8,()->Items.IRON_INGOT),
        new Offer("animals","Wheat Feed ×8",32,8,()->Items.WHEAT),
        new Offer("bricks","Stone Bricks ×64",100,64,()->Items.STONE_BRICKS),
        new Offer("wood","Oak Planks ×64",100,64,()->Items.OAK_PLANKS),
        new Offer("glass","Glass ×32",150,32,()->Items.GLASS),
        new Offer("lights","Lanterns ×8",100,8,()->Items.LANTERN),
        new Offer("dirt","Dirt ×64",50,64,()->Items.DIRT),
        new Offer("wheat_seed","Wheat Seeds ×16",50,16,()->Items.WHEAT_SEEDS),
        new Offer("carrot","Carrots ×16",100,16,()->Items.CARROT),
        new Offer("potato","Potatoes ×16",100,16,()->Items.POTATO),
        new Offer("hoe","Iron Hoe",100,1,()->Items.IRON_HOE),
        new Offer("water","Water Bucket",150,1,()->Items.WATER_BUCKET),
        new Offer("bread","Bread ×16",40,16,()->Items.BREAD),
        new Offer("steak","Steak ×16",120,16,()->Items.COOKED_BEEF),
        new Offer("stone","Stone ×64",100,64,()->Items.STONE),
        new Offer("beetroot","Beetroot Seeds ×16",80,16,()->Items.BEETROOT_SEEDS),
        new Offer("pumpkin","Pumpkin Seeds ×16",150,16,()->Items.PUMPKIN_SEEDS),
        new Offer("melon","Melon Seeds ×16",150,16,()->Items.MELON_SEEDS),
        new Offer("cane","Sugar Cane ×16",200,16,()->Items.SUGAR_CANE),
        new Offer("cocoa","Cocoa Beans ×16",250,16,()->Items.COCOA_BEANS),
        new Offer("wart","Nether Wart ×16",500,16,()->Items.NETHER_WART),
        new Offer("soul_sand","Soul Sand ×16",250,16,()->Items.SOUL_SAND),
        new Offer("jungle","Jungle Logs ×16",150,16,()->Items.JUNGLE_LOG),
        new Offer("armor","Iron Chestplate",1000,1,()->Items.IRON_CHESTPLATE)));
        for(var e:BLOCK_CATEGORIES.entrySet())for(String id:e.getValue().split(" "))all.add(new Offer("block_"+id,title(id)+" ×32",128,32,()->net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(br.com.prisonrankup.compat.Ids.of("minecraft",id))));
        for(String resource:ResourcePrices.ALL.keySet())all.add(new Offer("resource_"+resource.substring(10),title(resource.substring(10))+" ×16",16*ResourcePrices.ALL.get(resource),16,()->net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(br.com.prisonrankup.compat.Ids.of(resource))));
        all.add(new Offer("arrows","Arrows ×64",64,64,()->Items.ARROW));
        return all; }
    public static final Map<String,String> BLOCK_CATEGORIES=new LinkedHashMap<>();
    static {
        BLOCK_CATEGORIES.put("Stone","cobblestone mossy_cobblestone andesite polished_andesite diorite polished_diorite granite polished_granite deepslate cobbled_deepslate polished_deepslate deepslate_bricks deepslate_tiles cracked_stone_bricks mossy_stone_bricks chiseled_stone_bricks smooth_stone stone_brick_stairs stone_brick_slab stone_brick_wall cobblestone_stairs cobblestone_slab cobblestone_wall deepslate_brick_stairs deepslate_brick_slab deepslate_brick_wall sandstone smooth_sandstone chiseled_sandstone cut_sandstone red_sandstone bricks brick_stairs brick_slab mud_bricks tuff calcite blackstone polished_blackstone basalt smooth_basalt end_stone end_stone_bricks purpur_block");
        BLOCK_CATEGORIES.put("Wood","oak_log spruce_log birch_log dark_oak_log acacia_log cherry_log mangrove_log stripped_oak_log stripped_spruce_log stripped_dark_oak_log spruce_planks birch_planks dark_oak_planks cherry_planks oak_stairs spruce_stairs dark_oak_stairs oak_slab spruce_slab dark_oak_slab oak_fence spruce_fence dark_oak_fence oak_trapdoor spruce_trapdoor dark_oak_trapdoor ladder scaffolding");
        BLOCK_CATEGORIES.put("Decoration","white_wool purple_wool cyan_wool green_wool white_concrete gray_concrete purple_concrete cyan_concrete terracotta white_terracotta purple_terracotta cyan_terracotta glass_pane tinted_glass white_stained_glass purple_stained_glass iron_bars chain flower_pot bookshelf chiseled_bookshelf moss_block moss_carpet stone_button polished_blackstone_button iron_block gold_block coal_block");
        BLOCK_CATEGORIES.put("Storage","chest barrel ender_chest trapped_chest");
        BLOCK_CATEGORIES.put("Lighting","torch soul_torch soul_lantern glowstone sea_lantern shroomlight redstone_lamp candle");
        BLOCK_CATEGORIES.put("Farming Supplies","sand gravel coarse_dirt rooted_dirt clay mud");
        BLOCK_CATEGORIES.put("Utility","crafting_table furnace blast_furnace smoker anvil stonecutter loom cartography_table grindstone smithing_table composter bucket cauldron");
    }
    public static String title(String id){return java.util.Arrays.stream(id.split("_")).map(w->Character.toUpperCase(w.charAt(0))+w.substring(1)).collect(java.util.stream.Collectors.joining(" "));}
    public static boolean farmerOffer(Offer o){return crop(o.id())!=null;}
    public static String category(Offer o){
        if(o.id().startsWith("resource_"))return "Ores and Resources";
        if(o.id().equals("arrows"))return "Combat";
        if(o.id().startsWith("block_")){String item=o.id().substring(6);return BLOCK_CATEGORIES.entrySet().stream().filter(e->java.util.List.of(e.getValue().split(" ")).contains(item)).map(Map.Entry::getKey).findFirst().orElse("Utility");}
        return switch(o.id()){case "bricks","stone"->"Stone";case "wood","jungle"->"Wood";case "glass"->"Decoration";case "lights"->"Lighting";case "bread","steak"->"Food";case "dirt","hoe","water","soul_sand"->"Farming Supplies";default->"Utility";};
    }
    public static List<Offer> shopOffers(String category){return offers().stream().filter(o->!farmerOffer(o)&&category(o).equals(category)).toList();}
    public static br.com.prisonrankup.farm.CropEconomy.Crop crop(String offer){String id=switch(offer){case "wheat_seed"->"wheat";case "cane"->"sugar_cane";case "wart"->"nether_wart";default->offer;};return br.com.prisonrankup.farm.CropEconomy.ALL.stream().filter(c->c.id().equals(id)).findFirst().orElse(null);}
    public static List<Offer> offers(){return baseOffers().stream().map(o->{
        String item=net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(o.item().get()).toString();
        Long resource=ResourcePrices.ALL.get(item);var crop=crop(o.id());
        long price=resource!=null?resource*o.count():crop!=null?crop.buy()*o.count():Math.max(o.price(),InventorySales.PRICES.getOrDefault(item,0L)*o.count());
        return new Offer(o.id(),o.name(),price,o.count(),o.item());
    }).toList();}
    public static boolean allowed(PlayerProfile p,String id){var c=crop(id);if(c!=null)return br.com.prisonrankup.farm.CropEconomy.unlocked(p,c.id());int rank=switch(id){case "soul_sand"->10;case "goblin_ticket","goblin_slayer"->2;case "iron_material"->1;default->0;};return p.rank>=rank;}
    public static String details(Offer o){var c=crop(o.id());return "Buy "+o.count()+(o.count()==1?" item":" items")+" • Total $"+o.price()+(c==null?"":" • Harvest sells for $"+c.sell()+" each • "+br.com.prisonrankup.farm.CropEconomy.requirement(c.id()));}
    public static void buy(ServerPlayer player,String id) {
        Offer offer=offers().stream().filter(o->o.id.equals(id)).findFirst().orElseThrow(()->new IllegalArgumentException("Unknown offer."));
        GameActions.requireService(player,farmerOffer(offer)?"farms":"shop");
        PlayerProfile p=PrisonData.get(player.level()).profile(player);
        if(!allowed(p,id))throw new IllegalArgumentException(crop(id)!=null?br.com.prisonrankup.farm.CropEconomy.requirement(crop(id).id()):"This supply requires a higher Rank.");
        if(p.money<offer.price) throw new IllegalArgumentException("Not enough Money. Price: $ "+offer.price);
        String itemId=net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(offer.item.get()).toString();
        int pending=p.pendingItems.getOrDefault(itemId,0);
        if(pending>Integer.MAX_VALUE-offer.count) throw new IllegalArgumentException("Pending delivery limit reached.");
        p.money-=offer.price; p.pendingItems.put(itemId,pending+offer.count);
        deliver(player);
        GameActions.tell(player,"Purchase complete. Items without inventory space are safely queued.");
    }
    public static void deliver(ServerPlayer player) {
        if(!player.isAlive()||player.isRemoved())return;
        var data=PrisonData.get(player.level()); PlayerProfile p=data.profile(player);
        if(br.com.prisonrankup.spawner.SpawnerStorage.migrate(p))data.setDirty();
        Iterator<Map.Entry<String,Integer>> entries=p.pendingItems.entrySet().iterator();
        int budget=8;
        while(entries.hasNext()&&budget-->0) {
            var entry=entries.next();
            Item item=net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(br.com.prisonrankup.compat.Ids.of(entry.getKey()));
            if(item==null||item==Items.AIR) continue;
            ItemStack stack=new ItemStack(item,Math.min(item.getDefaultInstance().getMaxStackSize(),entry.getValue()));
            int before=stack.getCount(); player.getInventory().add(stack); int delivered=before-stack.getCount();
            if(delivered==0) continue;
            int remaining=entry.getValue()-delivered;
            if(remaining==0)entries.remove();else entry.setValue(remaining);
            data.setDirty();
        }
    }
}
