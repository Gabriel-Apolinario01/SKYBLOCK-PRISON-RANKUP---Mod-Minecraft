package br.com.prisonrankup.core;

import java.util.*;

/** Shared by purchase validation and the always-browsable catalogue. */
public final class EnchantRequirements {
    public static List<String> missing(PlayerProfile p,String id) {
        var e=Balance.ENCHANTS.get(id);
        if(e==null)throw new IllegalArgumentException("Unknown enchantment.");
        var reasons=new ArrayList<String>();int level=p.enchants.getOrDefault(id,0);
        if(level>=e.maxLevel())reasons.add("Maximum level reached");
        if(p.rank<e.requiredRank())reasons.add("Requires Rank "+Balance.rankName(e.requiredRank())+" (current "+Balance.rankName(p.rank)+")");
        if(p.prestige<e.requiredPrestige())reasons.add("Requires Prestige "+e.requiredPrestige());
        if(level==0&&p.enchants.values().stream().filter(n->n>0).count()>=br.com.prisonrankup.equipment.EquipmentRules.slots(p))reasons.add("No free enchantment slot: evolve your pickaxe");
        if(level<e.maxLevel()&&p.tokens<Balance.enchantCost(id,level))reasons.add("Need "+(Balance.enchantCost(id,level)-p.tokens)+" more Tokens");
        return List.copyOf(reasons);
    }
    public static String description(PlayerProfile p,String id){var reasons=missing(p,id);return reasons.isEmpty()?"Ready to upgrade":"Locked: "+String.join("; ",reasons);}
}
