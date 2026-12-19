package br.com.prisonrankup.spawner;

import br.com.prisonrankup.core.*;
import java.util.*;

/** Save-owned drops are only withdrawn or sold by an explicit player action. */
public final class SpawnerStorage {
    private SpawnerStorage() {}
    public static long price(String item) {
        return SpawnerCatalog.ALL.stream().filter(t -> t.drop().equals(item)).findFirst()
            .orElseThrow(() -> new IllegalArgumentException("Unknown stored drop.")).dropPrice();
    }
    public static long amount(PlayerProfile p, String item) { price(item); return p.storedSpawnerDrops.getOrDefault(item, 0L); }
    public static long afterDeposit(PlayerProfile p, String item, long count) { return Balance.add(amount(p,item),count,"Stored spawner drops"); }
    public static void deposit(PlayerProfile p, String item, long count) { if(count>0)p.storedSpawnerDrops.put(item,afterDeposit(p,item,count)); }
    public static long saleValue(PlayerProfile p, String item) { return Balance.earningsValue(p,Balance.multiply(amount(p,item),price(item),"Stored drop sale")); }
    public static long sell(PlayerProfile p, String item) {
        long value=saleValue(p,item);Economy.reward(p,value,0,0);p.storedSpawnerDrops.remove(item);return value;
    }
    public static long sellPlaced(PlayerProfile p,SpawnerCatalog.Placed placed){
        long value=Balance.earningsValue(p,Balance.multiply(placed.stock,SpawnerCatalog.get(placed.type).dropPrice(),"Spawner sale"));
        Economy.reward(p,value,0,0);placed.stock=0;return value;
    }
    /** Old queues have no origin tags. Matching mob drops remain available here, never deleted. */
    public static boolean migrate(PlayerProfile p) {
        if(p.spawnerStorageRevision>=1)return false;
        var migrated=new LinkedHashMap<>(p.storedSpawnerDrops);
        for(var type:SpawnerCatalog.ALL){int pending=p.pendingItems.getOrDefault(type.drop(),0);if(pending>0)migrated.put(type.drop(),Balance.add(migrated.getOrDefault(type.drop(),0L),pending,"Legacy spawner drops"));}
        p.storedSpawnerDrops=migrated;
        for(var type:SpawnerCatalog.ALL)p.pendingItems.remove(type.drop());
        p.spawnerStorageRevision=1;return true;
    }
}
