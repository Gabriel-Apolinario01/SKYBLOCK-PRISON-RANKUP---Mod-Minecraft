package br.com.prisonrankup.game;

import br.com.prisonrankup.core.*;
import br.com.prisonrankup.data.PrisonData;
import br.com.prisonrankup.world.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import java.util.*;

public final class AutomationService {
    public record Upgrade(String id,String name,int rank,long cost) {}
    public static final List<Upgrade> UPGRADES=List.of(new Upgrade("auto_sell","Auto Sell",3,10000),new Upgrade("auto_smelt","Auto Smelt",5,20000),new Upgrade("auto_rankup","Auto RankUp",6,50000),new Upgrade("auto_mine","Auto Mine",10,750000));
    public static boolean enabled(PlayerProfile p,String id) { return id.equals("auto_sell")&&p.enchants.getOrDefault("auto_sell",0)>0||p.automations.contains(id)&&p.enabledAutomation.contains(id); }
    public static void buy(PlayerProfile p,String id) {
        var u=UPGRADES.stream().filter(x->x.id.equals(id)).findFirst().orElseThrow(()->new IllegalArgumentException("Unknown automation."));
        if(p.automations.contains(id))throw new IllegalArgumentException("You already own this automation.");
        if(p.highestRank<u.rank||p.money<u.cost)throw new IllegalArgumentException("Requires Rank "+Balance.rankName(u.rank)+" and $ "+u.cost);
        p.money-=u.cost;p.automations.add(id);p.enabledAutomation.add(id);
    }
    public static void tick(MinecraftServer server) {
        if(server.getTickCount()%20!=0)return;
        for(ServerPlayer player:server.getPlayerList().getPlayers()) tickPlayer(player);
    }
    public static void tickPlayer(ServerPlayer player) {
            var data=PrisonData.get(player.level());var p=data.profile(player);
            if(!p.initialized||!player.isAlive()||!player.level().dimension().equals(PrisonWorld.KEY))return;
            try {
                if(enabled(p,"auto_sell")&&Balance.usedCapacity(p)>=Balance.capacity(p)){Economy.sell(p);data.setDirty();}
                if(enabled(p,"auto_rankup")&&Economy.rankUpMax(p)>0)data.setDirty();
                if(enabled(p,"auto_mine")&&p.tokens>=2&&PrisonItems.valid(player,player.getMainHandItem())) {
                    var mine=PrisonWorld.mineAt(player.blockPosition());
                    if(mine==null)return;
                    for(int i=0;i<64;i++) {
                        var pos=mine.position(p.autoCursor++%mine.volume());p.autoCursor%=mine.volume();
                        if(!PrisonWorld.canMine(player.level(),pos))continue;
                        if(MiningService.mine(player,pos,false))p.tokens-=2;
                        data.setDirty();break;
                    }
                }
            }catch(IllegalArgumentException ex){GameActions.tell(player,"Automation paused: "+ex.getMessage());p.enabledAutomation.clear();data.setDirty();}
    }
}
