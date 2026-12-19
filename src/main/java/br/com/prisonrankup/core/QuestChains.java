package br.com.prisonrankup.core;

import java.util.*;

/** Each receipt identifies one immutable stage; claiming reveals the following objective. */
public final class QuestChains {
    public record Stage(String id,String chain,String title,long target,long money,long tokens,int gems,int keys) {}
    public static final List<Stage> ALL;
    public static final List<String> CHAINS=List.of("rank","mining","money","harvest","boss","crates","pickaxe","hoe","rebirth","prestige");
    static {
        var all=new ArrayList<Stage>();
        for(int i=1;i<18;i++)all.add(new Stage("chain_rank_"+i,"rank","Reach Rank "+Balance.rankName(i),i,500L*i,100L*i,i%3==0?2:0,i%3==0?1:0));
        add(all,"mining","Mine blocks",new long[]{500,1500,5000,15000,50000,150000,500000,1500000});
        add(all,"money","Earn money (lifetime)",new long[]{10000,50000,250000,1000000,5000000,25000000,100000000,500000000,2000000000L});
        add(all,"harvest","Harvest mature farm products",new long[]{100,500,1500,5000,15000,50000,150000,500000});
        add(all,"boss","Defeat Bosses",new long[]{1,5,10,25,50,100,250,500});
        add(all,"crates","Open crates",new long[]{5,15,50,150,500,1500});
        add(all,"pickaxe","Reach Pickaxe Level",new long[]{10,20,30,50,75,100});
        add(all,"hoe","Reach Hoe Level",new long[]{10,20,30,50,75,100});
        add(all,"rebirth","Complete Rebirths",new long[]{1,2,3,5,10,25,50,100});
        add(all,"prestige","Complete rank Prestiges",new long[]{1,2,3,5,10,25,50,100});
        ALL=List.copyOf(all);
    }
    private static void add(List<Stage> all,String chain,String title,long[] targets){
        for(int i=0;i<targets.length;i++)all.add(new Stage("chain_"+chain+"_"+i,chain,title+" • "+targets[i],targets[i],250L*(i+1)*(i+1),100L*(i+1)*(i+1),(i+1)/3,(i+1)%3==0?1:0));
    }
    public static Stage next(PlayerProfile p,String chain){return ALL.stream().filter(q->q.chain.equals(chain)&&!p.claimedQuests.contains(q.id)).findFirst().orElse(null);}
    public static void rememberLevels(PlayerProfile p){
        p.highestPickaxeLevel=Math.max(p.highestPickaxeLevel,Balance.pickaxeLevel(p));
        p.highestHoeLevel=Math.max(p.highestHoeLevel,br.com.prisonrankup.equipment.EquipmentExperience.hoeLevel(p.hoeXp));
    }
    public static long progress(PlayerProfile p,String chain){
        rememberLevels(p);
        return switch(chain){case "rank"->Math.max(p.rank,p.highestRank);case "mining"->p.blocksMined;case "money"->p.totalMoneyEarned;case "harvest"->p.farmHarvested;case "boss"->p.bossKills;case "crates"->p.cratesOpened;case "pickaxe"->p.highestPickaxeLevel;case "hoe"->p.highestHoeLevel;case "rebirth"->p.rebirths;case "prestige"->p.prestige;default->throw new IllegalArgumentException("Unknown quest chain.");};
    }
    public static String reward(Stage q){return "$"+q.money+" • "+q.tokens+" Tokens • "+q.gems+" Gems"+(q.keys>0?" • "+q.keys+" Basic Key":"");}
    public static boolean claim(PlayerProfile p,String id){
        var q=ALL.stream().filter(s->s.id.equals(id)).findFirst().orElseThrow(()->new IllegalArgumentException("Unknown quest stage."));
        if(!q.equals(next(p,q.chain))||progress(p,q.chain)<q.target)return false;
        int keys=Math.addExact(p.keys.getOrDefault("basic",0),q.keys);
        if(keys>1000000)throw new IllegalArgumentException("Open some Keys before claiming this reward.");
        Economy.reward(p,q.money,q.tokens,q.gems);p.keys.put("basic",keys);p.claimedQuests.add(q.id);return true;
    }
}
