package br.com.prisonrankup.equipment;

import br.com.prisonrankup.core.*;
import br.com.prisonrankup.collection.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ExperienceAndPetTest {
    @Test void earlyThresholdsAreTwentyPercentFasterWithoutDiscountingEndgameSteps(){
        assertEquals(80,EquipmentExperience.threshold(2,false));assertEquals(240,EquipmentExperience.threshold(3,false));
        assertEquals(3600,EquipmentExperience.threshold(10,false));assertEquals(40,EquipmentExperience.threshold(2,true));
        assertEquals(2900,EquipmentExperience.threshold(30,false)-EquipmentExperience.threshold(29,false));
        for(boolean sword:new boolean[]{false,true})for(int lv=2;lv<=100;lv++){
            long threshold=EquipmentExperience.threshold(lv,sword);assertEquals(lv-1,EquipmentExperience.level(threshold-1,sword));assertEquals(lv,EquipmentExperience.level(threshold,sword));
        }
    }
    @Test void wisdomFractionSurvivesSmallRewardsAndDisabledPetsDoNotApply(){
        var p=new PlayerProfile();p.backpackTier=2;p.enchants.put("miner_wisdom",1);var pet=new PetData("xp",0);p.pets.add(pet);
        for(int i=0;i<100;i++)assertTrue(Economy.mine(p,0,"minecraft:oak_log",5));assertEquals(101,p.pickaxeXp);
        pet.equipped=true;for(int i=0;i<100;i++)assertTrue(Economy.mine(p,0,"minecraft:oak_log",5));assertEquals(217,p.pickaxeXp);
        pet.equipped=false;assertEquals(0,CollectionRules.bonus(p,"xp"));
    }
    @Test void fortuneAwardsRealResourcesButNeverMoreXpOrOverflowingCapacity(){
        var p=new PlayerProfile();p.enchants.put("fortune",50);for(int i=0;i<25;i++)assertTrue(Economy.mine(p,0,"minecraft:oak_log",5));
        assertEquals(50,Balance.usedCapacity(p));assertEquals(25,p.blocksMined);assertEquals(25,p.pickaxeXp);assertFalse(Economy.mine(p,0,"minecraft:oak_log",5));
        assertEquals(250,Economy.sell(p));
    }
    @Test void specialtiesRaritiesAndUnlocksHaveDistinctPricesAndBoundedBenefits(){
        var p=new PlayerProfile();p.money=1000000;
        assertTrue(CollectionRules.buyPet(p,"xp",0));assertEquals(997000,p.money);
        long before=p.money;assertFalse(CollectionRules.buyPet(p,"gems",0));assertEquals(before,p.money);
        assertFalse(CollectionRules.buyPet(p,"xp",4));p.rank=17;p.highestRank=17;p.prestige=2;
        assertFalse(CollectionRules.buyPet(p,"xp",4));assertEquals(before,p.money);
        // A rare crate may award another copy even when the species is already owned.
        p.pets.add(new PetData("xp",4));assertEquals(60,PetCatalog.bonus(p.pets.get(1)));
        assertNotEquals(PetCatalog.price("xp",0),PetCatalog.price("money",0));
        p.pets.forEach(v->v.equipped=true);assertEquals(60,CollectionRules.bonus(p,"xp"));
    }
    @Test void combatPetChangesOnlyItsSwordXpAndFractionsPersist(){
        var p=new PlayerProfile();var pet=new PetData("combat",0);pet.equipped=true;p.pets.add(pet);var a=new SwordData();var b=new SwordData();
        EquipmentRules.gainSwordXp(p,a,19);assertEquals(22,a.xp);assertEquals(80,a.xpFraction);
        EquipmentRules.gainSwordXp(p,a,1);assertEquals(24,a.xp);assertEquals(0,b.xp);
        pet.equipped=false;EquipmentRules.gainSwordXp(p,a,20);assertEquals(44,a.xp);
    }
}
