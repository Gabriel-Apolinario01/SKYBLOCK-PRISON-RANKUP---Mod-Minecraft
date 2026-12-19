package br.com.prisonrankup.spawner;

import br.com.prisonrankup.core.*;
import br.com.prisonrankup.data.PrisonData;
import br.com.prisonrankup.game.*;
import br.com.prisonrankup.compat.ItemData;
import br.com.prisonrankup.world.PrisonWorld;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.network.chat.Component;
import net.minecraft.nbt.*;
import java.util.*;

/** Save-owned bundles and placed generators. An item is a receipt, never the authority. */
public final class PlacedSpawners {
    private static String receipt(ItemStack stack){return ItemData.read(stack).getStringOr("DeepSpawnerReceipt","");}
    public static SpawnerCatalog.Bundle bundle(ServerPlayer player,ItemStack stack){
        if(!stack.is(PrisonItems.SPAWNER_BUNDLE.get())||stack.getCount()!=1)return null;
        var tag=ItemData.read(stack);var p=PrisonData.get(player.level()).profile(player);var b=p.spawnerBundles.get(receipt(stack));
        return b!=null&&tag.getStringOr("PrisonOwner","").equals(player.getUUID().toString())&&tag.getIntOr("DeepSpawnerCount",0)==b.count?b:null;
    }
    private static ItemStack item(ServerPlayer player,String receipt,SpawnerCatalog.Bundle b){
        var stack=new ItemStack(PrisonItems.SPAWNER_BUNDLE.get());var tag=ItemData.mutable(stack);tag.putString("PrisonOwner",player.getUUID().toString());tag.putString("DeepSpawnerReceipt",receipt);tag.putInt("DeepSpawnerCount",b.count);
        tag.putString("DeepSpawnerType",b.type);tag.putInt("CustomModelData",SpawnerCatalog.get(b.type).index());
        stack.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,Component.literal(SpawnerCatalog.get(b.type).name()+" Spawner ×"+b.count));return stack;
    }
    private static void hold(ServerPlayer player,int slot){int selected=player.getInventory().getSelectedSlot();if(selected==8){selected=0;player.getInventory().setSelectedSlot(0);}if(selected!=slot){var old=player.getInventory().getItem(selected);player.getInventory().setItem(selected,player.getInventory().getItem(slot));player.getInventory().setItem(slot,old);}}
    /** Delivers atomically; no currency is charged before space and receipt limits are checked. */
    public static boolean give(ServerPlayer player,String type,int count,boolean select){
        var p=PrisonData.get(player.level()).profile(player);type=SpawnerCatalog.get(type).id();
        if(count<1||count>SpawnerCatalog.MAX_STACK)throw new IllegalArgumentException("Invalid spawner quantity.");
        for(int i=0;i<36;i++){var stack=player.getInventory().getItem(i);var b=bundle(player,stack);if(b!=null&&b.type.equals(type)&&b.count+count<=SpawnerCatalog.MAX_STACK){b.count+=count;player.getInventory().setItem(i,item(player,receipt(stack),b));if(select)hold(player,i);return true;}}
        int slot=player.getInventory().getFreeSlot();if(slot<0||p.spawnerBundles.size()>=4096)return false;
        String id=UUID.randomUUID().toString();var b=new SpawnerCatalog.Bundle(type,count);p.spawnerBundles.put(id,b);player.getInventory().setItem(slot,item(player,id,b));if(select)hold(player,slot);return true;
    }
    public static void buy(ServerPlayer player,String type){buy(player,type,1);}
    public static void buy(ServerPlayer player,String type,int quantity){
        if(quantity!=1&&quantity!=64)throw new IllegalArgumentException("Buy one Spawner or one pack of 64.");
        GameActions.requireService(player,"spawners");var p=PrisonData.get(player.level()).profile(player);var t=SpawnerCatalog.get(type);
        long cost=Balance.multiply(t.cost(),quantity,"Spawner purchase");
        if(p.rank<t.rank()||p.money<cost)throw new IllegalArgumentException("Requires Rank "+Balance.rankName(t.rank())+" and $"+cost+".");
        if(!give(player,t.id(),quantity,true))throw new IllegalArgumentException("Free one inventory slot for your Spawner. You have not been charged.");
        p.money-=cost;PrisonData.get(player.level()).setDirty();
    }
    public static String at(PlayerProfile p,BlockPos pos){return p.placedSpawners.entrySet().stream().filter(e->e.getValue().pos==pos.asLong()).map(Map.Entry::getKey).findFirst().orElse(null);}
    public static SpawnerCatalog.Placed require(ServerPlayer player,String id){
        var p=PrisonData.get(player.level()).profile(player);var s=p.placedSpawners.get(id);
        if(s==null||!player.level().dimension().equals(PrisonWorld.KEY)||player.blockPosition().distSqr(BlockPos.of(s.pos))>64||!player.level().getBlockState(BlockPos.of(s.pos)).is(Blocks.SPAWNER))throw new IllegalArgumentException("Stand within 8 blocks of your placed Spawner.");
        return s;
    }
    public static void place(ServerPlayer player,BlockPos clicked,Direction face){
        var data=PrisonData.get(player.level());var p=data.profile(player);var existing=at(p,clicked);
        if(existing!=null){if(player.isShiftKeyDown())merge(player,existing);else GameActions.open(player,"generator_"+existing);return;}
        var stack=player.getMainHandItem();var b=bundle(player,stack);if(b==null)throw new IllegalArgumentException("Hold a valid Spawner bundle owned by you.");
        var pos=player.level().getBlockState(clicked).canBeReplaced()?clicked:clicked.relative(face);
        if(!PrisonWorld.isOwnedBuild(player,pos)||!player.level().isEmptyBlock(pos)||!player.level().getEntities((net.minecraft.world.entity.Entity)null,new net.minecraft.world.phys.AABB(pos),e->e instanceof net.minecraft.world.entity.LivingEntity).isEmpty())throw new IllegalArgumentException("Place the Spawner in a clear space on your Plot or Island.");
        if(p.placedSpawners.size()>=SpawnerCatalog.MAX_PLACED)throw new IllegalArgumentException("Maximum 128 placed Spawner blocks. Merge matching types first.");
        if(!player.level().setBlock(pos,Blocks.SPAWNER.defaultBlockState(),3))throw new IllegalArgumentException("Could not place this Spawner.");
        String id=UUID.randomUUID().toString();var s=new SpawnerCatalog.Placed(b.type,b.count,pos.asLong());p.placedSpawners.put(id,s);p.spawnerBundles.remove(receipt(stack));stack.setCount(0);configure(player.level(),pos,s.type);label(player.level(),id,s);data.setDirty();
    }
    public static void merge(ServerPlayer player,String id){
        var s=require(player,id);var p=PrisonData.get(player.level()).profile(player);var held=bundle(player,player.getMainHandItem());
        if(held==null||!held.type.equals(s.type))throw new IllegalArgumentException("Hold a "+SpawnerCatalog.get(s.type).name()+" Spawner bundle to merge this type.");
        int added=0;var seen=new HashSet<String>();
        for(int i=0;i<36&&s.count<SpawnerCatalog.MAX_STACK;i++){var stack=player.getInventory().getItem(i);String key=receipt(stack);var b=bundle(player,stack);if(b==null||!b.type.equals(s.type)||!seen.add(key))continue;int n=Math.min(b.count,SpawnerCatalog.MAX_STACK-s.count);s.count+=n;added+=n;b.count-=n;if(b.count==0){p.spawnerBundles.remove(key);player.getInventory().setItem(i,ItemStack.EMPTY);}else player.getInventory().setItem(i,item(player,key,b));}
        if(added==0)throw new IllegalArgumentException("This Spawner already contains 9,999 units.");
        label(player.level(),id,s);PrisonData.get(player.level()).setDirty();GameActions.tell(player,"Merged "+added+" spawners. Total: "+s.count+".");
    }
    public static void action(ServerPlayer player,String action,String id){
        var p=PrisonData.get(player.level()).profile(player);var s=require(player,id);var type=SpawnerCatalog.get(s.type);
        switch(action){
            case "toggle" -> s.enabled=!s.enabled;
            case "autosell" -> {
                if(!p.spawnerAutoSell.contains(s.type)){if(p.money<type.autoSellCost())throw new IllegalArgumentException("Auto Sell requires $"+type.autoSellCost()+".");p.money-=type.autoSellCost();p.spawnerAutoSell.add(s.type);s.autoSell=true;}
                else s.autoSell=!s.autoSell;
            }
            case "collect" -> {
                int claimed=SpawnerStorageMenu.insert(player,type.drop(),s.stock);s.stock-=claimed;
                GameActions.tell(player,claimed==0?"Free inventory space to collect drops.":"Collected "+claimed+" drops. Remaining: "+s.stock+".");
            }
            case "sell" -> {long value=SpawnerStorage.sellPlaced(p,s);GameActions.tell(player,"Stored drops sold for $"+value+".");}
            case "remove" -> {
                long stored=SpawnerStorage.afterDeposit(p,type.drop(),s.stock);
                if(!give(player,s.type,s.count,true))throw new IllegalArgumentException("Free an inventory slot for this Spawner bundle.");
                if(s.stock>0)p.storedSpawnerDrops.put(type.drop(),stored);
                player.level().removeBlock(BlockPos.of(s.pos),false);p.placedSpawners.remove(id);var entity=player.level().getEntity(labelId(id));if(entity!=null)entity.discard();
                GameActions.tell(player,"Spawner picked up. "+s.stock+" drops kept in Sell > Drop Storage. Nothing will be delivered automatically.");
            }
            default -> throw new IllegalArgumentException("Unknown Spawner action.");
        }
        if(p.placedSpawners.containsKey(id)){configure(player.level(),BlockPos.of(s.pos),s.type,s.enabled);label(player.level(),id,s);}PrisonData.get(player.level()).setDirty();
    }
    public static void configure(ServerLevel level,BlockPos pos,String type){configure(level,pos,type,true);}
    public static void configure(ServerLevel level,BlockPos pos,String type,boolean enabled){
        if(level.getBlockEntity(pos) instanceof net.minecraft.world.level.block.entity.SpawnerBlockEntity block){
            var tag=block.saveWithoutMetadata(level.registryAccess());tag.putShort("SpawnCount",(short)0);tag.putShort("MaxNearbyEntities",(short)0);tag.putShort("RequiredPlayerRange",(short)(enabled?64:0));tag.putShort("Delay",(short)0);
            var spawn=new CompoundTag();var mob=new CompoundTag();mob.putString("id",SpawnerCatalog.get(type).mob());spawn.put("entity",mob);tag.put("SpawnData",spawn);
            br.com.prisonrankup.compat.EntityNbt.loadBlock(block,tag);block.setChanged();level.sendBlockUpdated(pos,Blocks.SPAWNER.defaultBlockState(),Blocks.SPAWNER.defaultBlockState(),3);
        }
    }
    private static UUID labelId(String id){return UUID.nameUUIDFromBytes(("deep:spawner:"+id).getBytes(java.nio.charset.StandardCharsets.UTF_8));}
    private static void label(ServerLevel level,String id,SpawnerCatalog.Placed s){
        var pos=BlockPos.of(s.pos);if(!level.hasChunkAt(pos))return;var existing=level.getEntity(labelId(id));
        var display=existing instanceof net.minecraft.world.entity.Display.TextDisplay d?d:net.minecraft.world.entity.EntityTypes.TEXT_DISPLAY.create(level,net.minecraft.world.entity.EntitySpawnReason.COMMAND);if(display==null)return;
        String text=SpawnerCatalog.get(s.type).name()+" ×"+s.count+"\n"+(s.enabled?"ON":"OFF")+(s.autoSell?" • AUTO SELL":" • "+s.stock+" drops");
        var tag=new CompoundTag();tag.store("text",net.minecraft.network.chat.ComponentSerialization.CODEC,level.registryAccess().createSerializationContext(NbtOps.INSTANCE),Component.literal(text).withStyle(net.minecraft.ChatFormatting.GOLD));
        tag.putInt("line_width",240);tag.putString("billboard","center");tag.putString("alignment","center");tag.putBoolean("shadow",true);tag.putFloat("view_range",.4F);tag.putInt("background",0x60000000);
        br.com.prisonrankup.compat.EntityNbt.load(display,tag);display.setUUID(labelId(id));display.snapTo(pos.getX()+.5,pos.getY()+1.45,pos.getZ()+.5,0,0);display.setInvulnerable(true);if(existing==null)level.addFreshEntity(display);
    }
    public static void tick(net.minecraft.server.MinecraftServer server){
        if(server.getTickCount()%20!=0)return;var level=PrisonWorld.level(server);if(level==null)return;
        for(var player:server.getPlayerList().getPlayers()){
            var data=PrisonData.get(player.level());var p=data.profile(player);if(!p.initialized||!player.isAlive()||player.isRemoved())continue;
            // Old Boss rewards and virtual inventories become physical receipts as space permits.
            for(var e:p.spawnerItems.entrySet())if(e.getValue()>0){int n=Math.min(SpawnerCatalog.MAX_STACK,e.getValue());if(give(player,e.getKey(),n,false))e.setValue(e.getValue()-n);break;}
            for(var e:new ArrayList<>(p.spawnerStacks.entrySet())){
                var pos=SpawnerService.position(p,e.getKey());if(!level.hasChunkAt(pos)||!level.getBlockState(pos).is(Blocks.SPAWNER)||p.placedSpawners.size()>=SpawnerCatalog.MAX_PLACED)continue;
                String id=UUID.randomUUID().toString();var s=new SpawnerCatalog.Placed(SpawnerCatalog.migrate(e.getKey()),e.getValue(),pos.asLong());long previous=p.spawnerStock.getOrDefault(e.getKey(),0L);s.stock=Math.min(SpawnerCatalog.MAX_STOCK,previous);p.placedSpawners.put(id,s);p.spawnerStacks.remove(e.getKey());p.spawnerStock.put(e.getKey(),previous-s.stock);p.spawnerProgress.remove(e.getKey());configure(level,pos,s.type);
            }
            // Preserve old stock above the new per-block cap and stock from removed legacy blocks.
            for(var e:p.spawnerStock.entrySet())if(e.getValue()>0&&!p.spawnerStacks.containsKey(e.getKey())){
                String drop=SpawnerCatalog.get(e.getKey()).drop();long moved=Math.min(e.getValue(),Balance.MAX_AMOUNT-SpawnerStorage.amount(p,drop));
                if(moved>0){SpawnerStorage.deposit(p,drop,moved);e.setValue(e.getValue()-moved);}break;
            }
            for(var e:p.placedSpawners.entrySet()){
                var s=e.getValue();var pos=BlockPos.of(s.pos);if(level.hasChunkAt(pos)&&!level.getBlockState(pos).is(Blocks.SPAWNER)){s.enabled=false;continue;}
                try{SpawnerCatalog.produce(p,s);
                    if(s.enabled&&s.autoSell&&p.spawnerAutoSell.contains(s.type)&&s.stock>0)SpawnerStorage.sellPlaced(p,s);
                }catch(IllegalArgumentException ex){s.enabled=false;if(level.hasChunkAt(pos))configure(level,pos,s.type,false);GameActions.tell(player,"Spawner paused: "+ex.getMessage());}
                if(server.getTickCount()%100==0)label(level,e.getKey(),s);
            }data.setDirty();
        }
    }
}
