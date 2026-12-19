package br.com.prisonrankup.farm;
import br.com.prisonrankup.core.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CropEconomyTest {
    @Test void potatoNeedsDAndCarrotNeedsIWithoutModuleUpgrades(){
        var p=new PlayerProfile();assertFalse(CropEconomy.unlocked(p,"potato"));p.rank=3;p.highestRank=Math.max(p.highestRank,3);assertTrue(CropEconomy.unlocked(p,"potato"));assertFalse(CropEconomy.unlocked(p,"carrot"));p.rank=2;p.highestRank=Math.max(p.highestRank,2);assertFalse(CropEconomy.unlocked(p,"carrot"));p.farmLevels.put("potato",2);assertFalse(CropEconomy.unlocked(p,"carrot"));p.rank=8;p.highestRank=Math.max(p.highestRank,8);assertTrue(CropEconomy.unlocked(p,"carrot"));
        assertEquals(10,CropEconomy.get("potato").buy());assertEquals(10,CropEconomy.sale("minecraft:potato"));assertEquals(200,CropEconomy.get("carrot").buy());assertEquals(200,CropEconomy.sale("minecraft:carrot"));
    }
    @Test void directPlantItemResaleBreaksEvenAndLaterCropsPayMore(){
        for(var c:CropEconomy.catalog())assertEquals(c.buy(),c.sell(),c.id());
        var p=new PlayerProfile();double previous=0;for(String id:new String[]{"wheat","potato","beetroot","carrot","pumpkin","melon","sugar_cane","nether_wart"}){double income=CropEconomy.netYield(p,id)*CropEconomy.get(id).sell()*60D/CropEconomy.get(id).seconds();assertTrue(income>previous,id);previous=income;}
    }
    @Test void automationCannotSellReplantReserveAndPausesAtStockLimit(){
        var p=new PlayerProfile();p.rank=3;p.highestRank=Math.max(p.highestRank,3);p.farmLevels.put("potato",1);p.farmSeeds.put("potato",8);p.farmStock.put("potato",768L);p.farmProgress.put("potato",1200);
        assertEquals(0,FarmRules.harvest(p));assertEquals(1200,p.farmProgress.get("potato"));assertEquals("Storage full",FarmRules.farmState(p,"potato"));
        assertEquals(640,FarmRules.sell(p,64));assertEquals(8,p.farmSeeds.get("potato"));assertEquals(16,FarmRules.harvest(p));assertEquals(16,p.farmSeeds.get("potato"));
    }
    @Test void firstMachinesCostFiveThousandButNeedManualExperience(){
        var p=new PlayerProfile();p.money=100000;p.rank=10;p.highestRank=Math.max(p.highestRank,10);p.highestRank=10;p.plotLevel=6;p.farmLevels.put("wheat",5);
        for(var m:MachineCatalog.ALL){assertEquals(5000,MachineCatalog.cost(p,m.id()));assertFalse(FarmRules.machine(p,m.id()));}
        assertEquals(100000,p.money);p.manualFarmHarvests=12;for(var m:MachineCatalog.ALL)assertTrue(FarmRules.machine(p,m.id()));assertEquals(80000,p.money);
    }
    @Test void currentRankIsRequiredAndTreesAreNotForSale(){
        var p=new PlayerProfile();p.highestRank=17;p.farmLevels.put("carrot",5);p.farmStock.put("carrot",32L);p.farmProgress.put("carrot",1200);
        assertFalse(CropEconomy.unlocked(p,"carrot"));assertEquals(0,FarmRules.harvest(p));assertEquals(32,p.farmStock.get("carrot"));
        p.rank=8;p.highestRank=Math.max(p.highestRank,8);assertTrue(CropEconomy.unlocked(p,"carrot"));assertTrue(CropEconomy.catalog().stream().noneMatch(c->c.id().equals("trees")));
        p.money=100000;assertFalse(FarmRules.upgradeFarm(p,"trees"));
    }
    @Test void startingRankPricesAndMineRewardsGiveBoundedEstimate(){
        var c=new Balance.Config();assertEquals(5000,c.rankCosts[0]);assertEquals(32500,c.rankCosts[1]);
        double a=c.rankCosts[0]/(37.5*c.mineValues[0]*1.45),b=c.rankCosts[1]/(37.5*c.mineValues[1]*1.45);
        assertTrue(a>=4&&a<=6);assertTrue(b>=8&&b<=11);
    }
}
