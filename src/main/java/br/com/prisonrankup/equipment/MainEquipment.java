package br.com.prisonrankup.equipment;

import br.com.prisonrankup.core.PlayerProfile;
import br.com.prisonrankup.data.PrisonData;
import br.com.prisonrankup.game.MenuStar;
import java.util.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/** Keeps legacy progress in the save while consolidating the best legitimate form into one main sword. */
public final class MainEquipment {
    public static SwordData consolidate(PlayerProfile profile){return br.com.prisonrankup.core.EquipmentProgress.consolidate(profile);}
    public static boolean active(ServerPlayer player,ItemStack stack){
        var p=PrisonData.get(player.level()).profile(player);var tag=br.com.prisonrankup.compat.ItemData.read(stack);
        return tag!=null&&tag.getBooleanOr("DeepMainSword",false)&&tag.read("PrisonOwner",net.minecraft.core.UUIDUtil.CODEC).isPresent()&&tag.read("PrisonOwner",net.minecraft.core.UUIDUtil.CODEC).orElseThrow().equals(player.getUUID())
            &&tag.getStringOr("PrisonSword","").equals(p.mainSwordId)&&tag.getStringOr("DeepSwordSerial","").equals(p.mainSwordSerial);
    }
    public static void reconcile(ServerPlayer player){
        if(!player.isAlive()||player.isRemoved())return;
        var data=PrisonData.get(player.level());var p=data.profile(player);if(!p.initialized)return;
        boolean changed=p.equipmentRevision==0;
        ItemStack cursor=player.containerMenu.getCarried();
        ItemStack keeper=active(player,cursor)?cursor:null;
        var pick=br.com.prisonrankup.game.PrisonItems.PICKAXE.get();
        boolean foundPick=br.com.prisonrankup.game.PrisonItems.valid(player,cursor);
        for(int i=0;i<player.getInventory().getContainerSize();i++){
            var item=player.getInventory().getItem(i);if(!item.is(pick))continue;
            if(br.com.prisonrankup.game.PrisonItems.valid(player,item)&&!foundPick){foundPick=true;continue;}
            if(br.com.prisonrankup.compat.ItemData.has(item)&&br.com.prisonrankup.compat.ItemData.read(item).getStringOr("PrisonOwner","").equals(player.getUUID().toString())){p.archivedEquipment.add(br.com.prisonrankup.compat.ItemStacks.save(item));player.getInventory().setItem(i,ItemStack.EMPTY);changed=true;}
        }
        if(!foundPick&&p.pendingStacks.stream().noneMatch(s->s.contains("PrisonTool")&&s.contains(p.pickaxeId))){
            p.pickaxeId=UUID.randomUUID().toString();var item=new ItemStack(pick);br.com.prisonrankup.compat.ItemData.mutable(item).putString("PrisonOwner",player.getUUID().toString());br.com.prisonrankup.compat.ItemData.mutable(item).putString("PrisonTool",p.pickaxeId);
            br.com.prisonrankup.game.PrisonItems.update(item,p);MenuStar.queue(p,item);changed=true;
        }
        for(int i=0;i<player.getInventory().getContainerSize();i++){
            var stack=player.getInventory().getItem(i);int tier=EquipmentItems.tier(stack);if(tier<0)continue;
            if(active(player,stack)&&keeper==null){keeper=stack;continue;}
            var tag=br.com.prisonrankup.compat.ItemData.mutable(stack);
            if(!tag.getBooleanOr("DeepMainSword",false)&&!tag.contains("PrisonSword")){
                var old=new SwordData();old.tier=tier;p.swords.put(old.id,old);tag.putString("PrisonSword",old.id);tag.store("PrisonOwner",net.minecraft.core.UUIDUtil.CODEC,player.getUUID());
            }
            // Never appropriate another player's legitimate equipment.
            if(tag.read("PrisonOwner",net.minecraft.core.UUIDUtil.CODEC).isPresent()&&!tag.read("PrisonOwner",net.minecraft.core.UUIDUtil.CODEC).orElseThrow().equals(player.getUUID()))continue;
            String archived=br.com.prisonrankup.compat.ItemStacks.save(stack);
            if(!p.archivedEquipment.contains(archived))p.archivedEquipment.add(archived);
            player.getInventory().setItem(i,ItemStack.EMPTY);changed=true;
        }
        var main=consolidate(p);
        if(keeper!=null){EquipmentItems.update(keeper,main);}
        else if(p.pendingStacks.stream().noneMatch(s->s.contains("DeepMainSword")&&s.contains(p.mainSwordSerial))){
            p.mainSwordSerial=UUID.randomUUID().toString();var item=new ItemStack(EquipmentItems.swordItem(0));
            br.com.prisonrankup.compat.ItemData.mutable(item).putBoolean("DeepMainSword",true);br.com.prisonrankup.compat.ItemData.mutable(item).putString("PrisonSword",main.id);
            br.com.prisonrankup.compat.ItemData.mutable(item).store("PrisonOwner",net.minecraft.core.UUIDUtil.CODEC,player.getUUID());br.com.prisonrankup.compat.ItemData.mutable(item).putString("DeepSwordSerial",p.mainSwordSerial);
            EquipmentItems.update(item,main);MenuStar.queue(p,item);changed=true;
        }
        if(changed)data.setDirty();MenuStar.deliver(player);
    }
}
