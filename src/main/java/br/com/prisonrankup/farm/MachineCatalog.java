package br.com.prisonrankup.farm;
import br.com.prisonrankup.core.*;
import java.util.*;

public final class MachineCatalog {
    public record Machine(String id,String name,String function,int rank,int farmLevel,int manualHarvests,long cost,int iron,int essence) {}
    public static final List<Machine> ALL=List.of(
        new Machine("collector","Collector","Moves products into the farm's own storage",1,2,3,5000,4,0),
        new Machine("auto_farmer","Planter","Replants from the seed reserve",1,2,5,5000,6,0),
        new Machine("auto_harvester","Harvester","Harvests mature crops and reserves seeds for replanting",2,3,8,5000,8,0),
        new Machine("sell_chest","Auto-Sell Chest","Sells surplus while protecting the planting reserve",2,3,12,5000,10,0));
    public static Machine get(String id){return ALL.stream().filter(m->m.id.equals(id)).findFirst().orElseThrow(()->new IllegalArgumentException("Unknown machine."));}
    public static long cost(PlayerProfile p,String id){int n=p.machineLevels.getOrDefault(id,0)+1;return get(id).cost*n*n;}
    public static String requirements(String id){var m=get(id);return "Rank "+Balance.rankName(m.rank)+" • farm Lv"+m.farmLevel+" • "+m.manualHarvests+" manual harvests • iron "+m.iron+(m.essence>0?" • essence "+m.essence:"");}
    public static boolean progression(PlayerProfile p,String id){var m=get(id);return p.plotLevel>=2&&p.rank>=m.rank&&CropEconomy.highestFarm(p)>=m.farmLevel&&p.manualFarmHarvests>=m.manualHarvests;}
}
