package br.com.prisonrankup.farm;
import br.com.prisonrankup.core.*;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class FarmRulesTest {
    private PlayerProfile manual(String id){var p=new PlayerProfile();p.money=100000;p.rank=10;p.highestRank=Math.max(p.highestRank,10);p.highestRank=10;p.farmLevels.put("wheat",5);if(!id.equals("wheat"))p.farmLevels.put(id,1);else p.farmLevels.put(id,1);p.farmSeeds.put(id,CropEconomy.seedCount(id));assertTrue(FarmRules.plant(p,id));return p;}
    @Test void unavailableFarmKeepsMaturityAndCannotBeAutoHarvested(){
        var p=manual("carrot");p.farmProgress.put("carrot",1200);p.tokens=10;p.farmPlanted.add("wheat");
        p.machineLevels.put("auto_harvester",1);p.machineEnabled.add("auto_harvester");
        FarmRules.tickSecond(p,Set.of("wheat"),Set.of("auto_harvester"));
        assertEquals(20,p.farmProgress.get("wheat"));assertEquals(1200,p.farmProgress.get("carrot"));assertTrue(p.farmStock.isEmpty());
        assertEquals(0,FarmRules.harvest(p,1,Set.of("wheat")));assertEquals(32,FarmRules.harvest(p,1,Set.of("carrot")));
    }
    @Test void absentMachinesCannotAccelerateHarvestOrSellAndUnloadedPlotCostsNothing(){
        var p=manual("wheat");p.tokens=10;p.farmStock.put("wheat",12L);for(String id:FarmRules.MACHINES){p.machineLevels.put(id,1);p.machineEnabled.add(id);}
        int clock=p.machineClock;FarmRules.tickSecond(p,Set.of(),Set.of());assertEquals(clock,p.machineClock);assertEquals(10,p.tokens);
        FarmRules.tickSecond(p,Set.of("wheat"),Set.of());assertEquals(20,p.farmProgress.get("wheat"));assertEquals(100000,p.money);assertEquals(12,p.farmStock.get("wheat"));assertEquals(10,p.tokens);
    }
    @Test void poweredMachinesChargeUpkeepAndRespectThroughput(){
        var p=manual("carrot");p.money=0;p.tokens=10;p.farmProgress.put("wheat",1200);p.farmProgress.put("carrot",1200);
        p.machineLevels.put("auto_harvester",1);p.machineLevels.put("sell_chest",1);p.machineEnabled.addAll(p.machineLevels.keySet());
        FarmRules.tickSecond(p);assertEquals(8,p.tokens);assertEquals(132,p.money);assertEquals(1200,p.farmProgress.get("carrot"));assertFalse(p.farmPlanted.contains("wheat"));
        FarmRules.tickSecond(p);assertEquals(6532,p.money);assertEquals(8,p.farmSeeds.get("carrot"));assertTrue(p.farmStock.isEmpty());
    }
    @Test void saleOverflowPreservesProductsAndMatureHarvestOverflowPreservesProgress(){
        var p=manual("wheat");p.money=Balance.MAX_AMOUNT;p.farmStock.put("wheat",1L);assertThrows(IllegalArgumentException.class,()->FarmRules.sell(p));assertEquals(1,p.farmStock.get("wheat"));
        p.farmProgress.put("wheat",1200);p.farmHarvested=Balance.MAX_AMOUNT;assertThrows(IllegalArgumentException.class,()->FarmRules.harvest(p));assertEquals(1200,p.farmProgress.get("wheat"));
    }
    @Test void manualPlantingAndHarvestReserveSeedsOnce(){
        var p=new PlayerProfile();p.money=300;p.rank=3;p.highestRank=Math.max(p.highestRank,3);assertTrue(FarmRules.upgradeFarm(p,"potato"));assertEquals(0,p.money);
        for(int i=0;i<61;i++)FarmRules.tickSecond(p);assertEquals(0,FarmRules.harvest(p));assertTrue(FarmRules.plant(p,"potato"));assertFalse(FarmRules.plant(p,"potato"));assertEquals(0,p.farmSeeds.get("potato"));
        for(int i=0;i<59;i++)FarmRules.tickSecond(p);assertEquals(0,FarmRules.harvest(p));FarmRules.tickSecond(p);assertEquals(16,FarmRules.harvest(p));assertEquals(8,p.farmSeeds.get("potato"));assertEquals(0,FarmRules.harvest(p));assertEquals(160,FarmRules.sell(p));assertEquals(8,p.farmSeeds.get("potato"));
    }
    @Test void machineWithoutTokensStopsAndDoesNotHarvest(){
        var p=manual("wheat");p.plotLevel=2;p.farmLevels.put("wheat",3);p.manualFarmHarvests=8;
        assertTrue(FarmRules.machine(p,"auto_harvester"));for(int i=0;i<61;i++)FarmRules.tickSecond(p);
        assertTrue(p.farmStock.isEmpty());assertFalse(p.machinesPowered);assertEquals(1200,p.farmProgress.get("wheat"));assertEquals("Not enough Tokens",p.machineStates.get("auto_harvester"));
    }
    @Test void slotAndUnlockTransactionsValidateBeforeSpending(){
        var p=new PlayerProfile();p.money=10000;p.rank=8;p.highestRank=Math.max(p.highestRank,8);p.highestRank=8;
        assertTrue(FarmRules.upgradeFarm(p,"wheat"));assertTrue(FarmRules.upgradeFarm(p,"wheat"));assertTrue(FarmRules.upgradeFarm(p,"carrot"));assertTrue(FarmRules.upgradeFarm(p,"potato"));assertFalse(FarmRules.upgradeFarm(p,"pumpkin"));assertEquals(1200,p.money);
        assertFalse(FarmRules.upgradePlot(p));assertEquals(1,p.plotLevel);assertEquals(1200,p.money);
    }
    @Test void prestigePreservesFarmStructuresAndProduction(){
        var p=manual("potato");p.rank=17;p.highestRank=Math.max(p.highestRank,17);p.highestRank=17;p.plotLevel=3;p.farmProgress.put("potato",500);assertTrue(Economy.prestige(p));assertEquals(3,p.plotLevel);assertEquals(1,p.farmLevels.get("potato"));assertEquals(500,p.farmProgress.get("potato"));assertTrue(p.farmPlanted.contains("potato"));assertFalse(CropEconomy.unlocked(p,"potato"));
    }
}
