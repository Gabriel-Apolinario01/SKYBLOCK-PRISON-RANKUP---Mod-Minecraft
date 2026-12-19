package br.com.prisonrankup.core;

import br.com.prisonrankup.collection.*;
import br.com.prisonrankup.equipment.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

final class DeepProgressionTest {
    @Test void distinctCratesHaveExactRareChanceAndNoSeparateSwords(){
        assertEquals(4,DeepCrates.IDS.size());
        var pools=new java.util.HashSet<java.util.List<DeepCrates.Reward>>();
        for(String id:DeepCrates.IDS){var pool=DeepCrates.rewards(id);pools.add(pool);assertEquals(1000,pool.stream().mapToInt(DeepCrates.Reward::weight).sum());assertTrue(pool.stream().anyMatch(r->r.weight()==1));assertTrue(pool.stream().noneMatch(r->r.kind().equals("sword")));assertTrue(DeepCrates.odds(id).stream().anyMatch(s->s.contains("0.10%")));}
        assertEquals(4,pools.size());
    }
    @Test void bestSwordMigrationKeepsOneIdentityAndArchivesOtherProgress(){
        var p=new PlayerProfile();var a=new SwordData();a.tier=1;a.xp=240;var b=new SwordData();b.tier=4;b.xp=1000;b.kills=4;
        p.swords.put(a.id,a);p.swords.put(b.id,b);var result=EquipmentProgress.consolidate(p);assertEquals(b.id,result.id);assertEquals(1000,result.xp);assertEquals(2,p.swords.size());
        assertSame(result,EquipmentProgress.consolidate(p));assertEquals(b.id,p.mainSwordId);
    }
    @Test void petPriceCurveAndExclusivePetsStayOutOfStore(){
        assertEquals(3000,PetCatalog.price("xp",0));assertEquals(20000,PetCatalog.price("farms",0));assertEquals(100000,PetCatalog.price("backpack",0));
        var p=new PlayerProfile();p.rank=17;p.highestRank=17;p.prestige=10;p.money=100000000;
        assertFalse(CollectionRules.buyPet(p,"astral_drake",2));var pet=new PetData("grove_wisp",1);p.pets.add(pet);
        assertEquals(0,CollectionRules.bonus(p,"farms"));pet.equipped=true;assertEquals(44,CollectionRules.bonus(p,"farms"));pet.equipped=false;assertEquals(0,CollectionRules.bonus(p,"farms"));
    }
}
