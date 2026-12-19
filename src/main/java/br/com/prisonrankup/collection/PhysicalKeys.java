package br.com.prisonrankup.collection;

import br.com.prisonrankup.PrisonRankup;
import br.com.prisonrankup.core.PlayerProfile;
import br.com.prisonrankup.data.PrisonData;
import br.com.prisonrankup.game.*;
import java.util.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.*;
import net.neoforged.neoforge.registries.*;

public final class PhysicalKeys {
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(PrisonRankup.MODID);
    private static final Map<String,java.util.function.Supplier<Item>> KEYS=new LinkedHashMap<>();
    static{for(String id:DeepCrates.IDS){KEYS.put(id,ITEMS.registerItem(id+"_key",props->new Item(props.rarity(id.equals("common")?Rarity.COMMON:id.equals("epic")?Rarity.RARE:Rarity.EPIC).fireResistant())));ITEMS.registerItem(id+"_crate_icon",props->new Item(props.stacksTo(1)));}}
    public static void register(net.neoforged.bus.api.IEventBus bus){ITEMS.register(bus);}
    public static String icon(String id){return "prisonrankup:"+DeepCrates.canonical(id)+"_key";}
    public static final class Receipt {public String type;public int remaining;public Receipt(String type,int n){this.type=type;remaining=n;}}
    private static Receipt receipt(PlayerProfile p,ServerPlayer player,ItemStack stack,String id){
        if(!stack.is(KEYS.get(id).get())||!br.com.prisonrankup.compat.ItemData.has(stack)||!br.com.prisonrankup.compat.ItemData.read(stack).read("DeepKeyOwner",net.minecraft.core.UUIDUtil.CODEC).isPresent()||!br.com.prisonrankup.compat.ItemData.read(stack).read("DeepKeyOwner",net.minecraft.core.UUIDUtil.CODEC).orElseThrow().equals(player.getUUID()))return null;
        var r=p.keyReceipts.get(br.com.prisonrankup.compat.ItemData.read(stack).getStringOr("DeepKeyReceipt",""));return r!=null&&r.type.equals(id)&&r.remaining>0?r:null;
    }
    public static boolean isKey(ItemStack stack){return KEYS.values().stream().anyMatch(k->stack.is(k.get()));}
    private static String pool(ServerPlayer player,String id){return UUID.nameUUIDFromBytes(("sky-prison:keys:"+player.getUUID()+":"+id).getBytes(java.nio.charset.StandardCharsets.UTF_8)).toString();}
    private static ItemStack item(ServerPlayer player,String id,int n){
        var stack=new ItemStack(KEYS.get(id).get(),n);br.com.prisonrankup.compat.ItemData.mutable(stack).store("DeepKeyOwner",net.minecraft.core.UUIDUtil.CODEC,player.getUUID());
        br.com.prisonrankup.compat.ItemData.mutable(stack).putString("DeepKeyReceipt",pool(player,id));stack.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,Component.literal(DeepCrates.name(id)+" Key"));return stack;
    }
    /** Stable owner/type receipt permits normal stacks while the save still prevents copied-key rewards. */
    public static void normalize(ServerPlayer player){
        if(!player.isAlive()||player.isRemoved())return;
        var data=PrisonData.get(player.level());var p=data.profile(player);boolean changed=false;
        for(int i=0;i<36;i++){
            if(i==8)continue;var stack=player.getInventory().getItem(i);
            for(String id:DeepCrates.IDS){
                var old=receipt(p,player,stack,id);if(old==null)continue;
                String oldId=br.com.prisonrankup.compat.ItemData.read(stack).getStringOr("DeepKeyReceipt",""),poolId=pool(player,id);if(oldId.equals(poolId))break;
                int n=Math.min(stack.getCount(),old.remaining);var current=p.keyReceipts.get(poolId);int total=Math.addExact(current==null?0:current.remaining,n);
                old.remaining-=n;if(old.remaining==0)p.keyReceipts.remove(oldId);p.keyReceipts.put(poolId,new Receipt(id,total));
                player.getInventory().setItem(i,item(player,id,n));changed=true;break;
            }
        }
        // Coalesce old one-key rewards after migration; pending/chest keys migrate when returned to inventory.
        for(int i=0;i<36;i++)if(i!=8){var a=player.getInventory().getItem(i);if(!isKey(a))continue;
            for(int j=i+1;j<36&&a.getCount()<a.getMaxStackSize();j++)if(j!=8){var b=player.getInventory().getItem(j);if(!b.isEmpty()&&ItemStack.isSameItemSameComponents(a,b)){int n=Math.min(b.getCount(),a.getMaxStackSize()-a.getCount());a.grow(n);b.shrink(n);changed|=n>0;}}
        }
        if(changed){data.setDirty();player.getInventory().setChanged();player.containerMenu.broadcastChanges();}
    }
    public static int available(ServerPlayer player,String requested){String id=DeepCrates.canonical(requested);var p=PrisonData.get(player.level()).profile(player);var counted=new HashMap<String,Integer>();int n=0;
        for(var stack:player.getInventory().getNonEquipmentItems()){var r=receipt(p,player,stack,id);if(r==null)continue;String key=br.com.prisonrankup.compat.ItemData.read(stack).getStringOr("DeepKeyReceipt","");int used=counted.getOrDefault(key,0),add=Math.max(0,Math.min(stack.getCount(),r.remaining-used));n+=add;counted.put(key,used+add);}return n;}
    /** Bounded insertion also works in Creative, whose Inventory.add otherwise discards overflow. */
    public static void insert(ServerPlayer player,ItemStack stack){
        for(int pass=0;pass<2&&!stack.isEmpty();pass++)for(int slot=0;slot<36&&!stack.isEmpty();slot++){
            if(slot==8)continue;var current=player.getInventory().getItem(slot);
            if(pass==0&&!current.isEmpty()&&ItemStack.isSameItemSameComponents(current,stack)){int n=Math.min(stack.getCount(),current.getMaxStackSize()-current.getCount());if(n>0){current.grow(n);stack.shrink(n);}}
            if(pass==1&&current.isEmpty()){int n=Math.min(stack.getCount(),stack.getMaxStackSize());player.getInventory().setItem(slot,stack.copyWithCount(n));stack.shrink(n);}
        }
        player.getInventory().setChanged();
    }
    public static void materialize(ServerPlayer player){
        if(!player.isAlive()||player.isRemoved())return;
        normalize(player);var data=PrisonData.get(player.level());var p=data.profile(player);int budget=4;
        for(var entry:p.keys.entrySet()){
            if(entry.getValue()<=0||budget--<=0)continue;
            String id=DeepCrates.canonical(entry.getKey()),key=pool(player,id);int n=Math.min(64,entry.getValue());var old=p.keyReceipts.get(key);
            if(old!=null&&old.remaining>Integer.MAX_VALUE-n)continue;
            p.keyReceipts.put(key,new Receipt(id,(old==null?0:old.remaining)+n));MenuStar.queue(p,item(player,id,n));entry.setValue(entry.getValue()-n);data.setDirty();
        }
        MenuStar.deliver(player);normalize(player);
    }
    public static void exchange(ServerPlayer player,String requested){
        String id=DeepCrates.canonical(requested);String next=switch(id){case "common"->"epic";case "epic"->"legendary";default->throw new IllegalArgumentException("Only Basic and Epic Keys can be upgraded.");};
        normalize(player);if(available(player,id)<5)throw new IllegalArgumentException("Requires 5 "+DeepCrates.name(id)+" Keys in your inventory.");
        var data=PrisonData.get(player.level());var p=data.profile(player);int total=Math.addExact(p.keys.getOrDefault(next,0),1),left=5;
        for(var stack:player.getInventory().getNonEquipmentItems()){var r=receipt(p,player,stack,id);if(r==null)continue;int used=Math.min(left,Math.min(stack.getCount(),r.remaining));r.remaining-=used;stack.shrink(used);left-=used;if(left==0)break;}
        p.keyReceipts.entrySet().removeIf(e->e.getValue().remaining==0);p.keys.put(next,total);player.getInventory().setChanged();data.setDirty();materialize(player);
    }
    public static String open(ServerPlayer player,String requested){
        normalize(player);String id=DeepCrates.canonical(requested);var data=PrisonData.get(player.level());var p=data.profile(player);long tick=player.level().getServer().overworld().getGameTime();
        if(tick<p.crateUnlockTick)throw new IllegalArgumentException("Your crate is opening. Wait for the reward.");
        ItemStack key=player.getInventory().getNonEquipmentItems().stream().filter(s->receipt(p,player,s,id)!=null).findFirst().orElseThrow(()->new IllegalArgumentException("You need a "+DeepCrates.name(id)+" Key in your inventory."));
        var copy=PrisonData.JSON.fromJson(PrisonData.JSON.toJson(p),PlayerProfile.class);
        var reward=DeepCrates.roll(id,new Random(player.getRandom().nextLong()));DeepCrates.apply(copy,id,reward);
        String receipt=br.com.prisonrankup.compat.ItemData.read(key).getStringOr("DeepKeyReceipt","");var r=copy.keyReceipts.get(receipt);if(--r.remaining==0)copy.keyReceipts.remove(receipt);
        copy.crateUnlockTick=tick+40;copy.lastCrateReceipt=UUID.randomUUID().toString();
        data.commit(player,p,copy);key.shrink(1);player.getInventory().setChanged();
        // Resolve and save before the client receives the reveal animation. Closing a screen never rolls again.
        player.level().getServer().getPlayerList().saveAll();player.level().getServer().overworld().getDataStorage().saveAndJoin();
        ShopService.deliver(player);return copy.lastLoot;
    }
    public static void mined(ServerPlayer player,int rank){
        var p=PrisonData.get(player.level()).profile(player);int finder=p.enchants.getOrDefault("key_finder",0);
        int bonus=CollectionRules.bonus(p,"luck")+finder*2+Math.min(50,p.prestige*5);int roll=player.getRandom().nextInt(1_000_000);String id=null;
        if(rank>=12&&roll<(12+rank+p.prestige*5)*(100+bonus)/100)id="legendary";
        else if(rank>=3&&roll<(120+rank*20)*(100+bonus)/100)id="epic";
        else if(rank>=2&&roll<1500*(100+bonus)/100)id="boss";
        if(id!=null&&p.keys.getOrDefault(id,0)<Integer.MAX_VALUE){p.keys.merge(id,1,Integer::sum);GameActions.tell(player,"Found a "+DeepCrates.name(id)+" Key!");player.level().playSound(null,player.blockPosition(),net.minecraft.sounds.SoundEvents.NOTE_BLOCK_CHIME.value(),net.minecraft.sounds.SoundSource.PLAYERS,.7F,1.4F);PrisonData.get(player.level()).setDirty();}
    }
}
