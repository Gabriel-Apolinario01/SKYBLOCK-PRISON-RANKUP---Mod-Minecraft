package br.com.prisonrankup.farm;

import br.com.prisonrankup.core.PlayerProfile;
import java.util.*;

/** Single source for seeds, produce, shop gates, manual sale and managed production. */
public final class CropEconomy {
    public record Crop(String id,String name,String product,String seed,long buy,long sell,int rank,int farmLevel,int seconds,int gross,int reserve,long moduleCost) {}
    // Keep the legacy order: it determines physical module positions in existing plots.
    public static final List<Crop> ALL=List.of(
        c("wheat","Wheat","wheat","wheat_seeds",4,4,0,1,60,24,0,100),
        c("carrot","Carrot","carrot","carrot",200,200,8,1,180,40,8,8000),
        c("potato","Potato","potato","potato",10,10,3,1,60,24,8,300),
        c("pumpkin","Pumpkin","pumpkin","pumpkin_seeds",800,800,10,1,180,16,0,32000),
        c("melon","Melon","melon_slice","melon_seeds",2000,2000,12,1,240,16,0,80000),
        c("sugar_cane","Sugar Cane","sugar_cane","sugar_cane",6000,6000,13,1,300,12,4,180000),
        c("trees","Trees","oak_log","oak_sapling",320,160,6,3,180,48,0,38000),
        c("animals","Livestock","leather","wheat",4,1000,7,4,240,32,0,260000),
        c("beetroot","Beetroot","beetroot","beetroot_seeds",40,40,5,1,90,24,0,2000),
        c("cocoa","Cocoa","cocoa_beans","cocoa_beans",24000,12000,8,4,360,10,4,400000),
        c("nether_wart","Nether Wart","nether_wart","nether_wart",100000,100000,15,1,420,12,8,1400000));
    public static List<Crop> catalog(){return ALL.stream().filter(c->Set.of("wheat","potato","beetroot","carrot","pumpkin","melon","sugar_cane","nether_wart").contains(c.id)).sorted(Comparator.comparingInt(Crop::rank)).toList();}
    private static Crop c(String id,String name,String product,String seed,long buy,long sell,int rank,int lv,int seconds,int gross,int reserve,long cost){return new Crop(id,name,"minecraft:"+product,"minecraft:"+seed,buy,sell,rank,lv,seconds,gross,reserve,cost);}
    public static Crop get(String id){return ALL.stream().filter(c->c.id.equals(id)).findFirst().orElseThrow(()->new IllegalArgumentException("Unknown crop."));}
    public static Crop product(String id){return ALL.stream().filter(c->c.product.equals(id)).findFirst().orElse(null);}
    public static Crop seed(String id){return ALL.stream().filter(c->c.seed.equals(id)&&!c.id.equals("animals")).findFirst().orElse(null);}
    public static int seedCount(String id){return Set.of("sugar_cane","cocoa").contains(id)?4:8;}
    public static int highestFarm(PlayerProfile p){return p.farmLevels.values().stream().mapToInt(Integer::intValue).max().orElse(1);}
    public static boolean unlocked(PlayerProfile p,String id){var c=get(id);return p.rank>=c.rank;}
    public static String requirement(String id){var c=get(id);return "Rank "+br.com.prisonrankup.core.Balance.rankName(c.rank);}
    public static long sale(String item){var c=product(item);return c==null?0:c.sell;}
    public static Crop plantingBlock(String block){String id=switch(block){case "minecraft:carrots"->"carrot";case "minecraft:potatoes"->"potato";case "minecraft:beetroots"->"beetroot";case "minecraft:pumpkin","minecraft:pumpkin_stem","minecraft:attached_pumpkin_stem"->"pumpkin";case "minecraft:melon","minecraft:melon_stem","minecraft:attached_melon_stem"->"melon";case "minecraft:oak_sapling"->"trees";case "minecraft:cocoa"->"cocoa";default->block.replace("minecraft:","");};return ALL.stream().filter(c->c.id.equals(id)).findFirst().orElse(null);}
    public static long netYield(PlayerProfile p,String id){var c=get(id);int lv=p.farmLevels.getOrDefault(id,1);
        long gross=br.com.prisonrankup.core.Balance.scaled(c.gross,100+10L*(lv-1),100);
        gross=br.com.prisonrankup.core.Balance.scaled(gross,100+br.com.prisonrankup.collection.CollectionRules.bonus(p,"farms"),100);
        return Math.max(0,gross-c.reserve);
    }
}
