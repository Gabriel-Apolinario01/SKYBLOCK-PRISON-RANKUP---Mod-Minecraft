package br.com.prisonrankup.core;

import br.com.prisonrankup.collection.*;
import br.com.prisonrankup.boss.*;
import br.com.prisonrankup.equipment.*;
import br.com.prisonrankup.spawner.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ContentFeedbackTest {
    @Test void crateRevealShowsTheAmountActuallyCreditedWithBonuses(){
        var p=new PlayerProfile();p.rebirths=3;p.prestige=2;
        long before=p.money;DeepCrates.apply(p,"common",new DeepCrates.Reward("$500","money","",500,1));
        assertEquals("Basic Crate • $"+(p.money-before),p.lastLoot);assertTrue(p.money-before>500);
        before=p.tokens;DeepCrates.apply(p,"common",new DeepCrates.Reward("80 Tokens","tokens","",80,1));
        assertEquals("Basic Crate • "+(p.tokens-before)+" Tokens",p.lastLoot);assertTrue(p.tokens-before>80);
    }
    @Test void lateBasicMoneyTokensAndXpGrowButDoNotResetWithRebirth(){
        var p=new PlayerProfile();var money=new DeepCrates.Reward("$500","money","",500,400);
        assertEquals(500,DeepCrates.resolve(p,"common",money).amount());p.rank=p.highestRank=17;
        long value=25*Balance.mineValue(17);assertEquals(value,DeepCrates.resolve(p,"basic",money).amount());p.rank=0;
        assertEquals(value,DeepCrates.resolve(p,"common",money).amount());
        assertEquals(1440,DeepCrates.resolve(p,"common",new DeepCrates.Reward("Tokens","tokens","",80,1)).amount());
        assertTrue(DeepCrates.keyPrice(p,"common")>value);
    }
    @Test void configuredBossPoolMigrationOnlyReplacesTheOldDefaultTicket(){
        var c=new DeepCrates.Config();var rows=new java.util.ArrayList<>(c.tables.get("boss"));rows.set(0,new DeepCrates.Reward("Boss Ticket","ticket","",1,440));c.tables.put("boss",rows);
        assertTrue(DeepCrates.migrate(c,1));assertEquals("tokens",c.tables.get("boss").get(0).kind());assertFalse(DeepCrates.migrate(c,2));
        rows=new java.util.ArrayList<>(c.tables.get("boss"));var custom=new DeepCrates.Reward("Custom Ticket","ticket","",2,50);rows.set(0,custom);c.tables.put("boss",rows);
        DeepCrates.migrate(c,1);assertEquals(custom,c.tables.get("boss").get(0));c.validate();
    }
    @Test void bossPetsPreferMissingCompanionsAndDuplicatesBecomeShards(){
        var p=new PlayerProfile();p.rank=p.highestRank=17;var roll=new DeepCrates.Reward("Battle Raven • Rare","pet","battle_raven:1",1,80);
        for(int n=0;n<30;n++)DeepCrates.apply(p,"boss",roll);
        assertEquals(PetCatalog.ALL.size(),p.pets.size());assertEquals(13,p.petsObtained);assertEquals(17*50,p.petShards);assertTrue(p.lastLoot.contains("Pet Shards"));
        assertEquals(p.pets.size(),p.pets.stream().map(v->v.kind).distinct().count());
    }
    @Test void fullPetCollectionStillAcceptsCrateRewards(){
        var p=new PlayerProfile();for(int n=0;n<256;n++)p.pets.add(new PetData("xp",0));
        DeepCrates.apply(p,"common",new DeepCrates.Reward("Owl","pet","xp:0",1,1));assertEquals(256,p.pets.size());assertEquals(25,p.petShards);
    }
    @Test void petUpgradeKeepsIdentityXpAndEquipAndReleaseProtectsActivePet(){
        var p=new PlayerProfile();var pet=new PetData("xp",0);pet.xp=4500;pet.equipped=true;p.pets.add(pet);p.petShards=80;
        PetCare.upgrade(p,pet.id);assertSame(pet,p.pets.getFirst());assertEquals(1,pet.rarity);assertEquals(4500,pet.xp);assertTrue(pet.equipped);assertEquals(0,p.petShards);
        assertThrows(IllegalArgumentException.class,()->PetCare.release(p,pet.id));pet.equipped=false;long shards=PetCare.releaseValue(pet);PetCare.release(p,pet.id);assertEquals(shards,p.petShards);assertTrue(p.pets.isEmpty());assertThrows(IllegalArgumentException.class,()->PetCare.release(p,pet.id));
    }
    @Test void milestonesAndContractKeysGiveDeterministicActiveProgression(){
        var p=new PlayerProfile();for(int n=1;n<=10;n++){ActiveContracts.accept(p,"mining");var job=p.activeContracts.get("mining");job.progress=job.goal;ActiveContracts.claim(p,job.receipt);}
        assertEquals(3,p.keys.get("basic"));assertEquals(1,p.keys.get("epic"));assertEquals(1,p.keys.get("legendary"));
        TraitMilestones.claim(p,0);TraitMilestones.claim(p,1);assertThrows(IllegalArgumentException.class,()->TraitMilestones.claim(p,0));assertThrows(IllegalArgumentException.class,()->TraitMilestones.claim(p,2));
        p.activeCosmetic="aura_1";assertEquals(4,CollectionRules.traitBonus(p,"money"));
    }
    @Test void newNormalBossHitsAlwaysUseActualSwordDamage(){
        var sword=new SwordData();sword.tier=17;sword.xp=100000;sword.prestige=20;sword.enchants.put("sharpness",20);
        assertEquals(SwordEnchants.damage(sword),BossTrials.hit(sword,5000));assertTrue(BossTrials.hit(sword,5000)<5000);assertEquals(1,BossTrials.hit(sword,1));
        for(var kind:BossCatalog.ALL){assertEquals(kind.health(),BossTrials.health(kind,0,sword));for(int t=1;t<=5;t++)assertTrue(BossTrials.health(kind,t,sword)/SwordEnchants.damage(sword)>=20+t*8-.01);}
    }
    @Test void trialLedgerFreezesDifficultyAndRewardWhenCreated(){
        var ledger=new BossLedger();var sword=new SwordData();sword.tier=17;var owner=java.util.UUID.randomUUID();var id=java.util.UUID.randomUUID();
        var e=ledger.create(id,owner,10,"goblin",4,sword);float health=e.maxHealth;sword.prestige=20;assertEquals(health,e.maxHealth);assertEquals(2000,e.reward.money());assertEquals("legendary",BossTrials.extraKey(e));assertEquals(4,e.trialTier);
        assertTrue(ledger.beginDefeat(id,owner));assertTrue(ledger.finishDefeat(id));assertTrue(ledger.claim(id,owner));assertFalse(ledger.claim(id,owner));
    }
    @Test void spawnerSalesIncludeGlobalMoneyBonusesWithoutPickaxeOnlyEnchants(){
        var p=new PlayerProfile();p.prestige=2;p.rebirths=3;p.upgrades.put("money",2);p.cosmetics.add("aura_0");p.activeCosmetic="aura_0";
        var pet=new PetData("money",0);pet.equipped=true;p.pets.add(pet);p.enchants.put("money_finder",10);p.pickaxePrestige=2;
        assertEquals(71,Balance.moneyBonusPercent(p));p.storedSpawnerDrops.put("minecraft:beef",100L);assertEquals(1368,SpawnerStorage.saleValue(p,"minecraft:beef"));
        // Trait particle registrations require a running game; the full sale is also covered there.
        p.cosmetics.clear();p.activeCosmetic="";
        assertEquals(1352,SpawnerStorage.sell(p,"minecraft:beef"));assertEquals(1352,p.totalMoneyEarned);assertEquals(0,SpawnerStorage.sell(p,"minecraft:beef"));
    }
    @Test void overflowKeepsStoredDropsAndPets(){
        var p=new PlayerProfile();p.money=Balance.MAX_AMOUNT;p.storedSpawnerDrops.put("minecraft:beef",10L);assertThrows(IllegalArgumentException.class,()->SpawnerStorage.sell(p,"minecraft:beef"));assertEquals(10,p.storedSpawnerDrops.get("minecraft:beef"));
        var pet=new PetData("xp",0);p.pets.add(pet);p.petShards=Balance.MAX_AMOUNT;assertThrows(IllegalArgumentException.class,()->PetCare.release(p,pet.id));assertEquals(1,p.pets.size());
    }
    @Test void earlyPetsAreUsefulAndSlotsUnlockBeforePrestige(){
        var p=new PlayerProfile();assertEquals(15,PetCatalog.bonus(new PetData("xp",0)));assertEquals(18,PetCatalog.bonus(new PetData("money",0)));assertEquals(1,CollectionRules.slots(p));p.highestRank=3;assertEquals(2,CollectionRules.slots(p));p.highestRank=12;assertEquals(3,CollectionRules.slots(p));assertEquals(0,p.prestige);
    }
}
