package br.com.prisonrankup.farm;
import br.com.prisonrankup.core.*;
import java.util.*;

public final class FarmRules {
    public record Farm(String id,String name,String item,int perMinute,long unitPrice) {}
    public static final List<Farm> FARMS=CropEconomy.ALL.stream().map(c->new Farm(c.id(),c.name(),c.product(),(c.gross()-c.reserve())*60/c.seconds(),c.sell())).toList();
    public static final List<String> MACHINES=List.of("auto_farmer","auto_harvester","collector","sell_chest");
    public static Farm farm(String id){return FARMS.stream().filter(f->f.id.equals(id)).findFirst().orElseThrow(()->new IllegalArgumentException("Unknown farm."));}
    public static int requiredRank(String id){return CropEconomy.get(id).rank();}
    public static int farmSlots(PlayerProfile p){return new int[]{3,4,6,8,10,11}[p.plotLevel-1];}
    public static long capacity(PlayerProfile p){return 512L+256L*p.plotLevel;}
    public static long upgradeCost(PlayerProfile p,String id){long n=p.farmLevels.getOrDefault(id,0)+1;return CropEconomy.get(id).moduleCost()*n*n;}
    public static boolean upgradeFarm(PlayerProfile p,String id){
        int lv=p.farmLevels.getOrDefault(id,0);long cost=upgradeCost(p,id);
        if(id.equals("trees"))return false;
        if(!CropEconomy.unlocked(p,id)||lv>=20||lv>=p.rank+2||p.money<cost||lv==0&&p.farmLevels.size()>=farmSlots(p))return false;
        p.money-=cost;p.farmLevels.put(id,lv+1);if(lv==0)p.farmSeeds.put(id,CropEconomy.seedCount(id));return true;
    }
    public static boolean plant(PlayerProfile p,String id){
        if(!p.farmLevels.containsKey(id)||!CropEconomy.unlocked(p,id)||p.farmPlanted.contains(id))return false;
        int need=CropEconomy.seedCount(id),available=p.farmSeeds.getOrDefault(id,0);if(available<need)return false;
        p.farmSeeds.put(id,available-need);p.farmPlanted.add(id);p.farmProgress.put(id,0);return true;
    }
    public static boolean upgradePlot(PlayerProfile p){if(p.plotLevel>=6)return false;long cost=5000L*p.plotLevel*p.plotLevel;if(p.money<cost)return false;p.money-=cost;p.plotLevel++;return true;}
    public static boolean machine(PlayerProfile p,String id){
        var m=MachineCatalog.get(id);int lv=p.machineLevels.getOrDefault(id,0);long cost=MachineCatalog.cost(p,id);int essence=m.essence()*(lv+1);
        if(lv>=5||!MachineCatalog.progression(p,id)||p.money<cost||p.bossEssence<essence||lv==0&&p.machineLevels.size()>p.plotLevel-1)return false;
        p.money-=cost;p.bossEssence-=essence;p.machineLevels.put(id,lv+1);p.machineEnabled.add(id);restartPower(p);return true;
    }
    public static void restartPower(PlayerProfile p){p.machinesPowered=false;p.machineClock=1180;}
    public static long harvest(PlayerProfile p){return harvest(p,Integer.MAX_VALUE);}
    public static long harvest(PlayerProfile p,int max){return harvest(p,max,p.farmLevels.keySet());}
    public static long harvest(PlayerProfile p,int max,Set<String> available){
        Map<String,Long> next=new LinkedHashMap<>();long total=0;
        for(String id:p.farmLevels.keySet()){
            if(next.size()>=max)break;
            if(!available.contains(id)||!CropEconomy.unlocked(p,id)||p.farmProgress.getOrDefault(id,0)<1200)continue;
            long amount=CropEconomy.netYield(p,id),stock=Balance.add(p.farmStock.getOrDefault(id,0L),amount,"Farm stock");
            if(stock>capacity(p))continue;next.put(id,stock);total=Balance.add(total,amount,"Colheita");
        }
        long lifetime=Balance.add(p.farmHarvested,total,"Lifetime production");
        next.forEach((id,stock)->{p.farmStock.put(id,stock);p.farmProgress.put(id,0);p.farmPlanted.remove(id);if(!id.equals("animals"))p.farmSeeds.put(id,Math.min(4096,p.farmSeeds.getOrDefault(id,0)+CropEconomy.seedCount(id)));});
        p.farmHarvested=lifetime;return total;
    }
    public static long saleValue(PlayerProfile p){long total=0;for(var e:p.farmStock.entrySet())total=Balance.add(total,Balance.multiply(e.getValue(),CropEconomy.get(e.getKey()).sell(),"Farm sale"),"Total");return total;}
    public static long sell(PlayerProfile p){return sell(p,Balance.MAX_AMOUNT);}
    public static long sell(PlayerProfile p,long max){
        long value=0;Map<String,Long> quantities=new LinkedHashMap<>();
        for(var e:p.farmStock.entrySet()){long n=Math.min(max,e.getValue());max-=n;value=Balance.add(value,Balance.multiply(n,CropEconomy.get(e.getKey()).sell(),"Farm sale"),"Total");quantities.put(e.getKey(),n);if(max==0)break;}
        Economy.reward(p,value,0,0);quantities.forEach((id,n)->p.farmStock.compute(id,(k,old)->old.equals(n)?null:old-n));return value;
    }
    public static String farmState(PlayerProfile p,String id){
        if(!CropEconomy.unlocked(p,id))return "Locked crop: "+CropEconomy.requirement(id);
        if(p.farmProgress.getOrDefault(id,0)>=1200)return p.farmStock.getOrDefault(id,0L)+CropEconomy.netYield(p,id)>capacity(p)?"Storage full":"Ready to harvest";
        if(!p.farmPlanted.contains(id))return p.farmSeeds.getOrDefault(id,0)<CropEconomy.seedCount(id)?"No seeds":"Waiting for planting";
        return "Crescendo";
    }
    public static void tickSecond(PlayerProfile p){tickSecond(p,p.farmLevels.keySet(),p.machineEnabled);}
    public static void tickSecond(PlayerProfile p,Set<String> farms,Set<String> machines){
        if(farms.isEmpty()&&machines.isEmpty()){p.machineStatus="Plot unloaded";for(String id:p.machineLevels.keySet())p.machineStates.put(id,"Chunk unloaded or module missing");return;}
        p.machineClock=(p.machineClock+20)%1200;
        if(p.machineClock==0){int upkeep=machines.size();p.machinesPowered=p.tokens>=upkeep;if(p.machinesPowered)p.tokens-=upkeep;}
        for(String id:p.farmLevels.keySet()){
            if(!farms.contains(id)||!CropEconomy.unlocked(p,id))continue;
            if(p.machinesPowered&&machines.contains("auto_farmer"))plant(p,id);
            if(!p.farmPlanted.contains(id))continue;
            int speed=p.machinesPowered&&machines.contains("auto_farmer")?5*p.machineLevels.getOrDefault("auto_farmer",0):0;
            int divisor=CropEconomy.get(id).seconds()*100,units=p.farmGrowthRemainder.getOrDefault(id,0)+1200*(100+speed);
            p.farmProgress.put(id,Math.min(1200,p.farmProgress.getOrDefault(id,0)+units/divisor));p.farmGrowthRemainder.put(id,units%divisor);
        }
        long harvested=0,sold=0;
        if(p.machinesPowered&&machines.contains("auto_harvester"))harvested=harvest(p,p.machineLevels.get("auto_harvester"),farms);
        if(p.machinesPowered&&machines.contains("sell_chest"))sold=sell(p,64L*p.machineLevels.get("sell_chest"));
        for(String id:p.machineLevels.keySet()){
            String reason=!p.machineEnabled.contains(id)?"Paused by player":!machines.contains(id)?"Chunk unloaded or module missing":!p.machinesPowered?"Not enough Tokens":switch(id){
                case "auto_farmer"->farms.stream().anyMatch(f->p.farmPlanted.contains(f))?"Growing and replanting":farms.stream().anyMatch(f->!CropEconomy.unlocked(p,f))?"Crop still locked":"No seeds";
                case "auto_harvester"->harvested>0?"Harvested "+harvested+"; seeds reserved":farms.stream().anyMatch(f->farmState(p,f).equals("Storage full"))?"Storage full":"No mature crops";
                case "sell_chest"->sold>0?"Sold for $"+sold+"; seeds kept":"No surplus to sell";
                default->p.farmStock.isEmpty()?"No products to collect":"Collecting into storage";
            };p.machineStates.put(id,reason);
        }
        p.machineStatus=p.machineEnabled.isEmpty()?"Manual: plant, harvest and sell":p.machinesPowered?"Machines: 1 Token per machine/min":"Machines stopped: not enough Tokens";
    }
}
