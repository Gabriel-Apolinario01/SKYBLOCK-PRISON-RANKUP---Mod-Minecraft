package br.com.prisonrankup.spawner;

import br.com.prisonrankup.data.PrisonData;
import br.com.prisonrankup.game.GameActions;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.registries.BuiltInRegistries;

public final class SpawnerStorageMenu {
    private SpawnerStorageMenu() {}
    public static ItemStack drop(String item,int count){
        var stack=new ItemStack(BuiltInRegistries.ITEM.getValue(br.com.prisonrankup.compat.Ids.of(item)),count);
        br.com.prisonrankup.compat.ItemData.mutable(stack).putBoolean("SkySpawnerDrop",true);return stack;
    }
    public static boolean earnedDrop(ItemStack stack){return !stack.isEmpty()&&br.com.prisonrankup.compat.ItemData.has(stack)&&br.com.prisonrankup.compat.ItemData.read(stack).getBooleanOr("SkySpawnerDrop",false)&&SpawnerCatalog.ALL.stream().anyMatch(t->t.drop().equals(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString()));}
    /** Fill only real free capacity, including in Creative; never discard or queue overflow. */
    public static int insert(ServerPlayer player,String item,long limit) {
        var stack=drop(item,1);
        int given=0,max=stack.getMaxStackSize();var inventory=player.getInventory();
        for(int pass=0;pass<2;pass++)for(int slot=0;slot<36&&given<limit;slot++){
            if(slot==8)continue;var existing=inventory.getItem(slot);
            if(pass==0&&(!ItemStack.isSameItemSameComponents(existing,stack)||existing.isEmpty()))continue;
            if(pass==1&&!existing.isEmpty())continue;
            int n=(int)Math.min(limit-given,max-(existing.isEmpty()?0:existing.getCount()));if(n<=0)continue;
            if(existing.isEmpty())inventory.setItem(slot,stack.copyWithCount(n));else existing.grow(n);given+=n;
        }
        inventory.setChanged();player.containerMenu.broadcastChanges();return given;
    }
    public static void withdraw(ServerPlayer player,String mob,boolean stackOnly) {
        var data=PrisonData.get(player.level());var p=data.profile(player);String item=SpawnerCatalog.get(mob).drop();
        long stored=SpawnerStorage.amount(p,item);int given=insert(player,item,Math.min(stored,stackOnly?64:2304));
        if(given>0){if(stored==given)p.storedSpawnerDrops.remove(item);else p.storedSpawnerDrops.put(item,stored-given);data.setDirty();}
        GameActions.tell(player,given==0?"No drops withdrawn. Check stored drops and inventory space.":"Withdrew "+given+" drops. The rest stays in Drop Storage.");
    }
}
