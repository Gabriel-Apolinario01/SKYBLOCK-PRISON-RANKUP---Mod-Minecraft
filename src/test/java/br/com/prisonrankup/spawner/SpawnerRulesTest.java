package br.com.prisonrankup.spawner;
import br.com.prisonrankup.core.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class SpawnerRulesTest {
    @Test void stackConsumesOwnedItemsAndProductionIsBounded(){var p=new PlayerProfile();p.spawnerItems.put("goblin",5);for(int i=0;i<5;i++)SpawnerRules.stack(p,"goblin");assertEquals(0,p.spawnerItems.get("goblin"));assertThrows(IllegalArgumentException.class,()->SpawnerRules.stack(p,"goblin"));for(int i=0;i<60;i++)SpawnerRules.tickSecond(p);assertEquals(20,p.spawnerStock.get("goblin"));assertEquals(60,SpawnerRules.sell(p));assertEquals(0,SpawnerRules.sell(p));}
    @Test void removeAndReinstallNeverDuplicatesStackOrDrops(){var p=new PlayerProfile();p.spawnerItems.put("goblin",1);SpawnerRules.stack(p,"goblin");SpawnerRules.remove(p,"goblin");assertEquals(1,p.spawnerItems.get("goblin"));assertThrows(IllegalArgumentException.class,()->SpawnerRules.remove(p,"goblin"));SpawnerRules.stack(p,"goblin");assertEquals(1,p.spawnerStacks.get("goblin"));}
    @Test void maxStackAndUpgradeRequirementsPreserveResources(){var p=new PlayerProfile();p.spawnerStacks.put("goblin",100);p.spawnerItems.put("goblin",1);p.spawnerLevels.put("goblin",1);p.money=1000;assertThrows(IllegalArgumentException.class,()->SpawnerRules.stack(p,"goblin"));assertEquals(1,p.spawnerItems.get("goblin"));assertThrows(IllegalArgumentException.class,()->SpawnerRules.upgrade(p,"goblin"));assertEquals(1000,p.money);p.bossEssence=1;SpawnerRules.upgrade(p,"goblin");assertEquals(2,p.spawnerLevels.get("goblin"));assertEquals(0,p.money);}
}
