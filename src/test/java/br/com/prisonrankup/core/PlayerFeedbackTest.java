package br.com.prisonrankup.core;

import br.com.prisonrankup.spawner.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PlayerFeedbackTest {
    @Test void oldDeliveryQueueIsPreservedWithoutAutoDeliveryAndMigrationIsIdempotent(){
        var p=new PlayerProfile();p.pendingItems.put("minecraft:beef",2000000);p.pendingItems.put("minecraft:bone",300);p.pendingItems.put("minecraft:diamond",16);
        SpawnerStorage.deposit(p,"minecraft:beef",42);assertTrue(SpawnerStorage.migrate(p));
        assertEquals(2000042,SpawnerStorage.amount(p,"minecraft:beef"));assertEquals(300,SpawnerStorage.amount(p,"minecraft:bone"));assertEquals(16,p.pendingItems.get("minecraft:diamond"));assertFalse(p.pendingItems.containsKey("minecraft:beef"));
        p.pendingItems.put("minecraft:beef",8);assertFalse(SpawnerStorage.migrate(p));assertEquals(8,p.pendingItems.get("minecraft:beef"));
        p.validate();assertEquals(1,p.spawnerStorageRevision);
    }
    @Test void storedSalesAreExactAndOverflowNeverConsumesDrops(){
        var p=new PlayerProfile();SpawnerStorage.deposit(p,"minecraft:beef",12345);p.money=Balance.MAX_AMOUNT;
        assertThrows(IllegalArgumentException.class,()->SpawnerStorage.sell(p,"minecraft:beef"));assertEquals(12345,SpawnerStorage.amount(p,"minecraft:beef"));
        p.money=0;assertEquals(98760,SpawnerStorage.sell(p,"minecraft:beef"));assertEquals(98760,p.money);assertEquals(0,SpawnerStorage.sell(p,"minecraft:beef"));assertEquals(98760,p.money);
    }
    @Test void splittingSameMobCannotIncreasePassiveIncome(){
        for(var t:SpawnerCatalog.ALL){
            var p=new PlayerProfile();for(int i=0;i<64;i++)p.placedSpawners.put(java.util.UUID.randomUUID().toString(),new SpawnerCatalog.Placed(t.id(),1,i));
            long split=p.placedSpawners.values().stream().mapToLong(s->SpawnerCatalog.effectiveRate(p,s)).sum(),merged=SpawnerCatalog.rate(t,64);
            assertTrue(split<=merged&&merged-split<64,"Split payout must not exceed pooled production: "+t.id());
            var one=p.placedSpawners.values().iterator().next();one.enabled=false;assertEquals(0,SpawnerCatalog.effectiveRate(p,one));
            assertTrue(p.placedSpawners.values().stream().mapToLong(s->SpawnerCatalog.effectiveRate(p,s)).sum()<=SpawnerCatalog.rate(t,63));
        }
    }
    @Test void spawnersSupportActiveIncomeAndFutureProductionDoesNotDeleteStock(){
        for(var t:SpawnerCatalog.ALL){double income=t.milliRate()/1000D*t.dropPrice();assertTrue(income<Balance.mineValue(t.rank())*.5,t.id()+" must remain below half of one base natural block per second");
            double payback=t.cost()/income;assertTrue(payback>=7200&&payback<25000);}
        var p=new PlayerProfile();var s=new SpawnerCatalog.Placed("cow",9999,0);s.stock=123456;s.enabled=false;SpawnerCatalog.produce(p,s);assertEquals(123456,s.stock);
        p.spawnerAutoSell.add("cow");p.spawnerBundles.put(java.util.UUID.randomUUID().toString(),new SpawnerCatalog.Bundle("cow",9999));p.money=5000;SpawnerStorage.deposit(p,"minecraft:beef",500);Rebirth.apply(p);
        assertTrue(p.spawnerAutoSell.contains("cow"));assertEquals(9999,p.spawnerBundles.values().iterator().next().count);assertEquals(500,SpawnerStorage.amount(p,"minecraft:beef"));
    }
    @Test void contractsIgnoreLifetimeHistoryAndUnrelatedEvents(){
        var p=new PlayerProfile();p.rank=4;p.highestRank=4;p.blocksMined=1000000;p.farmHarvested=100000;p.bossKills=999;
        ActiveContracts.accept(p,"mining");var job=p.activeContracts.get("mining");assertEquals(0,job.progress);
        ActiveContracts.record(p,"mining","A");ActiveContracts.record(p,"harvest","wheat");assertEquals(0,job.progress);
        assertThrows(IllegalArgumentException.class,()->ActiveContracts.claim(p,job.receipt));
        for(int i=0;i<job.goal+10;i++)ActiveContracts.record(p,"mining","E");assertEquals(job.goal,job.progress);
        long expected=job.money;ActiveContracts.claim(p,job.receipt);assertEquals(expected,p.money);assertEquals(1,p.contractsCompleted.get("mining"));
        assertThrows(IllegalArgumentException.class,()->ActiveContracts.claim(p,job.receipt));ActiveContracts.accept(p,"mining");assertEquals(0,p.activeContracts.get("mining").progress);
    }
    @Test void contractRewardsStayFixedAndSurviveRebirth(){
        var p=new PlayerProfile();p.rank=10;p.highestRank=10;ActiveContracts.accept(p,"mining");var job=p.activeContracts.get("mining");ActiveContracts.record(p,"mining","K");
        p.money=5000;Rebirth.apply(p);p.validate();var restored=p.activeContracts.get("mining");
        assertEquals(job.receipt,restored.receipt);assertEquals(job.money,restored.money);assertEquals(1,restored.progress);assertEquals("K",restored.target);
        ActiveContracts.record(p,"mining","A");assertEquals(1,restored.progress);
    }
    @Test void eachThirdCompletedContractAddsAKeyAndCannotBeReplayed(){
        var p=new PlayerProfile();for(int i=0;i<3;i++){ActiveContracts.accept(p,"harvest");var j=p.activeContracts.get("harvest");for(int n=0;n<j.goal;n++)ActiveContracts.record(p,"harvest",j.target);ActiveContracts.claim(p,j.receipt);}
        assertEquals(1,p.keys.get("basic"));assertEquals(3,p.contractsCompleted.get("harvest"));assertTrue(p.tokens>0&&p.gems>0);
        ActiveContracts.accept(p,"harvest");var job=p.activeContracts.get("harvest");ActiveContracts.abandon(p,job.receipt);assertEquals(3,p.contractsCompleted.get("harvest"));assertThrows(IllegalArgumentException.class,()->ActiveContracts.claim(p,job.receipt));
    }
    @Test void contractOverflowRetainsTheCompletedReceipt(){
        var p=new PlayerProfile();ActiveContracts.accept(p,"mining");var job=p.activeContracts.get("mining");job.progress=job.goal;p.money=Balance.MAX_AMOUNT;
        assertThrows(IllegalArgumentException.class,()->ActiveContracts.claim(p,job.receipt));assertEquals(job,p.activeContracts.get("mining"));assertTrue(p.contractsCompleted.isEmpty());
    }
    @Test void contractOfferTargetsAreReachableAndNoPlacedProduceLoopsAreRewarded(){
        var p=new PlayerProfile();assertThrows(IllegalArgumentException.class,()->ActiveContracts.offer(p,"boss"));
        for(int rank=0;rank<18;rank++){p.rank=rank;for(int done=0;done<6;done++){p.contractsCompleted.put("harvest",done);var farm=ActiveContracts.offer(p,"harvest");assertTrue(farm.rank<=rank);assertTrue(java.util.Set.of("wheat","potato","beetroot","carrot","nether_wart").contains(farm.target));farm.validate();}
            var mining=ActiveContracts.offer(p,"mining");assertEquals(Balance.rankName(rank),mining.target);if(rank>=2){var boss=ActiveContracts.offer(p,"boss");assertTrue(boss.rank<=rank);}}
    }
    @Test void successfulMiningAdvancesOnlyItsAcceptedMineAndCannotAdvanceOnFailure(){
        var p=new PlayerProfile();ActiveContracts.accept(p,"mining");var job=p.activeContracts.get("mining");
        assertTrue(Economy.mine(p,0,"minecraft:oak_log",20));assertEquals(1,job.progress);
        p.backpackTier=0;p.backpack.clear();p.backpack.put("0:minecraft:oak_log/20",50L);assertFalse(Economy.mine(p,0,"minecraft:oak_log",20));assertEquals(1,job.progress);
    }
    @Test void bossContractOnlyCountsTheNamedEncounterAndFreezesAtCompletion(){
        var p=new PlayerProfile();p.rank=6;p.highestRank=6;ActiveContracts.accept(p,"boss");var job=p.activeContracts.get("boss");
        ActiveContracts.record(p,"boss","goblin");assertEquals(0,job.progress);ActiveContracts.record(p,"boss",job.target);ActiveContracts.record(p,"boss",job.target);assertEquals(1,job.progress);
        ActiveContracts.claim(p,job.receipt);assertEquals(1,p.contractsCompleted.get("boss"));
    }
    @Test void oldConfigsGainSafeProductionDefaultsWithoutChangingCustomRankPrices(){
        var config=new Balance.Config();config.economyRevision=8;config.rankCosts[0]=5300;config.validate();Balance.install(config);
        try{assertEquals(7200,Balance.spawnerPaybackSeconds(0));assertEquals(.65,Balance.spawnerStackExponent());assertEquals(5300,Balance.rankCost(0,0));assertEquals(8,Balance.configuration().economyRevision);}finally{Balance.install(new Balance.Config());}
    }
}
