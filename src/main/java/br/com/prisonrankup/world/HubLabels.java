package br.com.prisonrankup.world;

import br.com.prisonrankup.npc.NpcServices;
import java.nio.charset.StandardCharsets;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;

/** Stable text-display entities attached to framed signboards, never one copy per visit. */
public final class HubLabels {
    public static String service(String id){return switch(id){case "mines"->"MINES";case "shop"->"SHOP";case "supplies"->"STORAGE";case "rankup"->"RANK UP";case "enchants"->"ENCHANTMENTS";case "pickaxe"->"MINER'S GUILD";case "swords"->"SWORDSMITH";case "backpack"->"BACKPACK";default->id.toUpperCase(Locale.ROOT);};}
    public static void tick(ServerLevel level){
        for(String removed:NpcServices.REMOVED){var obsolete=level.getEntity(UUID.nameUUIDFromBytes(("prisonrankup:label:service_"+removed).getBytes(StandardCharsets.UTF_8)));if(obsolete instanceof Display.TextDisplay)obsolete.discard();}
        for(var s:NpcServices.ALL)if(level.isPositionEntityTicking(s.pos()))label(level,"service_"+s.id(),service(s.id()),s.pos().relative(s.front(),4).above(12),s.yaw(),4.5F);
        label(level,"deep_prison","SKY PRISON",new BlockPos(0,92,-35),0,4.5F);
        label(level,"mine_entrance","MINES",new BlockPos(49,90,0),90,4.5F);
        for(var player:level.players()){
            var p=br.com.prisonrankup.data.PrisonData.get(level).profile(player);
            if(PrisonWorld.newArena(p.plotId))label(level,"boss_"+p.plotId,"BOSS",new BlockPos(58,89,PrisonWorld.plotBaseZ(p.plotId)),90,3F);
        }
    }
    private static void label(ServerLevel level,String id,String text,BlockPos pos,float yaw,float scale){
        if(!level.hasChunkAt(pos))return;
        UUID uuid=UUID.nameUUIDFromBytes(("prisonrankup:label:"+id).getBytes(StandardCharsets.UTF_8));
        var existing=level.getEntity(uuid);
        int revision=id.equals("deep_prison")?3:2;
        if(existing!=null&&(!(existing instanceof Display.TextDisplay)||existing.getPersistentData().getIntOr("DeepLabelRevision",0)==revision))return;
        var display=existing instanceof Display.TextDisplay d?d:net.minecraft.world.entity.EntityTypes.TEXT_DISPLAY.create(level,net.minecraft.world.entity.EntitySpawnReason.COMMAND);if(display==null)return;
        CompoundTag tag=new CompoundTag();tag.store("text",net.minecraft.network.chat.ComponentSerialization.CODEC,level.registryAccess().createSerializationContext(NbtOps.INSTANCE),Component.literal(text).withStyle(net.minecraft.ChatFormatting.BOLD,net.minecraft.ChatFormatting.GOLD));
        tag.putInt("line_width",512);tag.putInt("background",0);tag.putBoolean("shadow",true);tag.putFloat("view_range",2F);tag.putString("billboard","fixed");tag.putString("alignment","center");
        var transform=new com.mojang.math.Transformation(new org.joml.Vector3f(),new org.joml.Quaternionf(),new org.joml.Vector3f(scale),new org.joml.Quaternionf());
        tag.put("transformation",com.mojang.math.Transformation.EXTENDED_CODEC.encodeStart(NbtOps.INSTANCE,transform).result().orElseThrow());
        var brightness=new CompoundTag();brightness.putInt("block",15);brightness.putInt("sky",15);tag.put("brightness",brightness);
        br.com.prisonrankup.compat.EntityNbt.load(display,tag);display.setUUID(uuid);display.snapTo(pos.getX()+.5,pos.getY(),pos.getZ()+.5,yaw,0);display.setInvulnerable(true);display.getPersistentData().putInt("DeepLabelRevision",revision);if(existing==null)level.addFreshEntity(display);
    }
}
