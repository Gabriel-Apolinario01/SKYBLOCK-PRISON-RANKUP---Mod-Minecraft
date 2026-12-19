package br.com.prisonrankup.collection;

import br.com.prisonrankup.data.PrisonData;
import br.com.prisonrankup.game.PrisonItems;
import br.com.prisonrankup.world.PrisonWorld;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.bus.api.SubscribeEvent;
import java.util.*;

/** Species-specific miniature companions. Collection state is independent of visuals. */
public final class PetVisuals {
    private record Visual(String pet,net.minecraft.world.entity.Display.ItemDisplay entity,int model) {}
    private static final Map<MinecraftServer,Map<UUID,List<Visual>>> ACTIVE=new WeakHashMap<>();
    private static final Set<UUID> CREATING=new HashSet<>();
    @SubscribeEvent public static void join(EntityJoinLevelEvent event) {
        if(!event.getLevel().isClientSide()&&event.getEntity().getPersistentData().getBooleanOr("PrisonPetVisual",false)&&!CREATING.contains(event.getEntity().getUUID()))event.setCanceled(true);
    }
    public static void tick(MinecraftServer server) {
        if(server.getTickCount()%2!=0)return;
        var owners=ACTIVE.computeIfAbsent(server,s->new HashMap<>());
        owners.entrySet().removeIf(e->{var player=server.getPlayerList().getPlayer(e.getKey());if(player!=null&&player.isAlive()&&player.level().dimension().equals(PrisonWorld.KEY))return false;e.getValue().forEach(v->v.entity.discard());return true;});
        for(ServerPlayer player:server.getPlayerList().getPlayers()) {
            if(!player.isAlive()||!player.level().dimension().equals(PrisonWorld.KEY))continue;
            var p=PrisonData.get(player.level()).profile(player);
            var equipped=p.pets.stream().filter(pet->pet.equipped).toList();
            var visuals=owners.computeIfAbsent(player.getUUID(),id->new ArrayList<>());
            if(!visuals.stream().map(v->v.pet).toList().equals(equipped.stream().map(pet->pet.id).toList())||visuals.stream().anyMatch(v->v.entity.isRemoved())||!visuals.stream().map(v->v.model).toList().equals(equipped.stream().map(pet->PetCatalog.model(pet.kind,pet.rarity)).toList())) {
                visuals.forEach(v->v.entity.discard());visuals.clear();
                for(var pet:equipped) {
                    int model=PetCatalog.model(pet.kind,pet.rarity);var stack=new ItemStack(PrisonItems.PET_CHARM.get());br.com.prisonrankup.compat.ItemData.mutable(stack).putInt("CustomModelData",model);
                    var entity=net.minecraft.world.entity.EntityTypes.ITEM_DISPLAY.create(player.level(),net.minecraft.world.entity.EntitySpawnReason.COMMAND);if(entity==null)continue;
                    var tag=new net.minecraft.nbt.CompoundTag();tag.store("item",ItemStack.CODEC,player.registryAccess().createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE),stack);tag.putString("item_display","none");tag.putInt("teleport_duration",3);tag.putFloat("view_range",.75F);tag.putFloat("shadow_radius",.2F);tag.putFloat("shadow_strength",.4F);
                    var transform=new com.mojang.math.Transformation(new org.joml.Vector3f(),new org.joml.Quaternionf(),new org.joml.Vector3f(1.05F),new org.joml.Quaternionf());tag.put("transformation",com.mojang.math.Transformation.EXTENDED_CODEC.encodeStart(net.minecraft.nbt.NbtOps.INSTANCE,transform).result().orElseThrow());
                    br.com.prisonrankup.compat.EntityNbt.load(entity,tag);entity.snapTo(player.getX()+1,player.getY()+1.3,player.getZ(),player.getYRot(),0);entity.setNoGravity(true);entity.setInvulnerable(true);
                    entity.getPersistentData().putBoolean("PrisonPetVisual",true);entity.setCustomName(Component.literal(pet.name()));entity.setCustomNameVisible(false);
                    CREATING.add(entity.getUUID());try{if(player.level().addFreshEntity(entity))visuals.add(new Visual(pet.id,entity,model));}finally{CREATING.remove(entity.getUUID());}
                }
            }
            for(int i=0;i<visuals.size();i++) {
                double angle=Math.toRadians(player.getYRot()),side=i==0?-1.6:i==1?1.6:0,behind=i<2?.9:1.9;
                var entity=visuals.get(i).entity;
                entity.snapTo(player.getX()+Math.cos(angle)*side+Math.sin(angle)*behind,player.getY()+1.05+Math.sin(server.getTickCount()*.08+i)*.08,player.getZ()+Math.sin(angle)*side-Math.cos(angle)*behind,player.getYRot()+180,0);entity.setDeltaMovement(Vec3.ZERO);
                if(server.getTickCount()%20==0)entity.setCustomName(Component.literal(equipped.get(i).name()));
            }
        }
    }
}
