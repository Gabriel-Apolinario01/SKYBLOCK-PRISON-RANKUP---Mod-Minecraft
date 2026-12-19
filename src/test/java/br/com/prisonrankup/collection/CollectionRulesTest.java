package br.com.prisonrankup.collection;

import br.com.prisonrankup.core.*;
import org.junit.jupiter.api.*;
import java.util.Random;
import static org.junit.jupiter.api.Assertions.*;

class CollectionRulesTest {
    @BeforeEach void defaults() { CollectionRules.install(new CrateConfig()); Balance.install(new Balance.Config()); }
    @Test void keyConsumptionAndOneRewardArePersistentState() {
        PlayerProfile p=new PlayerProfile(); p.keys.put("common",1);
        CollectionRules.open(p,"common",new Random(1));
        assertEquals(0,p.keys.get("common")); assertEquals(1,p.cratesOpened); assertFalse(p.lastLoot.isEmpty());
        assertThrows(IllegalArgumentException.class,()->CollectionRules.open(p,"common",new Random(1)));
        assertEquals(1,p.cratesOpened);
    }
    @Test void fusionIsAllOrNothingAndDoesNotConsumeEquippedPets() {
        PlayerProfile p=new PlayerProfile(); p.money=900000;p.rank=5;p.highestRank=5; p.tokens=499;
        // Duplicate companions originate in loot, never repeat shop purchases.
        for(int i=0;i<3;i++){p.pets.add(new br.com.prisonrankup.collection.PetData("money",0));p.petsObtained++;}
        String id=p.pets.get(0).id;
        assertThrows(IllegalArgumentException.class,()->CollectionRules.fuse(p,id)); assertEquals(3,p.pets.size()); assertEquals(499,p.tokens);
        p.tokens=500; p.pets.get(0).equipped=true;
        assertThrows(IllegalArgumentException.class,()->CollectionRules.fuse(p,id)); assertEquals(500,p.tokens);
        p.pets.get(0).equipped=false; p.pets.get(0).xp=899;p.pets.get(1).xp=1;p.pets.get(2).xp=1;
        PetData result=CollectionRules.fuse(p,id); assertEquals(1,p.pets.size()); assertEquals(1,result.rarity); assertEquals(300,result.xp); assertEquals(0,p.tokens);
    }
    @Test void petSlotsAndBonusesAffectTheActualMiningFormula() {
        PlayerProfile p=new PlayerProfile(); p.money=400000;p.rank=5;p.highestRank=5;
        CollectionRules.buyPet(p,"money"); CollectionRules.buyPet(p,"backpack");
        assertTrue(CollectionRules.equip(p,p.pets.get(0).id)); assertTrue(CollectionRules.equip(p,p.pets.get(1).id));
        assertTrue(Economy.mine(p,0,"minecraft:stone",100)); assertEquals(118,Economy.saleValue(p)); assertEquals(1,p.pets.get(0).xp);
        assertEquals(62,Balance.capacity(p));assertTrue(CollectionRules.equip(p,p.pets.get(1).id));assertEquals(50,Balance.capacity(p));
    }
    @Test void configRejectsRecursiveKeysAndInvalidWeights() {
        CrateConfig c=new CrateConfig(); c.rewards[0]="key"; assertThrows(IllegalArgumentException.class,()->CollectionRules.install(c));
        CrateConfig invalid=new CrateConfig(); invalid.weights[0]=-1; assertThrows(IllegalArgumentException.class,()->CollectionRules.install(invalid));
    }
    @Test void buyingKeyValidatesRankAndCostBeforeConsumption() {
        PlayerProfile p=new PlayerProfile(); p.money=999;
        assertFalse(CollectionRules.buyKey(p,"common")); assertEquals(999,p.money);
        p.money=1000; assertTrue(CollectionRules.buyKey(p,"common")); assertEquals(0,p.money); assertEquals(1,p.keys.get("common"));
    }
}
