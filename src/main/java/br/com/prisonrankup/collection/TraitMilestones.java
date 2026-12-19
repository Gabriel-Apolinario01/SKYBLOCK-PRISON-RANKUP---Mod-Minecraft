package br.com.prisonrankup.collection;

import br.com.prisonrankup.core.*;

/** Earn the six normal traits through visible, permanent active-play milestones. */
public final class TraitMilestones {
    public static final int[] TARGETS={3,9,18,30,50,75};
    private TraitMilestones() {}
    public static int completed(PlayerProfile p){return p.contractsCompleted.values().stream().mapToInt(Integer::intValue).sum();}
    public static void claim(PlayerProfile p,int tier){
        if(tier<0||tier>=TARGETS.length)throw new IllegalArgumentException("Unknown trait milestone.");
        if(completed(p)<TARGETS[tier])throw new IllegalArgumentException("Complete "+TARGETS[tier]+" contracts to unlock this trait.");
        if(!p.cosmetics.add("aura_"+tier))throw new IllegalArgumentException("This trait is already unlocked.");
    }
}
