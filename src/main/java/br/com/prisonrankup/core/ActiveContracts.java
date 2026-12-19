package br.com.prisonrankup.core;

import br.com.prisonrankup.boss.BossCatalog;
import br.com.prisonrankup.farm.CropEconomy;
import java.util.*;

/** Optional repeatable jobs. Only new, matching gameplay events advance an accepted receipt. */
public final class ActiveContracts {
    public static final List<String> KINDS=List.of("mining","harvest","boss");
    public static final class Job {
        public String receipt=UUID.randomUUID().toString(),kind,target;
        public String keyType="basic";
        public int goal,progress,rank,gems,keys;
        public long money,tokens;
        public void validate(){if(keyType==null)keyType="basic";if(!Set.of("basic","epic","legendary").contains(keyType))throw new IllegalArgumentException("Invalid contract key.");UUID.fromString(receipt);if(!KINDS.contains(kind)||target==null||goal<1||goal>5000||progress<0||progress>goal||gems<0||gems>100||keys<0||keys>1)throw new IllegalArgumentException("Invalid active contract.");Balance.requireRank(rank);Balance.requireAmount(money,"Contract money");Balance.requireAmount(tokens,"Contract tokens");}
    }
    private ActiveContracts() {}
    public static String name(String kind){return switch(kind){case "mining"->"Mining Contract";case "harvest"->"Harvest Contract";case "boss"->"Boss Hunt";default->throw new IllegalArgumentException("Unknown contract.");};}
    public static Job offer(PlayerProfile p,String kind){
        name(kind);var job=new Job();job.kind=kind;job.rank=p.rank;
        int completed=p.contractsCompleted.getOrDefault(kind,0);
        switch(kind){
            case "mining" -> {job.target=Balance.rankName(p.rank);job.goal=250+50*p.rank;job.money=Balance.multiply(Balance.mineValue(p.rank),job.goal,"Mining contract")/2;job.tokens=100+50L*p.rank;}
            case "harvest" -> {
                // Age-based plants cannot be bought as mature blocks and immediately placed/broken.
                var crops=CropEconomy.catalog().stream().filter(c->c.rank()<=p.rank&&Set.of("wheat","potato","beetroot","carrot","nether_wart").contains(c.id())).toList();
                var crop=crops.get(crops.size()-1-completed%Math.min(2,crops.size()));job.target=crop.id();job.rank=crop.rank();job.goal=32+4*job.rank;
                job.money=Balance.multiply(job.goal,Math.max(crop.sell()*2,Balance.mineValue(job.rank)),"Harvest contract");job.tokens=150+65L*job.rank;
            }
            case "boss" -> {
                var bosses=BossCatalog.ALL.stream().filter(b->b.rank()<=p.rank&&b.prestige()<=p.prestige).toList();
                if(bosses.isEmpty())throw new IllegalArgumentException("Boss Hunts require Rank C.");
                var boss=bosses.get(bosses.size()-1-completed%Math.min(2,bosses.size()));job.target=boss.id();job.rank=boss.rank();job.goal=1;
                job.money=Balance.add(boss.money()*3,Balance.mineValue(job.rank)*50,"Boss contract");job.tokens=500+100L*job.rank;
            }
        }
        job.gems=1+job.rank/6;job.keys=completed%3==2?1:0;
        if((completed+1)%10==0){job.keyType="legendary";job.keys=1;}else if((completed+1)%5==0){job.keyType="epic";job.keys=1;}job.validate();return job;
    }
    public static String objective(Job job){return switch(job.kind){case "mining"->"Mine "+job.goal+" natural blocks in Mine "+job.target;case "harvest"->"Harvest "+job.goal+" mature "+CropEconomy.get(job.target).name()+" plants";case "boss"->"Defeat "+BossCatalog.get(job.target).name();default->throw new IllegalArgumentException("Unknown contract.");};}
    public static String reward(Job job){return "$"+job.money+" • "+job.tokens+" Tokens • "+job.gems+" Gems"+(job.keys>0?" • 1 "+br.com.prisonrankup.collection.DeepCrates.name(job.keyType)+" Key":"");}
    public static void accept(PlayerProfile p,String kind){
        if(p.activeContracts.containsKey(kind))throw new IllegalArgumentException("Finish or abandon your existing contract first.");
        if(p.contractsCompleted.getOrDefault(kind,0)>=1000000)throw new IllegalArgumentException("Contract completion limit reached.");
        p.activeContracts.put(kind,offer(p,kind));
    }
    public static void record(PlayerProfile p,String kind,String target){var job=p.activeContracts.get(kind);if(job!=null&&job.target.equals(target)&&job.progress<job.goal)job.progress++;}
    public static void abandon(PlayerProfile p,String receipt){var job=find(p,receipt);p.activeContracts.remove(job.kind);}
    private static Job find(PlayerProfile p,String receipt){return p.activeContracts.values().stream().filter(j->j.receipt.equals(receipt)).findFirst().orElseThrow(()->new IllegalArgumentException("This contract is no longer active."));}
    public static void claim(PlayerProfile p,String receipt){
        var job=find(p,receipt);if(job.progress<job.goal)throw new IllegalArgumentException("Complete the contract objective first.");
        int previousKeys=p.keys.getOrDefault(job.keyType,0);if(previousKeys>1000000-job.keys)throw new IllegalArgumentException("Open some reward Keys first.");int keys=previousKeys+job.keys;
        int completed=p.contractsCompleted.getOrDefault(job.kind,0);if(completed>=1000000)throw new IllegalArgumentException("Contract completion limit reached.");
        Economy.reward(p,job.money,job.tokens,job.gems);p.keys.put(job.keyType,keys);p.contractsCompleted.put(job.kind,completed+1);p.activeContracts.remove(job.kind);
    }
    public static void validate(PlayerProfile p){
        if(p.activeContracts==null||p.contractsCompleted==null||p.activeContracts.size()>3||p.contractsCompleted.size()>3)throw new IllegalArgumentException("Invalid contract registry.");
        p.activeContracts.forEach((kind,job)->{if(job==null||!kind.equals(job.kind))throw new IllegalArgumentException("Invalid contract kind.");job.validate();});
        p.contractsCompleted.forEach((kind,count)->{name(kind);if(count==null||count<0||count>1000000)throw new IllegalArgumentException("Invalid contract completions.");});
    }
}
