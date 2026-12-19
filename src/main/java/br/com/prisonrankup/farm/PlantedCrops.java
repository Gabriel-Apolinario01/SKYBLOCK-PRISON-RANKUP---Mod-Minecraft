package br.com.prisonrankup.farm;

import br.com.prisonrankup.core.*;
import br.com.prisonrankup.data.PrisonData;
import br.com.prisonrankup.equipment.HarvestHoe;
import br.com.prisonrankup.world.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.item.ItemStack;
import java.util.*;

/** Real planted blocks. Bounded growth continues while the owner is online in any area. */
public final class PlantedCrops {
    private static final Map<ServerPlayer,Integer> SCANS=new WeakHashMap<>(),CURSORS=new WeakHashMap<>();
    public static CropEconomy.Crop crop(BlockState state){
        if (state.getBlock() instanceof SaplingBlock || state.getBlock() instanceof AzaleaBlock)
            return CropEconomy.get("trees");
        return CropEconomy.plantingBlock(BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString());
    }
    public static void track(ServerPlayer player,BlockPos pos,BlockState state){
        var c=crop(state);if(c==null||CropEconomy.catalog().stream().noneMatch(k->k.id().equals(c.id())))return;
        var p=PrisonData.get(player.level()).profile(player);if(p.plantedCrops.size()>=100000&&!p.plantedCrops.containsKey(pos.asLong()))return;
        p.plantedCrops.putIfAbsent(pos.asLong(),c.id());p.cropNextGrowth.putIfAbsent(pos.asLong(),player.level().getServer().overworld().getGameTime()+interval(p,c));PrisonData.get(player.level()).setDirty();
    }
    public static long interval(PlayerProfile p,CropEconomy.Crop crop){int stages=crop.id().equals("nether_wart")?3:crop.id().equals("sugar_cane")?2:7;return Math.max(20,crop.seconds()*20L*100/stages/CropUpgrades.speed(p,crop.id()));}
    public static void tick(MinecraftServer server){
        var players=new ArrayList<>(server.getPlayerList().getPlayers());if(players.isEmpty())return;
        Collections.rotate(players,-Math.floorMod(server.getTickCount(),players.size()));
        long deadline=System.nanoTime()+2_000_000;
        for(var player:players)if(System.nanoTime()<deadline)tickPlayer(player,server.overworld().getGameTime(),deadline);
    }
    public static void tickPlayer(ServerPlayer player,long now,long deadline){
        var server=player.level().getServer();var level=PrisonWorld.level(server);if(level==null)return;
            var p=PrisonData.get(player.level()).profile(player);if(!p.initialized)return;
            // Discover existing Plot crops once after login, without blocking a tick or regenerating land.
            int cursor=SCANS.getOrDefault(player,0);var owned=new ArrayList<>(PlotPurchases.owned(p));int height=290,volume=55*55*height;
            for(int n=0;n<256&&cursor<volume*owned.size()&&System.nanoTime()<deadline-1_500_000;n++){
                int id=owned.get(cursor/volume);if(!PrisonWorld.isPlotReady(server,id)){cursor=(cursor/volume+1)*volume;continue;}
                int local=cursor%volume;var center=PrisonWorld.plotCenter(id);var at=new BlockPos(center.getX()-27+local%55,-48+local/(55*55),center.getZ()-27+local/55%55);
                if(!SchematicGeneration.chunkReady(level,at))break;
                var state=level.getBlockState(at);var c=crop(state);if(c!=null&&CropEconomy.catalog().stream().anyMatch(k->k.id().equals(c.id()))){p.plantedCrops.putIfAbsent(at.asLong(),c.id());p.cropNextGrowth.putIfAbsent(at.asLong(),now+interval(p,c));PrisonData.get(level).setDirty();}cursor++;
            }SCANS.put(player,cursor);
            if(p.plantedCrops.isEmpty())return;
            var keys=new ArrayList<>(p.plantedCrops.keySet());int offset=CURSORS.getOrDefault(player,0)%keys.size(),processed=0;
            for(;processed<Math.min(128,keys.size())&&System.nanoTime()<deadline;processed++){
                long key=keys.get((offset+processed)%keys.size());if(p.cropNextGrowth.getOrDefault(key,now)>now)continue;
                var at=BlockPos.of(key);if(!SchematicGeneration.chunkReady(level,at))continue;
                var state=level.getBlockState(at);var c=crop(state);
                if(c==null||!c.id().equals(p.plantedCrops.get(key))){p.plantedCrops.remove(key);p.cropNextGrowth.remove(key);PrisonData.get(level).setDirty();continue;}
                grow(level,at,state);p.cropNextGrowth.put(key,now+interval(p,c));PrisonData.get(level).setDirty();
            }CURSORS.put(player,(offset+processed)%keys.size());
    }
    private static void grow(net.minecraft.server.level.ServerLevel level,BlockPos at,BlockState state){
        if(!state.canSurvive(level,at))return;
        if(state.getBlock() instanceof CropBlock c){if(!c.isMaxAge(state)&&level.getRawBrightness(at,0)>=9)level.setBlock(at,c.getStateForAge(c.getAge(state)+1),3);}
        else if(state.is(Blocks.NETHER_WART)){int age=state.getValue(NetherWartBlock.AGE);if(age<3)level.setBlock(at,state.setValue(NetherWartBlock.AGE,age+1),3);}
        else if(state.getBlock() instanceof StemBlock){int age=state.getValue(StemBlock.AGE);if(age<7&&level.getRawBrightness(at,0)>=9)level.setBlock(at,state.setValue(StemBlock.AGE,age+1),3);else state.randomTick(level,at,level.getRandom());}
        else if(state.is(Blocks.SUGAR_CANE)&&!level.getBlockState(at.below()).is(Blocks.SUGAR_CANE)){
            int height=1;while(height<3&&level.getBlockState(at.above(height)).is(Blocks.SUGAR_CANE))height++;
            if(height<3&&level.isEmptyBlock(at.above(height)))level.setBlock(at.above(height),Blocks.SUGAR_CANE.defaultBlockState(),3);
        }
    }
    /** The harvest hoe leaves growing plants and reusable stems/roots in the soil. */
    public static boolean preventHoeBreak(ServerPlayer player,BlockPos at,BlockState state){
        if(!HarvestHoe.valid(player,player.getMainHandItem()))return false;
        if(state.getBlock() instanceof CropBlock crop)return !crop.isMaxAge(state);
        if(state.is(Blocks.NETHER_WART))return state.getValue(NetherWartBlock.AGE)<3;
        if(state.is(Blocks.COCOA))return state.getValue(CocoaBlock.AGE)<2;
        // Pumpkin and melon produce is the fruit block; even a fully grown stem must remain.
        if(state.getBlock() instanceof StemBlock||state.getBlock() instanceof AttachedStemBlock)return true;
        return state.is(Blocks.SUGAR_CANE)&&!player.level().getBlockState(at.below()).is(Blocks.SUGAR_CANE);
    }
    public static boolean harvest(ServerPlayer player,BlockPos at,BlockState state){
        if(preventHoeBreak(player,at,state))return false;
        var level=player.level();var c=crop(state);if(c==null)return false;
        boolean mature=state.getBlock() instanceof CropBlock b&&b.isMaxAge(state)||state.is(Blocks.NETHER_WART)&&state.getValue(NetherWartBlock.AGE)==3||state.is(Blocks.COCOA)&&state.getValue(CocoaBlock.AGE)==2||state.is(Blocks.PUMPKIN)||state.is(Blocks.MELON)||state.is(Blocks.SUGAR_CANE);
        if(!mature)return false;
        var p=PrisonData.get(level).profile(player);boolean hoe=HarvestHoe.valid(player,player.getMainHandItem()),autoSell=hoe&&p.hoeAutoSell&&p.hoeAutoSellEnabled;
        var drops=new ArrayList<>(Block.getDrops(state,level,at,level.getBlockEntity(at),player,player.getMainHandItem()));
        int caneHeight=1;
        if(state.is(Blocks.SUGAR_CANE))while(caneHeight<3&&level.getBlockState(at.above(caneHeight)).is(Blocks.SUGAR_CANE)){drops.addAll(Block.getDrops(state,level,at.above(caneHeight),null,player,player.getMainHandItem()));caneHeight++;}
        int fortuneRemainder=p.hoeFortuneFraction;
        if(hoe)for(var drop:drops)if(BuiltInRegistries.ITEM.getKey(drop.getItem()).toString().equals(c.product())){int bonus=drop.getCount()*10*HoeEnchants.level(p,"fortune")+fortuneRemainder;drop.grow(bonus/100);fortuneRemainder=bonus%100;}
        long products=drops.stream().filter(drop->BuiltInRegistries.ITEM.getKey(drop.getItem()).toString().equals(c.product())).mapToLong(ItemStack::getCount).sum();
        BlockState replacement=Blocks.AIR.defaultBlockState();ItemStack reserve=ItemStack.EMPTY;
        if(hoe&&p.autoReplant&&(state.getBlock() instanceof CropBlock||state.is(Blocks.NETHER_WART)||state.is(Blocks.COCOA))){
            for(var drop:drops)if(BuiltInRegistries.ITEM.getKey(drop.getItem()).toString().equals(c.seed())&&!drop.isEmpty()){drop.shrink(1);replacement=state.getBlock().defaultBlockState();break;}
            if(replacement.isAir())for(int slot=0;slot<36;slot++){var seed=player.getInventory().getItem(slot);if(!seed.isEmpty()&&!br.com.prisonrankup.compat.ItemData.has(seed)&&BuiltInRegistries.ITEM.getKey(seed.getItem()).toString().equals(c.seed())){reserve=seed;replacement=state.getBlock().defaultBlockState();break;}}
            if(!replacement.isAir()&&state.is(Blocks.COCOA))replacement=replacement.setValue(CocoaBlock.FACING,state.getValue(CocoaBlock.FACING));
        }
        long value=0;for(var drop:drops){long price=br.com.prisonrankup.game.InventorySales.PRICES.getOrDefault(BuiltInRegistries.ITEM.getKey(drop.getItem()).toString(),0L);if(autoSell&&price>0)value=Balance.add(value,Balance.multiply(price,drop.getCount(),"Harvest sale"),"Harvest sale");}
        long money=Balance.add(p.money,value,"Money"),earned=Balance.add(p.totalMoneyEarned,value,"Earnings"),harvest=Balance.add(p.farmHarvested,products,"Harvested products"),manual=Balance.add(p.manualFarmHarvests,1,"Manual harvests");
        int tokenRemainder=p.hoeTokenFraction+(hoe?HoeEnchants.level(p,"token_finder")*(100+br.com.prisonrankup.collection.CollectionRules.bonus(p,"tokens")):0);
        long tokens=Balance.add(p.tokens,tokenRemainder/100,"Tokens");
        if(hoe)HarvestHoe.xp(p,1);
        if(!reserve.isEmpty())reserve.shrink(1);
        for(int i=caneHeight-1;i>0;i--)level.setBlock(at.above(i),Blocks.AIR.defaultBlockState(),2);
        level.setBlock(at,replacement,3);level.levelEvent(2001,at,Block.getId(state));
        p.money=money;p.tokens=tokens;p.totalMoneyEarned=earned;p.farmHarvested=harvest;p.manualFarmHarvests=manual;p.hoeFortuneFraction=fortuneRemainder;p.hoeTokenFraction=tokenRemainder%100;
        for(var drop:drops){long price=br.com.prisonrankup.game.InventorySales.PRICES.getOrDefault(BuiltInRegistries.ITEM.getKey(drop.getItem()).toString(),0L);if(!drop.isEmpty()&&!(autoSell&&price>0)){
            while(!drop.isEmpty()){var portion=drop.split(Math.min(drop.getMaxStackSize(),drop.getCount()));player.getInventory().add(portion);if(!portion.isEmpty())player.drop(portion,false);}
        }}
        if(!replacement.isAir()){track(player,at,replacement);if(hoe)p.cropNextGrowth.put(at.asLong(),level.getServer().overworld().getGameTime()+interval(p,c)*(100-2*HoeEnchants.level(p,"green_thumb"))/100);}
        if(!player.isCreative()&&(state.getBlock() instanceof CropBlock||state.is(Blocks.NETHER_WART)))ActiveContracts.record(p,"harvest",c.id());
        if(hoe)HarvestHoe.update(player.getMainHandItem(),p);PrisonData.get(level).setDirty();return true;
    }
}
