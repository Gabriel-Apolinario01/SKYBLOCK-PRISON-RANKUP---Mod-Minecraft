package br.com.prisonrankup.network;

import br.com.prisonrankup.PrisonRankup;
import br.com.prisonrankup.data.PrisonData;
import br.com.prisonrankup.game.GameActions;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import java.util.*;

public final class PrisonNetwork {
    private static final Map<UUID, Integer> SEQUENCE = new HashMap<>();
    private static int clientSequence;
    public record Choice(String label, String action, String argument,String tooltip,String icon,boolean enabled) {
        public Choice(String label,String action,String argument){this(label,action,argument,"","minecraft:book",true);}
    }
    public record View(String page, String title, List<String> lines, List<Choice> choices,
        String rank, int prestige, long money, long tokens, long gems, int pickaxeLevel, long used, long capacity, long nextCost,
        long pickaxeXp,long pickaxeStart,long pickaxeNext,String objective,Display display,String lastLoot,long cratesOpened) {}
    public record Display(String icon,int model,String rarity,int level,int prestige,long xp,long start,long next,String caption) {}
    public record Request(int sequence, String action, String argument) implements CustomPacketPayload {
        public static final Type<Request> TYPE = new Type<>(br.com.prisonrankup.compat.Ids.of(PrisonRankup.MODID, "request"));
        public static final StreamCodec<FriendlyByteBuf, Request> CODEC = StreamCodec.of(
            (buffer, request) -> { buffer.writeVarInt(request.sequence); buffer.writeUtf(request.action,32); buffer.writeUtf(request.argument,64); },
            buffer -> new Request(buffer.readVarInt(), buffer.readUtf(32), buffer.readUtf(64)));
        @Override public Type<Request> type() { return TYPE; }
    }
    public record State(String json, boolean open) implements CustomPacketPayload {
        public static final Type<State> TYPE = new Type<>(br.com.prisonrankup.compat.Ids.of(PrisonRankup.MODID, "state"));
        public static final StreamCodec<FriendlyByteBuf, State> CODEC = StreamCodec.of(
            (buffer, state) -> { buffer.writeUtf(state.json,262144); buffer.writeBoolean(state.open); },
            buffer -> new State(buffer.readUtf(262144), buffer.readBoolean()));
        @Override public Type<State> type() { return TYPE; }
    }
    public static void register(net.neoforged.bus.api.IEventBus bus) { bus.addListener(PrisonNetwork::payloads); }
    public record MiningGain(String item,long amount) implements CustomPacketPayload {
        public static final Type<MiningGain> TYPE=new Type<>(br.com.prisonrankup.compat.Ids.of(PrisonRankup.MODID,"mining_gain"));
        public static final StreamCodec<FriendlyByteBuf,MiningGain> CODEC=StreamCodec.of(
            (buffer,gain)->{buffer.writeUtf(gain.item,128);buffer.writeVarLong(gain.amount);},
            buffer->new MiningGain(buffer.readUtf(128),buffer.readVarLong()));
        @Override public Type<MiningGain> type(){return TYPE;}
    }
    private static void payloads(RegisterPayloadHandlersEvent event) {
        var registrar=event.registrar("8");
        registrar.playToServer(Request.TYPE,Request.CODEC,(request,context)->{
            // NeoForge dispatches this handler on the main server thread.
            if (!(context.player() instanceof ServerPlayer player) || request.sequence<1 || !player.isAlive()) return;
            int previous=SEQUENCE.getOrDefault(player.getUUID(),0);
            if(request.sequence<=previous)return;
            SEQUENCE.put(player.getUUID(),request.sequence);
            GameActions.execute(player,request.action,request.argument);
        });
        registrar.playToClient(State.TYPE,State.CODEC);
        registrar.playToClient(MiningGain.TYPE,MiningGain.CODEC);
    }
    public static void request(String action, String argument) { net.neoforged.neoforge.client.network.ClientPacketDistributor.sendToServer(new Request(++clientSequence,action,argument)); }
    public static void send(ServerPlayer player, View view, boolean open) {
        if(player instanceof net.neoforged.neoforge.common.util.FakePlayer)return;
        PacketDistributor.sendToPlayer(player,new State(PrisonData.JSON.toJson(view),open));
    }
    public static void logout(ServerPlayer player) { SEQUENCE.remove(player.getUUID()); GameActions.logout(player);br.com.prisonrankup.game.SaleConfirmation.logout(player.getUUID()); }
}
