package br.com.prisonrankup.game;

import java.util.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/** Batch real Backpack deltas, including Fortune and automatic mining, four times per second. */
public final class MiningNotices {
    private static final Map<MinecraftServer,Map<UUID,Map<String,Long>>> PENDING=new WeakHashMap<>();
    public static void add(ServerPlayer player,String item,long count) {
        if(count<=0||player instanceof net.neoforged.neoforge.common.util.FakePlayer)return;
        var items=PENDING.computeIfAbsent(player.level().getServer(),s->new HashMap<>())
            .computeIfAbsent(player.getUUID(),p->new LinkedHashMap<>());
        if(items.size()<32||items.containsKey(item))items.merge(item,count,Math::addExact);
    }
    public static void tick(MinecraftServer server) {
        if(server.getTickCount()%5!=0)return;
        var players=PENDING.remove(server);if(players==null)return;
        players.forEach((id,items)->{
            var player=server.getPlayerList().getPlayer(id);
            if(player!=null)items.forEach((item,count)->net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(player,
                new br.com.prisonrankup.network.PrisonNetwork.MiningGain(item,count)));
        });
    }
}
