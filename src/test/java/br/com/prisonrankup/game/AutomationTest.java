package br.com.prisonrankup.game;

import br.com.prisonrankup.core.*;
import br.com.prisonrankup.collection.CollectionRules;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AutomationTest {
    @Test void purchaseRequiresHistoricalRankAndChargesExactlyOnce() {
        var p=new PlayerProfile();p.money=10000;
        assertThrows(IllegalArgumentException.class,()->AutomationService.buy(p,"auto_sell"));
        assertEquals(10000,p.money);p.highestRank=3;
        AutomationService.buy(p,"auto_sell");assertEquals(0,p.money);assertTrue(AutomationService.enabled(p,"auto_sell"));
        p.money=10000;
        assertThrows(IllegalArgumentException.class,()->AutomationService.buy(p,"auto_sell"));assertEquals(10000,p.money);
        p.enabledAutomation.clear();assertFalse(AutomationService.enabled(p,"auto_sell"));
    }
    @Test void miningNeverAddsDurabilityOrWear() {
        var normal=new PlayerProfile();normal.backpackTier=2;
        var protectedTool=new PlayerProfile();protectedTool.backpackTier=2;protectedTool.pickaxeTier=9;
        for(int i=0;i<100;i++) {Economy.mine(normal,0,"minecraft:stone",5);Economy.mine(protectedTool,0,"minecraft:stone",5);}
        assertEquals(0,normal.pickaxeWear);assertEquals(0,protectedTool.pickaxeWear);
        assertEquals(normal.pickaxeXp,protectedTool.pickaxeXp);
    }
    @Test void malformedAutomationCannotBeLoadedAsOwnedUpgrade() {
        var p=new PlayerProfile();p.enabledAutomation.add("auto_mine");
        assertThrows(IllegalArgumentException.class,p::validate);
        p.enabledAutomation.clear();p.autoCursor=-1;assertThrows(IllegalArgumentException.class,p::validate);
        p.autoCursor=0;p.pickaxeWear=1001;assertThrows(IllegalArgumentException.class,p::validate);
    }
    @Test void cosmeticRequiresOwnershipAndQuestProgressSurvivesFusion() {
        var p=new PlayerProfile();
        assertThrows(IllegalArgumentException.class,()->CollectionRules.cosmetic(p,"aura_5"));
        p.cosmetics.add("aura_0");CollectionRules.cosmetic(p,"aura_0");assertEquals("aura_0",p.activeCosmetic);
        p.money=900000;p.tokens=500;p.rank=5;p.highestRank=5;
        for(int i=0;i<3;i++){p.pets.add(new br.com.prisonrankup.collection.PetData("money",0));p.petsObtained++;}
        CollectionRules.fuse(p,p.pets.get(0).id);
        assertEquals(1,p.pets.size());assertEquals(4,Quests.progress(p,"pet_collector"));
        p.explored.addAll(java.util.List.of("hub","mine_0","mine_1","plot","farm","arena"));
        assertEquals(5,Quests.progress(p,"explorer"));
    }
}
