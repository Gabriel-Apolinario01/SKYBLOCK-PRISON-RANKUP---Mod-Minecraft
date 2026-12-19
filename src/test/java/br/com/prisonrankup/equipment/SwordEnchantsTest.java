package br.com.prisonrankup.equipment;
import br.com.prisonrankup.core.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SwordEnchantsTest {
    @Test void purchaseIsAtomicAndBelongsToOnlyOneSword(){
        var p=new PlayerProfile();p.tokens=59;var a=new SwordData();var b=new SwordData();
        assertThrows(IllegalArgumentException.class,()->SwordEnchants.upgrade(p,a,"sharpness"));assertEquals(59,p.tokens);assertTrue(a.enchants.isEmpty());
        p.tokens=60;SwordEnchants.upgrade(p,a,"sharpness");assertEquals(0,p.tokens);assertEquals(2.04F,SwordEnchants.damage(a),.001);assertEquals(2F,SwordEnchants.damage(b));
        p.tokens=100;assertThrows(IllegalArgumentException.class,()->SwordEnchants.upgrade(p,a,"guard"));assertEquals(100,p.tokens);
    }
    @Test void xpAndGuardHaveActualSmallBonusesAndSurvivePrestige(){
        var p=new PlayerProfile();var a=new SwordData();a.enchants.put("combat_wisdom",1);a.enchants.put("guard",10);
        for(int i=0;i<100;i++)EquipmentRules.gainSwordXp(p,a,1);assertEquals(101,a.xp);assertEquals(9,SwordEnchants.incoming(a,10),.001);
        a.tier=10;a.xp=50000;p.gems=25;EquipmentRules.prestigeSword(p,a);assertEquals(0,a.xp);assertEquals(1,a.prestige);assertEquals(10,a.enchants.get("guard"));
    }
    @Test void invalidSavedEnchantLevelIsRejected(){var a=new SwordData();a.enchants.put("guard",16);assertThrows(IllegalArgumentException.class,a::validate);}
}
