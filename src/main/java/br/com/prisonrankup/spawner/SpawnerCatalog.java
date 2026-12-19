package br.com.prisonrankup.spawner;

import java.util.*;
import br.com.prisonrankup.core.*;

public final class SpawnerCatalog {
    public static final int MAX_STACK=9999,MAX_PLACED=128;
    public static final long MAX_STOCK=2_000_000;
    public record Type(String id,String name,String drop,long dropPrice,long cost,int rank,long autoSellCost,int index){
        public String mob(){return "minecraft:"+id;}
        public String icon(){return "spawner:"+id;}
        /** Passive income: default single-unit payback ranges from 2 to 6.75 hours. */
        public long milliRate(){return Math.max(1,cost*1000/(dropPrice*Balance.spawnerPaybackSeconds(index)));}
    }
    public static final List<Type> ALL;
    static{
        String[] mobs={"cow","pig","chicken","sheep","rabbit","zombie","skeleton","spider","creeper","slime","husk","stray","drowned","magma_cube","witch","blaze","enderman","piglin","iron_golem","wither_skeleton"};
        String[] drops={"beef","porkchop","feather","white_wool","rabbit","rotten_flesh","bone","string","gunpowder","slime_ball","sand","arrow","copper_ingot","magma_cream","glowstone_dust","blaze_rod","ender_pearl","gold_nugget","iron_ingot","coal"};
        long[] prices={8,10,4,12,18,3,5,4,6,20,30,1,1000,35,45,25,40,30,180,33};
        long[] costs={10000,25000,60000,125000,250000,500000,1000000,2000000,4000000,7000000,12000000,18000000,25000000,35000000,50000000,70000000,100000000,140000000,200000000,280000000};
        int[] ranks={0,1,2,3,4,5,6,7,8,9,10,11,12,13,14,15,16,16,17,17};
        var all=new ArrayList<Type>();for(int i=0;i<mobs.length;i++){
            String name=Arrays.stream(mobs[i].split("_")).map(w->Character.toUpperCase(w.charAt(0))+w.substring(1)).collect(java.util.stream.Collectors.joining(" "));
            all.add(new Type(mobs[i],name,"minecraft:"+drops[i],prices[i],costs[i],ranks[i],i==0?200000:i==1?800000:i==2?2000000:costs[i]*(50L+i*3),i));
        }ALL=List.copyOf(all);
    }
    public static String migrate(String id){return switch(id){case "goblin"->"zombie";case "bone"->"skeleton";case "nether"->"blaze";case "void"->"enderman";default->id;};}
    public static Type get(String id){String key=migrate(id);return ALL.stream().filter(t->t.id.equals(key)).findFirst().orElseThrow(()->new IllegalArgumentException("Unknown spawner type."));}
    public static long rate(Type type,int count){if(count<1||count>MAX_STACK)throw new IllegalArgumentException("Spawner stack must contain 1–9,999 units.");return pooledRate(type,count);}
    private static long pooledRate(Type type,long count){return Math.max(1,(long)(type.milliRate()*Math.pow(count,Balance.spawnerStackExponent())));}
    /** One diminishing-return pool per owner and mob; splitting blocks cannot multiply income. */
    public static long effectiveRate(PlayerProfile p,Placed s){
        if(!s.enabled)return 0;
        long total=0;boolean registered=false;
        for(var other:p.placedSpawners.values())if(other.enabled&&other.type.equals(s.type)){total+=other.count;if(other==s)registered=true;}
        if(!registered)total+=s.count;
        return pooledRate(get(s.type),total)*s.count/total;
    }
    public static final class Bundle {
        public String type;public int count;
        public Bundle(String type,int count){this.type=get(type).id;this.count=count;validate();}
        public void validate(){get(type);if(count<1||count>MAX_STACK)throw new IllegalArgumentException("Invalid spawner bundle.");}
    }
    public static final class Placed {
        public String type;public int count;public long pos,stock,remainder;public boolean enabled=true,autoSell;
        public Placed(String type,int count,long pos){this.type=get(type).id;this.count=count;this.pos=pos;validate();}
        public void validate(){get(type);if(count<1||count>MAX_STACK||stock<0||stock>MAX_STOCK||remainder<0||remainder>=1000)throw new IllegalArgumentException("Invalid placed spawner.");}
    }
    /** Called once per server second while the owner is online, even outside the Plot. */
    public static long produce(PlayerProfile p,Placed s){
        s.validate();if(!s.enabled)return 0;
        long progress=s.remainder+effectiveRate(p,s),amount=Math.min(MAX_STOCK-s.stock,progress/1000);
        if(amount<=0){if(s.stock<MAX_STOCK)s.remainder=progress%1000;return 0;}
        long lifetime=Balance.add(p.spawnerProduced,amount,"Spawner production");
        s.stock+=amount;s.remainder=progress%1000;p.spawnerProduced=lifetime;return amount;
    }
}
