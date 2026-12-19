package br.com.prisonrankup.core;

import br.com.prisonrankup.equipment.RankGear;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

final class RankSixTest {
    @Test void legacyProgressRemainsRecoverableAndMigrationRunsOnce(){
        var p=new PlayerProfile();p.rank=22;p.highestRank=25;p.money=80000;p.tokens=321;p.pickaxeXp=9876;
        Ranks.migrate(p);assertEquals(17,p.rank);assertEquals(17,p.highestRank);assertEquals(22,p.legacyRank);assertEquals(25,p.legacyHighestRank);
        assertEquals(80000,p.money);assertEquals(321,p.tokens);assertEquals(9876,p.pickaxeXp);
        p.rank=0;Ranks.migrate(p);assertEquals(0,p.rank);assertEquals(25,p.legacyHighestRank);
    }
    @Test void finalRankAndEveryMerchantOfferAreBounded(){
        assertEquals("R",Balance.rankName(17));assertThrows(IllegalArgumentException.class,()->Balance.rankName(18));
        assertEquals(0,Balance.rankCost(17,0));assertEquals(18,RankGear.OFFERS.size());
        long armor=0,bow=0;
        for(var offer:RankGear.OFFERS){assertTrue(offer.armorPrice()>armor);assertTrue(offer.bowPrice()>bow);armor=offer.armorPrice();bow=offer.bowPrice();}
    }
    @Test void rankUnlockDoesNotGrantEquipmentForFree(){
        var p=new PlayerProfile();p.rank=17;assertFalse(RankGear.canBuy(p,17,true));p.money=Long.MAX_VALUE;assertTrue(RankGear.canBuy(p,17,true));
        p.rank=0;assertFalse(RankGear.canBuy(p,1,false));assertTrue(RankGear.canBuy(p,0,false));
    }
}
