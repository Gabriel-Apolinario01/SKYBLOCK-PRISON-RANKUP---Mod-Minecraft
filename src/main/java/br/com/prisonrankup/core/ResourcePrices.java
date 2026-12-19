package br.com.prisonrankup.core;

import java.util.*;

/** Base resource prices shared by natural mines, the Shop and inventory sale. */
public final class ResourcePrices {
    public static final String[] MINE_ICONS={"oak_log","stone","coal_block","iron_ore","gold_ore","redstone_ore","lapis_ore","diamond_ore","emerald_ore","obsidian","amethyst_block","copper_block","prismarine","packed_ice","smooth_sandstone","nether_quartz_ore","ancient_debris","crimson_nylium"};
    public static final Map<String,Long> ALL;
    static {
        var p=new LinkedHashMap<String,Long>();
        String[] palettes={"oak_log spruce_log birch_log","stone andesite cobblestone","deepslate coal_ore coal_block","stone iron_ore iron_block","terracotta gold_ore gold_block","deepslate redstone_ore redstone_block","calcite lapis_ore lapis_block","tuff diamond_ore diamond_block","mossy_cobblestone emerald_ore emerald_block","obsidian crying_obsidian amethyst_block","calcite amethyst_block lapis_block","copper_block exposed_copper raw_copper_block","prismarine dark_prismarine sea_lantern","packed_ice blue_ice quartz_block","smooth_sandstone cut_red_sandstone gold_block","netherrack nether_gold_ore nether_quartz_ore","basalt polished_basalt ancient_debris","crimson_nylium nether_wart_block red_nether_bricks"};
        long[][] prices={{20,20,20},{60,80,60},{100,120,300},{60,180,1620},{180,270,2430},{100,540,4860},{500,900,8100},{1200,1800,16200},{2000,2700,24300},{3500,4000,20000},{500,20000,8100},{9000,9000,9000},{11000,13500,18000},{4000,36000,20000},{17000,22000,2430},{20000,23000,28000},{26000,26000,50000},{32000,42000,50000}};
        for(int rank=0;rank<palettes.length;rank++){int i=0;for(String id:palettes[rank].split(" "))p.put("minecraft:"+id,prices[rank][i++]);}
        family(p,"coal",33);family(p,"iron",180);family(p,"gold",270);family(p,"redstone",540);family(p,"lapis",900);family(p,"diamond",1800);family(p,"emerald",2700);family(p,"copper",1000);
        // Coal blocks keep the requested round price; raw mine blocks retain their own value.
        p.put("minecraft:coal_block",300L);p.put("minecraft:coal_ore",120L);p.put("minecraft:deepslate_coal_ore",120L);
        p.put("minecraft:cobbled_deepslate",100L);p.put("minecraft:quartz",5000L);
        p.put("minecraft:netherite_scrap",50000L);p.put("minecraft:netherite_ingot",201080L);p.put("minecraft:netherite_block",1809720L);
        ALL=Collections.unmodifiableMap(p);
    }
    private static void family(Map<String,Long> p,String material,long unit){
        boolean metal=Set.of("iron","gold","copper").contains(material);
        String item=material.equals("lapis")?"lapis_lazuli":material+(metal?"_ingot":"");

        p.put("minecraft:"+item,unit);p.put("minecraft:"+material+"_ore",unit);p.put("minecraft:deepslate_"+material+"_ore",unit);p.put("minecraft:"+material+"_block",9*unit);
        if(metal){p.put("minecraft:raw_"+material,unit);p.put("minecraft:raw_"+material+"_block",9*unit);}
        if(material.equals("iron")||material.equals("gold"))p.put("minecraft:"+material+"_nugget",unit/9);
        if(material.equals("copper"))p.put("minecraft:exposed_copper",9*unit);
    }
    public static long value(String item,long fallback){return ALL.getOrDefault(item,fallback);}
}
