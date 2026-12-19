package br.com.prisonrankup.collection;

import br.com.prisonrankup.core.*;
import java.util.*;

/** Atomic server-side collection rules. Physical deliveries use profile.pendingItems. */
public final class CollectionRules {
    public static final String[] CRATES={"common","rare","epic","legendary","mythic","prestige"};
    public static final String[] RARITIES={"Common","Rare","Epic","Legendary","Mythic","Divine"};
    public static final Map<String,String> KINDS=PetCatalog.ALL.stream().collect(java.util.stream.Collectors.toMap(PetCatalog.Kind::id,PetCatalog.Kind::name));
    private static CrateConfig config=new CrateConfig();
    private CollectionRules() {}
    public static void install(CrateConfig next) { next.validate(); config=copy(next); }
    public static CrateConfig configuration() { return copy(config); }
    private static CrateConfig copy(CrateConfig from) {CrateConfig c=new CrateConfig();c.keyPrices=from.keyPrices.clone();c.ranks=from.ranks.clone();c.weights=from.weights.clone();c.rewards=from.rewards.clone();return c;}
    public static int tier(String id) { for(int i=0;i<CRATES.length;i++) if(CRATES[i].equals(id)) return i; throw new IllegalArgumentException("Unknown crate."); }
    public static long price(String id) { return config.keyPrices[tier(id)]; }
    public static int slots(PlayerProfile p) { return p.prestige>0||p.highestRank>=12?3:p.highestRank>=3?2:1; }
    public static int bonus(PlayerProfile p,String kind) {
        int percent=0;
        for(PetData pet:p.pets) if(pet.equipped&&PetCatalog.specialty(pet.kind).equals(kind)) percent+=PetCatalog.bonus(pet);
        return Math.min(60,percent)+((kind.equals("money")||kind.equals("tokens")||kind.equals("xp"))?Rebirth.bonus(p,kind)+traitBonus(p,kind):0);
    }
    public static int traitBonus(PlayerProfile p,String kind){
        if(p.activeCosmetic.isEmpty()||!p.cosmetics.contains(p.activeCosmetic))return 0;
        int tier=p.activeCosmetic.matches("aura_[0-5]")?Integer.parseInt(p.activeCosmetic.substring(5)):3;
        return kind.equals("xp")?tier+1:(tier+1)*2;
    }
    public static boolean buyKey(PlayerProfile p,String id) {
        int tier=tier(id); long cost=DeepCrates.keyPrice(p,id); int count=p.keys.getOrDefault(id,0);
        if(p.rank<config.ranks[tier]||(tier==5&&p.prestige==0)||p.money<cost||count==Integer.MAX_VALUE) return false;
        p.money-=cost; p.keys.put(id,count+1); return true;
    }
    public static String open(PlayerProfile p,String id,Random random) {
        p.validate(); int tier=tier(id), count=p.keys.getOrDefault(id,0);
        if(count<1) throw new IllegalArgumentException("You do not have a Key: "+id+".");
        if(p.pets.size()>=256) throw new IllegalArgumentException("Your collection is full (256 pets). Fuse pets before opening.");
        long nextRoll=Balance.add(p.cratesOpened,1,"Crates opened");
        int[] weights=config.weights.clone();
        int luck=bonus(p,"luck"); for(int i=3;i<weights.length;i++) weights[i]=weights[i]*(100+luck)/100;
        int roll=random.nextInt(Arrays.stream(weights).sum()),index=0;
        while(roll>=weights[index]) roll-=weights[index++];
        String kind=config.rewards[index],description;
        long money=0,tokens=0,gems=0; PetData pet=null;
        int nextTickets=p.pendingItems.getOrDefault("prisonrankup:goblin_king_ticket",0);
        switch(kind) {
            case "money" -> { money=Math.max(1,config.keyPrices[tier]/5); description="+"+money+" Money"; }
            case "tokens" -> { tokens=100L*(tier+1)*(tier+1); description="+"+tokens+" Tokens"; }
            case "gems" -> { gems=tier+1; description="+"+gems+" Gems"; }
            case "pet" -> { String[] kinds=KINDS.keySet().stream().sorted().toArray(String[]::new); pet=new PetData(kinds[random.nextInt(kinds.length)],tier); description=pet.name(); }
            case "ticket" -> { if(nextTickets==Integer.MAX_VALUE) throw new IllegalArgumentException("Pending ticket limit reached."); nextTickets++; description="Goblin King Ticket"; }
            case "cosmetic" -> description="Aura "+RARITIES[tier]+" unlocked";
            default -> throw new IllegalArgumentException("Invalid reward.");
        }
        long petsTotal=pet==null?p.petsObtained:Balance.add(p.petsObtained,1,"Pets obtained");
        Economy.earnedReward(p,money,tokens,gems); // All economic failure happens before consumption.
        p.keys.put(id,count-1); p.cratesOpened=nextRoll;
        if(pet!=null) {p.pets.add(pet);p.petsObtained=petsTotal;}
        if(kind.equals("ticket")) p.pendingItems.put("prisonrankup:goblin_king_ticket",nextTickets);
        if(kind.equals("cosmetic")) p.cosmetics.add("aura_"+tier);
        p.lastLoot=id+": "+description;
        return p.lastLoot;
    }
    public static String probabilities(PlayerProfile p,String id) {
        tier(id); int[] weights=config.weights.clone(); int luck=bonus(p,"luck");
        for(int i=3;i<6;i++) weights[i]=weights[i]*(100+luck)/100;
        int total=Arrays.stream(weights).sum(); StringBuilder result=new StringBuilder();
        for(int i=0;i<6;i++) { if(i>0)result.append(" | "); result.append(config.rewards[i]).append(' ').append(String.format(Locale.ROOT,"%.1f",weights[i]*100.0/total)).append('%'); }
        return result.toString();
    }
    public static boolean buyPet(PlayerProfile p,String kind) {
        return buyPet(p,kind,0);
    }
    public static boolean buyPet(PlayerProfile p,String kind,int rarity) {
        if(!KINDS.containsKey(kind)) throw new IllegalArgumentException("Invalid pet type.");
        long price=PetCatalog.price(kind,rarity);
        if(p.pets.stream().anyMatch(pet->pet.kind.equals(kind))||!PetCatalog.unlocked(p,kind,rarity)||p.money<price||p.pets.size()>=256) return false;
        long total=Balance.add(p.petsObtained,1,"Pets obtained");
        PetData pet=new PetData(kind,rarity); p.money-=price; p.pets.add(pet);p.petsObtained=total; return true;
    }
    public static boolean equip(PlayerProfile p,String id) {
        PetData pet=p.pets.stream().filter(x->x.id.equals(id)).findFirst().orElseThrow(()->new IllegalArgumentException("This pet is not in your collection."));
        if(!pet.equipped&&p.pets.stream().filter(x->x.equipped).count()>=slots(p)) return false;
        if(pet.equipped&&pet.kind.equals("backpack")&&Balance.usedCapacity(p)>Balance.CAPACITIES[p.backpackTier])
            throw new IllegalArgumentException("Empty your Backpack before unequipping this capacity pet.");
        pet.equipped=!pet.equipped; return true;
    }
    public static PetData fuse(PlayerProfile p,String id) {
        PetData seed=p.pets.stream().filter(x->x.id.equals(id)).findFirst().orElseThrow(()->new IllegalArgumentException("Invalid pet."));
        if(seed.equipped)throw new IllegalArgumentException("Unequip this companion before fusion.");
        if(seed.rarity>=5) throw new IllegalArgumentException("Divine is the highest rarity.");
        List<PetData> selected=new ArrayList<>();selected.add(seed);selected.addAll(p.pets.stream().filter(x->!x.id.equals(seed.id)&&x.kind.equals(seed.kind)&&x.rarity==seed.rarity&&!x.equipped).limit(2).toList());
        long cost=500L*(seed.rarity+1)*(seed.rarity+1);
        if(selected.size()!=3||p.tokens<cost) throw new IllegalArgumentException("Fusion requires 3 matching unequipped pets and "+cost+" Tokens.");
        PetData result=new PetData(seed.kind,seed.rarity+1);
        result.xp=selected.stream().mapToLong(x->x.xp).sum()/3;
        long total=Balance.add(p.petsObtained,1,"Pets obtained");
        p.tokens-=cost; p.pets.removeAll(selected); p.pets.add(result);p.petsObtained=total; return result;
    }
    public static void cosmetic(PlayerProfile p,String id) {
        if(!id.isEmpty()&&!p.cosmetics.contains(id))throw new IllegalArgumentException("This aura is still locked.");
        p.activeCosmetic=id;
    }
    public static void earnedBlock(PlayerProfile p) {
        for(PetData pet:p.pets) if(pet.equipped) pet.xp=Math.min(49_500,pet.xp+1);
    }
}
