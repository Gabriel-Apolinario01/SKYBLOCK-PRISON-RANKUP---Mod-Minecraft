package br.com.prisonrankup.farm;

import br.com.prisonrankup.core.*;
import java.util.List;

/** Token upgrades are permanent, independent from pickaxe enchantments. */
public final class HoeEnchants {
    public record Enchant(String id,String name,int max,int rank,long base,String icon,String effect){}
    public static final List<Enchant> ALL=List.of(
        new Enchant("fortune","Fortune",50,0,100,"diamond","+10% harvested produce per level"),
        new Enchant("token_finder","Token Finder",50,1,200,"amethyst_shard","+1 Token per mature harvest per level; Rebirth and Traits apply"),
        new Enchant("wisdom","Wisdom",20,3,250,"experience_bottle","+10% Hoe XP per level"),
        new Enchant("green_thumb","Green Thumb",20,5,300,"oak_sapling","Replanted crops start their next growth stage 2% sooner per level"));
    public static Enchant get(String id){return ALL.stream().filter(e->e.id().equals(id)).findFirst().orElseThrow(()->new IllegalArgumentException("Unknown Hoe enchantment."));}
    public static int level(PlayerProfile p,String id){return p.hoeEnchants.getOrDefault(id,0);}
    public static long cost(PlayerProfile p,String id){long next=level(p,id)+1;return get(id).base()*next*next;}
    public static String missing(PlayerProfile p,String id){var e=get(id);if(level(p,id)>=e.max())return "Maximum level reached";if(p.rank<e.rank())return "Requires Rank "+Balance.rankName(e.rank());if(p.tokens<cost(p,id))return "Requires "+cost(p,id)+" Tokens; missing "+(cost(p,id)-p.tokens);return "";}
    public static void upgrade(PlayerProfile p,String id){String missing=missing(p,id);if(!missing.isEmpty())throw new IllegalArgumentException(missing);p.tokens-=cost(p,id);p.hoeEnchants.put(id,level(p,id)+1);}
}
