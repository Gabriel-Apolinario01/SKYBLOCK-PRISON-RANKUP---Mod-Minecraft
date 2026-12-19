package br.com.prisonrankup.spawner;

import br.com.prisonrankup.core.*;
import java.util.*;

/** Stacked drop generators. No uncontrolled mob entities or offline catch-up. */
public final class SpawnerRules {
    public record Type(String id,String name,String drop,long price,int requiredBoss,int perMinute){}
    public static final List<Type> TYPES=List.of(new Type("goblin","Zombie","minecraft:rotten_flesh",3,0,4),new Type("bone","Skeleton","minecraft:bone",5,1,4),new Type("nether","Blaze","minecraft:blaze_rod",25,2,2),new Type("void","Enderman","minecraft:ender_pearl",40,3,2));
    public static Type type(String id){return TYPES.stream().filter(t->t.id.equals(id)).findFirst().orElseThrow(()->new IllegalArgumentException("Unknown spawner."));}
    public static int slots(PlayerProfile p){return Math.min(4,p.plotLevel);}
    public static long purchasePrice(String id){return switch(type(id).id()){case "goblin"->10000;case "bone"->100000;case "nether"->750000;default->5000000;};}
    public static int purchaseRank(String id){return switch(type(id).id()){case "goblin"->0;case "bone"->4;case "nether"->10;default->16;};}
    public static void buy(PlayerProfile p,String id) {
        long price=purchasePrice(id);int count=p.spawnerItems.getOrDefault(id,0);
        if(p.money<price||p.rank<purchaseRank(id)||count>=10000)throw new IllegalArgumentException("Requires Rank "+Balance.rankName(purchaseRank(id))+" and $"+price+". Inventory limit: 10,000 spawners.");
        p.money-=price;p.spawnerItems.put(id,count+1);
    }
    public static void stack(PlayerProfile p,String id) {
        type(id);int held=p.spawnerItems.getOrDefault(id,0),count=p.spawnerStacks.getOrDefault(id,0);
        if(held<1||count>=100||count==0&&p.spawnerStacks.size()>=slots(p))throw new IllegalArgumentException("Requires a spawner from a Boss. Maximum stack 100 and "+slots(p)+" types per Plot.");
        p.spawnerItems.put(id,held-1);p.spawnerStacks.put(id,count+1);p.spawnerLevels.putIfAbsent(id,1);
    }
    public static void upgrade(PlayerProfile p,String id) {
        type(id);int level=p.spawnerLevels.getOrDefault(id,0);long cost=1000L*level*level;
        if(level<1||level>=10||p.money<cost||p.bossEssence<level)throw new IllegalArgumentException("Requires $"+cost+" and "+level+" essence; maximum Lv10.");
        p.money-=cost;p.bossEssence-=level;p.spawnerLevels.put(id,level+1);
    }
    public static void remove(PlayerProfile p,String id) {
        int count=p.spawnerStacks.getOrDefault(id,0),held=p.spawnerItems.getOrDefault(id,0);
        if(count<1||held>Integer.MAX_VALUE-count)throw new IllegalArgumentException("Cannot remove this stack right now.");
        p.spawnerItems.put(id,held+count);p.spawnerStacks.remove(id);p.spawnerProgress.remove(id);
        // Level and pending drops remain owned; reinstalling cannot duplicate their value.
    }
    public static void tickSecond(PlayerProfile p) {
        for(var e:p.spawnerStacks.entrySet()) {
            int progress=p.spawnerProgress.getOrDefault(e.getKey(),0)+20;
            if(progress>=1200) {
                long amount=(long)type(e.getKey()).perMinute*e.getValue()*p.spawnerLevels.getOrDefault(e.getKey(),1);
                long total=Balance.add(p.spawnerStock.getOrDefault(e.getKey(),0L),amount,"Spawner stock");
                long lifetime=Balance.add(p.spawnerProduced,amount,"Spawner production");
                p.spawnerStock.put(e.getKey(),total);p.spawnerProduced=lifetime;progress=0;
            }
            p.spawnerProgress.put(e.getKey(),progress);
        }
    }
    public static long sell(PlayerProfile p) {
        long value=0;for(var e:p.spawnerStock.entrySet())value=Balance.add(value,Balance.multiply(e.getValue(),type(e.getKey()).price,"Spawner drops"),"Spawner sales");
        Economy.reward(p,value,0,0);p.spawnerStock.clear();return value;
    }
}
