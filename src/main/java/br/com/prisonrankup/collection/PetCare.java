package br.com.prisonrankup.collection;

import br.com.prisonrankup.core.*;

/** Duplicate companions become a persistent upgrade resource, without deleting existing pets. */
public final class PetCare {
    private PetCare() {}
    public static PetData get(PlayerProfile p,String id){return p.pets.stream().filter(v->v.id.equals(id)).findFirst().orElseThrow(()->new IllegalArgumentException("Pet not found."));}
    public static long releaseValue(PetData pet){return 15L*(pet.rarity+1)+pet.level()/10;}
    public static long upgradeCost(PetData pet){return 80L*(1L<<pet.rarity);}
    public static String award(PlayerProfile p,String kind,int rarity){
        PetCatalog.get(kind);if(rarity<0||rarity>5)throw new IllegalArgumentException("Invalid pet rarity.");
        if(p.pets.size()>=256||p.pets.stream().anyMatch(v->v.kind.equals(kind)&&v.rarity>=rarity)){
            long shards=25L*(rarity+1);p.petShards=Balance.add(p.petShards,shards,"Pet Shards");return shards+" Pet Shards (duplicate companion)";
        }
        long total=Balance.add(p.petsObtained,1,"Pets obtained");var pet=new PetData(kind,rarity);p.pets.add(pet);p.petsObtained=total;return pet.name();
    }
    public static void release(PlayerProfile p,String id){
        var pet=get(p,id);if(pet.equipped)throw new IllegalArgumentException("Unequip this pet before releasing it.");
        long shards=Balance.add(p.petShards,releaseValue(pet),"Pet Shards");p.pets.remove(pet);p.petShards=shards;
    }
    public static void upgrade(PlayerProfile p,String id){
        var pet=get(p,id);if(pet.rarity>=5)throw new IllegalArgumentException("This pet is already Divine.");
        long cost=upgradeCost(pet);if(p.petShards<cost)throw new IllegalArgumentException("Requires "+cost+" Pet Shards. Earn them from duplicate crate pets or release unused companions.");
        p.petShards-=cost;pet.rarity++;
    }
}
