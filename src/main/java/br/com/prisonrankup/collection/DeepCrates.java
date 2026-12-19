package br.com.prisonrankup.collection;

import br.com.prisonrankup.core.*;
import java.util.*;

/** Four different reward pools. One weighted entry is resolved before any animation begins. */
public final class DeepCrates {
    public static final List<String> IDS=List.of("common","epic","legendary","boss");
    public record Reward(String label,String kind,String value,long amount,int weight) {}
    public static final class Config {
        public int revision=2;
        public Map<String,List<Reward>> tables=new LinkedHashMap<>();
        public Config(){
            tables.put("common",List.of(
                r("$500","money","",500,400),r("80 Tokens","tokens","",80,300),r("60 Pickaxe XP","xp","",60,150),
                r("16 Iron Ingots","item","minecraft:iron_ingot",16,100),r("Apprentice Owl","pet","xp:0",1,30),
                r("100 Tokens","tokens","",100,19),r("Spring Trail","cosmetic","trail_spring",1,1)));
            tables.put("epic",List.of(
                r("$8,000","money","",8000,260),r("1,200 Tokens","tokens","",1200,260),r("12 Gems","gems","",12,200),
                r("5 Evolution Essence","essence","",5,150),r("Grove Wisp • Rare","pet","grove_wisp:1",1,80),
                r("Bone Spawner","spawner","bone",1,49),r("Starlight Equipment Sparkle","cosmetic","skin_starlight",1,1)));
            tables.put("legendary",List.of(
                r("$80,000","money","",80000,250),r("8,000 Tokens","tokens","",8000,240),r("60 Gems","gems","",60,200),
                r("35 Evolution Essence","essence","",35,160),r("Astral Drake • Epic","pet","astral_drake:2",1,100),
                r("Nether Spawner","spawner","nether",1,49),r("Royal Aura","cosmetic","aura_royal",1,1)));
            tables.put("boss",List.of(
                r("2,000 Tokens","tokens","",2000,440),r("8 Sword Evolution Essence","essence","",8,250),
                r("Zombie Spawner","spawner","goblin",1,180),r("Battle Raven • Rare","pet","battle_raven:1",1,80),
                r("25 Gems","gems","",25,49),r("Void Finisher","cosmetic","kill_void",1,1)));
        }
        public void validate(){
            if(tables==null||!tables.keySet().equals(new LinkedHashSet<>(IDS)))throw new IllegalArgumentException("Sky Prison requires four crate tables.");
            for(var table:tables.values()){
                if(table==null||table.isEmpty()||table.size()>64)throw new IllegalArgumentException("Invalid crate table size.");
                int total=0;for(var r:table){if(r==null||r.label==null||r.amount<1||r.weight<1||r.weight>100000||!Set.of("money","tokens","gems","xp","essence","pet","spawner","item","ticket","cosmetic").contains(r.kind))throw new IllegalArgumentException("Invalid crate reward.");Balance.requireAmount(r.amount,"Reward amount");total=Math.addExact(total,r.weight);}
            }
        }
    }
    /** Upgrade the exact old default only; custom reward tables remain under the owner's control. */
    public static boolean migrate(Config c,int revision){
        if(revision>=2)return false;
        var boss=new ArrayList<>(c.tables.get("boss"));
        for(int i=0;i<boss.size();i++){var old=boss.get(i);if(old.equals(r("Boss Ticket","ticket","",1,440)))boss.set(i,r("2,000 Tokens","tokens","",2000,440));}
        c.tables.put("boss",List.copyOf(boss));c.revision=2;return true;
    }
    public static Reward resolve(PlayerProfile p,String id,Reward reward){
        String crate=canonical(id);long value=reward.amount;String label=reward.label;
        if(reward.kind.equals("money")){long blocks=switch(crate){case "common"->25;case "epic"->150;case "legendary"->600;default->250;};value=Math.max(value,Balance.multiply(Balance.mineValue(p.highestRank),blocks,"Crate reward"));label="$"+value;}
        if(reward.kind.equals("tokens")){value=Balance.multiply(value,1+p.highestRank,"Crate Tokens");label=value+" Tokens";}
        if(reward.kind.equals("xp")){value=Balance.multiply(value,1+p.highestRank/3,"Crate XP");label=value+" Pickaxe XP";}
        if(crate.equals("boss")&&reward.kind.equals("pet")&&reward.value.equals("battle_raven:1")){
            var available=PetCatalog.ALL.stream().filter(k->k.rank()<=Math.max(3,p.highestRank)).toList();
            var chosen=available.stream().filter(k->p.pets.stream().noneMatch(pet->pet.kind.equals(k.id())&&pet.rarity>=1)).findFirst().orElse(available.get((int)(p.cratesOpened%available.size())));
            return r(chosen.name()+" • Rare","pet",chosen.id()+":1",1,reward.weight);
        }
        return r(label,reward.kind,reward.value,value,reward.weight);
    }
    public static long keyPrice(PlayerProfile p,String requested){
        String id=canonical(requested);if(id.equals("boss"))throw new IllegalArgumentException("Earn Boss Keys by defeating bosses.");
        long blocks=id.equals("common")?50:id.equals("epic")?600:2400;
        return Balance.earningsValue(p,Math.max(CollectionRules.price(id),Balance.multiply(Balance.mineValue(p.highestRank),blocks,"Key price")));
    }
    public static List<String> odds(PlayerProfile p,String id){var table=rewards(id);int total=table.stream().mapToInt(Reward::weight).sum();return table.stream().map(r->resolve(p,id,r).label+" • "+String.format(Locale.US,"%.2f%%",r.weight*100D/total)).toList();}
    private static Reward r(String l,String k,String v,long n,int w){return new Reward(l,k,v,n,w);}
    private static Config config=new Config();
    public static void install(Config c){c.validate();config=c;}
    public static String canonical(String id){return switch(id){case "basic","common"->"common";case "rare","epic"->"epic";case "mythic","prestige","legendary"->"legendary";case "boss"->"boss";default->throw new IllegalArgumentException("Unknown crate.");};}
    public static String name(String id){return switch(canonical(id)){case "common"->"Basic";case "epic"->"Epic";case "legendary"->"Legendary";default->"Boss";};}
    public static String icon(String id){return "prisonrankup:"+canonical(id)+"_crate_icon";}
    public static List<Reward> rewards(String id){return config.tables.get(canonical(id));}
    public static List<String> odds(String id){var entries=rewards(id);int total=entries.stream().mapToInt(Reward::weight).sum();return entries.stream().map(r->r.label+" • "+String.format(Locale.US,"%.2f%%",r.weight*100D/total)).toList();}
    public static Reward roll(String id,Random random){var table=rewards(id);int n=random.nextInt(table.stream().mapToInt(Reward::weight).sum());for(var r:table){n-=r.weight;if(n<0)return r;}throw new AssertionError();}
    /** Applied to a detached profile first; every overflow or invalid reward leaves the real key untouched. */
    public static void apply(PlayerProfile p,String id,Reward r){
        r=resolve(p,id,r);String description=r.label;
        switch(r.kind){
            case "money"->{long before=p.money;Economy.earnedReward(p,r.amount,0,0);description="$"+(p.money-before);}
            case "tokens"->{long before=p.tokens;Economy.earnedReward(p,0,r.amount,0);description=(p.tokens-before)+" Tokens";}
            case "gems"->Economy.earnedReward(p,0,0,r.amount);
            case "xp"->p.pickaxeXp=Balance.add(p.pickaxeXp,r.amount,"Pickaxe XP");
            case "essence"->p.bossEssence=Balance.add(p.bossEssence,r.amount,"Evolution essence");
            case "item"->{int n=Math.toIntExact(r.amount);p.pendingItems.put(r.value,Math.addExact(p.pendingItems.getOrDefault(r.value,0),n));}
            case "spawner"->{br.com.prisonrankup.spawner.SpawnerRules.type(r.value);p.spawnerItems.put(r.value,Math.addExact(p.spawnerItems.getOrDefault(r.value,0),Math.toIntExact(r.amount)));}
            case "pet"->{String[] v=r.value.split(":");description=PetCare.award(p,v[0],Integer.parseInt(v[1]));}
            case "ticket"->{var available=br.com.prisonrankup.boss.BossCatalog.ALL.stream().filter(b->br.com.prisonrankup.boss.BossCatalog.unlocked(p,b)).toList();var b=available.isEmpty()?br.com.prisonrankup.boss.BossCatalog.get("goblin"):available.get(available.size()-1);String item=br.com.prisonrankup.boss.BossCatalog.ticketId(b);p.pendingItems.put(item,Math.addExact(p.pendingItems.getOrDefault(item,0),Math.toIntExact(r.amount)));}
            case "cosmetic"->{Cosmetics.get(r.value);if(!p.cosmetics.add(r.value)){p.petShards=Balance.add(p.petShards,100,"Pet Shards");description="100 Pet Shards (trait already owned)";}}
            default->throw new IllegalArgumentException("Unknown reward.");
        }
        p.cratesOpened=Balance.add(p.cratesOpened,1,"Crates opened");p.lastLoot=name(id)+" Crate • "+description;p.validate();
    }
}
