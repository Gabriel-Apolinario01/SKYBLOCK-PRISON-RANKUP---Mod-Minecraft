package br.com.prisonrankup.farm;

import br.com.prisonrankup.core.*;

public final class CropUpgrades {
    public static int level(PlayerProfile p,String id){CropEconomy.get(id);return p.cropGrowthLevels.getOrDefault(id,1);}
    public static int speed(PlayerProfile p,String id){return 100+7*(level(p,id)-1);}
    public static long cost(PlayerProfile p,String id){long level=level(p,id);return 100L*(CropEconomy.get(id).rank()+1)*level*level;}
    public static void upgrade(PlayerProfile p,String id){
        if(CropEconomy.catalog().stream().noneMatch(c->c.id().equals(id)))throw new IllegalArgumentException("This crop is not sold by the Farmer.");
        if(!CropEconomy.unlocked(p,id))throw new IllegalArgumentException(CropEconomy.requirement(id));
        int level=level(p,id);if(level>=50)throw new IllegalArgumentException("Maximum Growth Level reached.");
        long cost=cost(p,id);if(p.money<cost)throw new IllegalArgumentException("Growth upgrade costs $"+cost+". Missing $"+(cost-p.money)+".");
        p.money-=cost;p.cropGrowthLevels.put(id,level+1);
    }
}
