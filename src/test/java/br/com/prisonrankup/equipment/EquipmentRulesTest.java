package br.com.prisonrankup.equipment;
import br.com.prisonrankup.core.*;
import br.com.prisonrankup.collection.BossCrateRules;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class EquipmentRulesTest {
    @Test void pickaxeUpgradeValidatesAllRequirementsBeforeCharging(){var p=new PlayerProfile();p.money=250;p.tokens=50;p.pickaxeXp=50;assertThrows(IllegalArgumentException.class,()->EquipmentRules.upgradePickaxe(p));assertEquals(250,p.money);p.rank=1;p.highestRank=1;EquipmentRules.upgradePickaxe(p);assertEquals(1,p.pickaxeTier);assertEquals(0,p.money);assertEquals(0,p.tokens);assertEquals(50,p.pickaxeXp);}
    @Test void pickaxePrestigeKeepsIdentityTierAndEnchants(){var p=new PlayerProfile();p.pickaxeTier=10;p.pickaxeXp=50000;p.gems=25;p.enchants.put("efficiency",3);String id=p.pickaxeId;EquipmentRules.prestigePickaxe(p);assertEquals(0,p.pickaxeXp);assertEquals(1,p.pickaxePrestige);assertEquals(10,p.pickaxeTier);assertEquals(id,p.pickaxeId);assertEquals(3,p.enchants.get("efficiency"));assertThrows(IllegalArgumentException.class,()->EquipmentRules.prestigePickaxe(p));}
    @Test void swordExperienceIsIndependentAndTierChangePreservesIdentity(){var p=new PlayerProfile();p.money=1000;p.tokens=100;p.rank=1;p.highestRank=1;var a=new SwordData();var b=new SwordData();a.xp=50;String id=a.id;EquipmentRules.upgradeSword(p,a);assertEquals(1,a.tier);assertEquals(id,a.id);assertEquals(0,b.tier);assertEquals(0,b.xp);assertEquals(50,a.xp);}
    @Test void swordPrestigeAndSkillDamageUseRealState(){var p=new PlayerProfile();p.gems=25;var s=new SwordData();s.tier=10;s.xp=20000;EquipmentRules.prestigeSword(p,s);assertEquals(0,s.xp);assertEquals(1,s.prestige);assertEquals(14,EquipmentRules.swordDamage(s));}
    @Test void moneyAloneCannotReachZ(){var p=new PlayerProfile();p.money=Balance.MAX_AMOUNT;assertEquals(2,Economy.rankUpMax(p));assertEquals(2,p.rank);assertFalse(RankRequirements.missing(p,3).isEmpty());p.farmHarvested=24;p.claimedQuests.add("first_block");assertTrue(Economy.rankUp(p));assertFalse(Economy.rankUp(p));}
    @Test void firstMiningKeyIsGuaranteedWithoutEnchant(){var p=new PlayerProfile();p.backpackTier=2;for(int i=0;i<100;i++)assertTrue(Economy.mine(p,0,"minecraft:oak_log",5));assertEquals(1,p.keys.get("common"));assertEquals(0,p.pickaxeWear);}
    @Test void bossCrateConsumesExactlyOneKeyAndCannotRepeat(){var p=new PlayerProfile();p.keys.put("boss",1);BossCrateRules.open(p,new java.util.Random(5));assertEquals(0,p.keys.get("boss"));assertEquals(1,p.cratesOpened);assertThrows(IllegalArgumentException.class,()->BossCrateRules.open(p,new java.util.Random(5)));}
    @Test void bossCrateRejectsInvalidWeights(){var c=new BossCrateRules.Config();c.weights[3]=0;assertThrows(IllegalArgumentException.class,()->BossCrateRules.install(c));}
}
