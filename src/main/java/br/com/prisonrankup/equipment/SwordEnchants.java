package br.com.prisonrankup.equipment;

import br.com.prisonrankup.core.*;
import java.util.*;

public final class SwordEnchants {
    public record Enchant(String id,String name,int max,int tier,long baseCost) {}
    public static final List<Enchant> ALL=List.of(new Enchant("sharpness","Sharpness",20,0,60),new Enchant("combat_wisdom","Battle Wisdom",20,0,40),new Enchant("guard","Guard",15,2,100));
    public static Enchant get(String id){return ALL.stream().filter(e->e.id.equals(id)).findFirst().orElseThrow(()->new IllegalArgumentException("Unknown sword enchantment."));}
    public static long cost(String id,int current){var e=get(id);if(current<0||current>=e.max)throw new IllegalArgumentException("Enchantment at maximum level.");return e.baseCost*(current+1L)*(current+1L);}
    public static void upgrade(PlayerProfile p,SwordData s,String id){var e=get(id);int lv=s.enchants.getOrDefault(id,0);long cost=cost(id,lv);if(s.tier<e.tier||p.tokens<cost)throw new IllegalArgumentException("Requires tier "+EquipmentRules.swordName(e.tier)+" and "+cost+" Tokens.");p.tokens-=cost;s.enchants.put(id,lv+1);}
    public static String effect(String id,int lv){return switch(id){case "sharpness"->"Damage: +"+lv*2+"%";case "combat_wisdom"->"Sword XP: +"+lv+"%";case "guard"->"Damage taken: -"+lv+"% while held";default->throw new IllegalArgumentException("Unknown enchantment.");};}
    public static int xpBonus(PlayerProfile p,SwordData s){return Math.min(80,br.com.prisonrankup.collection.CollectionRules.bonus(p,"combat")+s.enchants.getOrDefault("combat_wisdom",0))+br.com.prisonrankup.collection.CollectionRules.bonus(p,"xp");}
    public static float damage(SwordData s){return EquipmentRules.swordDamage(s)*(1+s.enchants.getOrDefault("sharpness",0)*.02F);}
    public static float incoming(SwordData s,float amount){return amount*(1-s.enchants.getOrDefault("guard",0)*.01F);}
}
