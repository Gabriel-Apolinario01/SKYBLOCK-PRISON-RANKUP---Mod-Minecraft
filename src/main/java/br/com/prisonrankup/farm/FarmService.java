package br.com.prisonrankup.farm;

import br.com.prisonrankup.core.*;
import br.com.prisonrankup.data.PrisonData;
import br.com.prisonrankup.game.GameActions;
import br.com.prisonrankup.world.PrisonWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.*;

public final class FarmService {
    public static BlockPos farmPos(PlayerProfile p,String id) {
        int i=FarmRules.FARMS.indexOf(FarmRules.farm(id));
        return new BlockPos(PrisonWorld.plotCenter(p.plotId).getX()-20+(i%4)*5,80,PrisonWorld.plotCenter(p.plotId).getZ()+(i<4?3:i<8?20:-23));
    }
    public static BlockPos machinePos(PlayerProfile p,String id) { return new BlockPos(PrisonWorld.plotCenter(p.plotId).getX()+8+5*FarmRules.MACHINES.indexOf(id),80,PrisonWorld.plotCenter(p.plotId).getZ()-4); }
    private static void context(ServerPlayer player) {
        var p=PrisonData.get(player.level()).profile(player);
        if(!player.level().dimension().equals(PrisonWorld.KEY)||!PrisonWorld.isPlotReady(player.level().getServer(),p.plotId)||Math.abs(player.getZ()-PrisonWorld.plotCenter(p.plotId).getZ())>52||Math.abs(player.getX()-PrisonWorld.plotCenter(p.plotId).getX())>52)
            throw new IllegalArgumentException("Use this action inside your Plot.");
    }
    public static void install(ServerPlayer player,String id,boolean machine) {
        var p=PrisonData.get(player.level()).profile(player);var level=PrisonWorld.level(player.level().getServer());
        if(br.com.prisonrankup.npc.NpcServices.near(player,"farms")){
            PrisonWorld.expandPlot(player);if(!PrisonWorld.isPlotReady(player.level().getServer(),p.plotId))throw new IllegalArgumentException("Preparing your Plot. Try again shortly. You have not been charged.");
        }else context(player);
        if(machine&&!FarmRules.MACHINES.contains(id))throw new IllegalArgumentException("Invalid machine.");
        BlockPos at=machine?machinePos(p,id):farmPos(p,id);
        boolean first=machine?!p.machineLevels.containsKey(id):!p.farmLevels.containsKey(id);
        int iron=machine?MachineCatalog.get(id).iron()*(p.machineLevels.getOrDefault(id,0)+1):0;
        if(machine&&countIron(player)<iron)throw new IllegalArgumentException("Requires "+iron+" plain iron ingots.");
        if(first) for(BlockPos pos:BlockPos.betweenClosed(at.offset(-1,0,-1),at.offset(1,2,1)))
            if(!level.isEmptyBlock(pos))throw new IllegalArgumentException("Reserved space is blocked at "+at.toShortString()+". Your build was kept.");
        boolean purchased=machine?FarmRules.machine(p,id):FarmRules.upgradeFarm(p,id);
        if(!purchased)throw new IllegalArgumentException(machine?MachineCatalog.requirements(id)+" • $"+MachineCatalog.cost(p,id):CropEconomy.requirement(id)+" • check balance, slots and Farm Level limit.");
        if(machine)takeIron(player,iron);
        if(first) {
            if(machine)level.setBlock(at,FarmModule.machine(id).defaultBlockState(),3);
            else FarmModule.place(level,at,id);
        }
        PrisonData.get(level).setDirty(); GameActions.tell(player,"Module updated: "+(machine?MachineCatalog.get(id).name():CropEconomy.get(id).name()));
    }
    private static int countIron(ServerPlayer p){return p.getInventory().getNonEquipmentItems().stream().filter(s->s.is(net.minecraft.world.item.Items.IRON_INGOT)&&!br.com.prisonrankup.compat.ItemData.has(s)).mapToInt(ItemStack::getCount).sum();}
    public static void storage(ServerPlayer player,String id){context(player);var p=PrisonData.get(player.level()).profile(player);if(!availableFarms(player.level(),p).contains(id))throw new IllegalArgumentException("Module unloaded.");var block=player.level().getBlockEntity(farmPos(p,id));if(block instanceof net.minecraft.world.MenuProvider provider)player.openMenu(provider);}
    private static void takeIron(ServerPlayer p,int count){for(var s:p.getInventory().getNonEquipmentItems())if(s.is(net.minecraft.world.item.Items.IRON_INGOT)&&!br.com.prisonrankup.compat.ItemData.has(s)){int n=Math.min(count,s.getCount());s.shrink(n);count-=n;if(count==0)return;}}
    public static void plant(ServerPlayer player,String id){context(player);var p=PrisonData.get(player.level()).profile(player);if(!availableFarms(player.level(),p).contains(id)||!FarmRules.plant(p,id))throw new IllegalArgumentException("Could not plant: "+FarmRules.farmState(p,id));PrisonData.get(player.level()).setDirty();GameActions.tell(player,"Crops planted. Seeds were consumed once.");}
    public static void reserve(ServerPlayer player,String id){context(player);var p=PrisonData.get(player.level()).profile(player);var crop=CropEconomy.get(id);if(!p.farmLevels.containsKey(id)||!CropEconomy.unlocked(p,id))throw new IllegalArgumentException("Crop locked.");int need=CropEconomy.seedCount(id),current=p.farmSeeds.getOrDefault(id,0);if(current+need>4096||p.money<crop.buy()*need)throw new IllegalArgumentException("Check your balance and planting reserve limit.");p.money-=crop.buy()*need;p.farmSeeds.put(id,current+need);PrisonData.get(player.level()).setDirty();}
    public static boolean protectedAt(ServerPlayer player,BlockPos pos) {
        var p=PrisonData.get(player.level()).profile(player);
        for(String id:p.farmLevels.keySet())if(pos.getY()>=79&&pos.getY()<=82&&Math.abs(pos.getX()-farmPos(p,id).getX())<=1&&Math.abs(pos.getZ()-farmPos(p,id).getZ())<=1)return true;
        for(String id:p.machineLevels.keySet())if(pos.equals(machinePos(p,id)))return true;
        return false;
    }
    static java.util.Set<String> availableFarms(ServerLevel level,PlayerProfile p) {
        var result=new java.util.LinkedHashSet<String>();
        for(String id:p.farmLevels.keySet()) {
            var pos=farmPos(p,id);
            if(level.isPositionEntityTicking(pos)&&level.getBlockState(pos).is(Blocks.BARREL))result.add(id);
        }
        return result;
    }
    static java.util.Set<String> availableMachines(ServerLevel level,PlayerProfile p) {
        var result=new java.util.LinkedHashSet<String>();
        for(String id:p.machineEnabled) {
            var pos=machinePos(p,id);
            if(level.isPositionEntityTicking(pos)&&level.getBlockState(pos).is(FarmModule.machine(id)))result.add(id);
        }
        return result;
    }
    public static void tick(MinecraftServer server) {
        if(server.getTickCount()%20!=0)return;
        var level=PrisonWorld.level(server);if(level==null)return;
        for(ServerPlayer player:server.getPlayerList().getPlayers()) {
            var data=PrisonData.get(player.level());var p=data.profile(player);
            if(!p.initialized||p.farmLevels.isEmpty())continue;
            try {
                var farms=availableFarms(level,p);var machines=availableMachines(level,p);
                FarmRules.tickSecond(p,farms,machines);
                for(String id:farms) {
                    FarmModule.repairLegacy(level,farmPos(p,id),id);
                    FarmModule.growth(level,farmPos(p,id),p.farmProgress.getOrDefault(id,0));
                }
                if(p.machinesPowered&&machines.contains("collector")) {
                    int stacks=p.machineLevels.get("collector");
                    var entries=p.farmStock.entrySet().iterator();
                    while(entries.hasNext()&&stacks>0) {
                        var entry=entries.next();
                        if(entry.getValue()==0){entries.remove();continue;}
                        if(!farms.contains(entry.getKey()))continue;
                        var storage=level.getBlockEntity(farmPos(p,entry.getKey()));if(!(storage instanceof net.minecraft.world.Container container))continue;
                        var item=net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(br.com.prisonrankup.compat.Ids.of(FarmRules.farm(entry.getKey()).item()));
                        ItemStack stack=new ItemStack(item,(int)Math.min(64,entry.getValue()));int before=stack.getCount();
                        for(int slot=0;slot<container.getContainerSize()&&!stack.isEmpty();slot++){var old=container.getItem(slot);if(!old.isEmpty()&&!ItemStack.isSameItemSameComponents(old,stack))continue;int n=Math.min(stack.getCount(),Math.min(container.getMaxStackSize(),stack.getMaxStackSize())-old.getCount());if(n<=0)continue;if(old.isEmpty())container.setItem(slot,stack.copyWithCount(n));else old.grow(n);stack.shrink(n);container.setChanged();}
                        entry.setValue(entry.getValue()-(before-stack.getCount()));
                        if(entry.getValue()==0)entries.remove();
                        if(before==stack.getCount()){p.machineStates.put("collector","Storage full");break;}
                        stacks--;
                    }
                }
                data.setDirty();
            }catch(IllegalArgumentException ex){p.machineStatus=ex.getMessage();}
        }
    }
    public static void harvest(ServerPlayer player) { context(player);var p=PrisonData.get(player.level()).profile(player);var farms=availableFarms(player.level(),p);long amount=FarmRules.harvest(p,Integer.MAX_VALUE,farms);
        if(amount>0)p.manualFarmHarvests=Balance.add(p.manualFarmHarvests,1,"Manual harvests");
        for(String id:farms)FarmModule.growth(player.level(),farmPos(p,id),p.farmProgress.getOrDefault(id,0));
        GameActions.tell(player,"Harvest: "+amount+" products added to farm stock."); }
    public static void sell(ServerPlayer player) { context(player);GameActions.tell(player,"Farm sale: $ "+FarmRules.sell(PrisonData.get(player.level()).profile(player))); }
}
