package br.com.prisonrankup.collection;

import java.util.UUID;

public final class PetData {
    public String id = UUID.randomUUID().toString();
    public String kind;
    public int rarity;
    public long xp;
    public boolean equipped;
    public PetData(String kind,int rarity) { this.kind=kind; this.rarity=rarity; }
    public int level() { return 1+(int)Math.min(99,xp/500); }
    public String name() { return CollectionRules.KINDS.get(kind)+" "+CollectionRules.RARITIES[rarity]+" Lv."+level(); }
}
