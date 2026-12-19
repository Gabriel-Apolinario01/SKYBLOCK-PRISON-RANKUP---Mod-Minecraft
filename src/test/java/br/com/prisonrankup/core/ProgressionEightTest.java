package br.com.prisonrankup.core;

import br.com.prisonrankup.spawner.*;
import br.com.prisonrankup.equipment.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ProgressionEightTest {
    @Test void questClaimsAdvanceExactlyOneStageAndSurviveRebirth(){
        var p=new PlayerProfile();var first=QuestChains.next(p,"rank");assertEquals("Reach Rank B",first.title());
        assertFalse(QuestChains.claim(p,first.id()));p.rank=2;p.highestRank=2;assertTrue(QuestChains.claim(p,first.id()));
        long money=p.money;assertFalse(QuestChains.claim(p,first.id()));assertEquals(money,p.money);
        var second=QuestChains.next(p,"rank");assertEquals("Reach Rank C",second.title());assertTrue(QuestChains.claim(p,second.id()));
        assertEquals("Reach Rank D",QuestChains.next(p,"rank").title());p.money=5000;Rebirth.apply(p);assertTrue(p.claimedQuests.contains(first.id()));assertEquals(2,QuestChains.progress(p,"rank"));
    }
    @Test void miningStagesCannotBeClaimedOutOfOrderAndAwardKeys(){
        var p=new PlayerProfile();p.blocksMined=5000;assertFalse(QuestChains.claim(p,"chain_mining_1"));
        for(int i=0;i<3;i++)assertTrue(QuestChains.claim(p,"chain_mining_"+i));assertEquals(1,p.keys.get("basic"));
        assertEquals(15000,QuestChains.next(p,"mining").target());assertFalse(QuestChains.claim(p,"chain_mining_3"));
    }
    @Test void toolMigrationPreservesFinalFormsAndIsIdempotent(){
        var p=new PlayerProfile();p.pickaxeTier=9;p.hoeTier=9;p.hoePrestige=1;var sword=new SwordData();sword.tier=9;sword.enchants.put("sharpness",2);p.swords.put(sword.id,sword);
        ToolProgression.migrate(p);assertEquals(17,p.pickaxeTier);assertEquals(17,p.hoeTier);assertEquals(17,sword.tier);assertEquals(100,p.highestHoeLevel);assertEquals(2,sword.enchants.get("sharpness"));
        ToolProgression.migrate(p);p.validate();assertEquals(17,p.pickaxeTier);
        assertEquals(18,EquipmentRules.PICKAXES.size());assertEquals(18,EquipmentRules.SWORDS.length);
        for(int i=0;i<18;i++)assertEquals(i,EquipmentRules.PICKAXES.get(i).rank());
    }
    @Test void fractionalProductionAndDisabledStateDoNotLoseOrInventDrops(){
        var p=new PlayerProfile();var s=new SpawnerCatalog.Placed("cow",1,0);var t=SpawnerCatalog.get("cow");
        for(int i=0;i<1000;i++)SpawnerCatalog.produce(p,s);
        assertEquals(t.milliRate(),s.stock);assertEquals(s.stock,p.spawnerProduced);
        s.enabled=false;long stock=s.stock,remainder=s.remainder;for(int i=0;i<100;i++)SpawnerCatalog.produce(p,s);assertEquals(stock,s.stock);assertEquals(remainder,s.remainder);
        s.enabled=true;s.stock=SpawnerCatalog.MAX_STOCK;SpawnerCatalog.produce(p,s);assertEquals(SpawnerCatalog.MAX_STOCK,s.stock);
    }
    @Test void spawnerPricesTypesCapsAndProductionScaleAreBounded(){
        assertEquals(20,SpawnerCatalog.ALL.size());assertEquals(200000,SpawnerCatalog.get("cow").autoSellCost());assertEquals(800000,SpawnerCatalog.get("pig").autoSellCost());assertEquals(2000000,SpawnerCatalog.get("chicken").autoSellCost());assertEquals(17,SpawnerCatalog.get("iron_golem").rank());
        for(var t:SpawnerCatalog.ALL){long single=SpawnerCatalog.rate(t,1),large=SpawnerCatalog.rate(t,9999);assertTrue(large>single&&large<single*9999);double seconds=t.cost()/(single/1000D*t.dropPrice());assertTrue(seconds>=7200&&seconds<25000);}
        assertThrows(IllegalArgumentException.class,()->new SpawnerCatalog.Bundle("cow",10000));
        assertThrows(IllegalArgumentException.class,()->new SpawnerCatalog.Placed("cow",0,0));
    }
    @Test void newEconomyGetsGraduallyHarderUsingActualMineComposition(){
        var c=new Balance.Config();long[] naturalBlocks={250,500,800,1200,1800,2600,3600,5000,7000,9500,12500,16000,20000,25000,30000,36000,43000};
        assertEquals(300,ResourcePrices.value("minecraft:coal_block",0));
        double previous=0;for(int rank=0;rank<17;rank++){double blocks=(double)c.rankCosts[rank]/c.mineValues[rank];assertEquals(naturalBlocks[rank],blocks,1);assertTrue(blocks>previous);previous=blocks;}
        assertEquals(5500,Balance.rankCost(0,1));assertEquals(6500,Balance.rankCost(0,3));assertEquals(7750,Balance.rankCost(0,4));
    }
}
