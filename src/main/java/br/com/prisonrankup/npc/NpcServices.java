package br.com.prisonrankup.npc;

import br.com.prisonrankup.PrisonRankup;
import br.com.prisonrankup.world.PrisonWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.npc.villager.*;
import net.neoforged.neoforge.registries.*;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.bus.api.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

public final class NpcServices {
    private static final int LAYOUT=7;
    public record Service(String id,String name,String page,BlockPos pos,net.minecraft.resources.ResourceKey<VillagerProfession> profession,net.minecraft.resources.ResourceKey<VillagerType> skin) {
        public UUID uuid(){return UUID.nameUUIDFromBytes(("prisonrankup:npc:"+id).getBytes(StandardCharsets.UTF_8));}
        public net.minecraft.core.Direction front(){if(isCurrent())return net.minecraft.core.Direction.fromYRot(yaw());return (pos.getZ()==-19||pos.getZ()==-34)?net.minecraft.core.Direction.SOUTH:(pos.getZ()==12||pos.getZ()==34)?net.minecraft.core.Direction.NORTH:pos.getX()<0?net.minecraft.core.Direction.EAST:net.minecraft.core.Direction.WEST;}
        private boolean isCurrent(){return !REMOVED.contains(id)&&br.com.prisonrankup.world.SchematicCatalog.npc(id).equals(pos);}
        public BlockPos visitor(){return isCurrent()?br.com.prisonrankup.world.SchematicCatalog.visitor(id):pos.relative(front(),3);}
        public float yaw(){return isCurrent()?br.com.prisonrankup.world.SchematicCatalog.npcYaw(id):front().toYRot();}
    }
    public static final List<Service> LEGACY=List.of(
        s("mines","Mine Foreman","mines",24,-6,VillagerProfession.TOOLSMITH,VillagerType.TAIGA),
        s("rankup","Rank Master","rankup",20,-19,VillagerProfession.CARTOGRAPHER,VillagerType.PLAINS),
        s("shop","Shop Merchant","shop",12,-19,VillagerProfession.LEATHERWORKER,VillagerType.SAVANNA),
        s("supplies","Storage Keeper","supplies",4,-19,VillagerProfession.BUTCHER,VillagerType.DESERT),
        s("crates","Crate Keeper","crates",-4,-19,VillagerProfession.CLERIC,VillagerType.SWAMP),
        s("quests","Quest Master","quests",-12,-19,VillagerProfession.LIBRARIAN,VillagerType.SNOW),
        s("prestige","Prestige Master","prestige",-20,-19,VillagerProfession.CARTOGRAPHER,VillagerType.JUNGLE),
        s("enchants","Enchantment Guide","enchants",-22,-6,VillagerProfession.CLERIC,VillagerType.TAIGA),
        s("pickaxe","Mining Guide","pickaxe",-22,0,VillagerProfession.TOOLSMITH,VillagerType.SAVANNA),
        s("swords","Swordsmith","swords",-22,6,VillagerProfession.WEAPONSMITH,VillagerType.DESERT),
        s("pets","Pet Tamer","pets",-15,12,VillagerProfession.SHEPHERD,VillagerType.JUNGLE),
        s("farms","Farmer","farms",-7,12,VillagerProfession.FARMER,VillagerType.PLAINS),
        s("bosses","Boss Master","bosses",7,12,VillagerProfession.ARMORER,VillagerType.SNOW),
        s("spawners","Spawner Master","spawners",15,12,VillagerProfession.MASON,VillagerType.SWAMP),
        s("plot","Plot Keeper","plots",24,6,VillagerProfession.FISHERMAN,VillagerType.TAIGA));
    public static final List<Service> REVISION8=createServices();
    public static final List<Service> REVISION9=REVISION8.stream().filter(s->!Set.of("mines","supplies","pickaxe","swords").contains(s.id()))
        .map(s->s.id().equals("backpack")?new Service(s.id(),s.name(),s.page(),new BlockPos(40,80,-16),s.profession(),s.skin()):s).toList();
    public static final java.util.Set<String> REMOVED=java.util.Set.of("mines","supplies","pickaxe","swords","enchants","prestige");
    public static final List<Service> ALL=schematicServices();
    private static List<Service> schematicServices(){
        var result=new ArrayList<Service>();
        for(var old:REVISION8)if(!REMOVED.contains(old.id())) {
            String page=switch(old.id()){case "pets"->"pet_shop";case "enchants"->"enchanter";default->old.page();};
            String name=switch(old.id()){case "enchants"->"Enchanter";case "plot"->"Plot Manager";default->old.name();};
            result.add(new Service(old.id(),name,page,br.com.prisonrankup.world.SchematicCatalog.npc(old.id()),old.profession(),old.skin()));
        }
        result.add(new Service("blacksmith","Blacksmith","blacksmith",br.com.prisonrankup.world.SchematicCatalog.npc("blacksmith"),VillagerProfession.ARMORER,VillagerType.PLAINS));
        result.add(new Service("archer","Archer","archer",br.com.prisonrankup.world.SchematicCatalog.npc("archer"),VillagerProfession.FLETCHER,VillagerType.TAIGA));
        return List.copyOf(result);
    }
    private static List<Service> createServices(){
        int[][] positions={{40,-16},{36,-34},{18,-34},{0,-34},{-18,-34},{-36,-34},{-40,-16},{-40,0},{-40,16},{-36,34},{-18,34},{0,34},{18,34},{36,34},{40,16}};
        var result=new ArrayList<Service>();for(int i=0;i<LEGACY.size();i++){var old=LEGACY.get(i);String page=switch(old.id){case "supplies"->"storage_guide";case "pickaxe"->"mining_guide";case "enchants"->"enchantment_guide";default->old.page;};result.add(new Service(old.id,old.name,page,new BlockPos(positions[i][0],80,positions[i][1]),old.profession,old.skin));}
        result.add(s("backpack","Backpack Keeper","backpack",40,0,VillagerProfession.LEATHERWORKER,VillagerType.PLAINS));return List.copyOf(result);
    }
    private static Service s(String id,String name,String page,int x,int z,net.minecraft.resources.ResourceKey<VillagerProfession> job,net.minecraft.resources.ResourceKey<VillagerType> type){return new Service(id,name,page,new BlockPos(x,80,z),job,type);}
    private static final DeferredRegister<EntityType<?>> TYPES=DeferredRegister.create(net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE,PrisonRankup.MODID);
    public static final java.util.function.Supplier<EntityType<ServiceNpc>> TYPE=TYPES.register("service_npc",()->EntityType.Builder.of(ServiceNpc::new,MobCategory.CREATURE).sized(.6F,1.95F).clientTrackingRange(8).build(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.ENTITY_TYPE,br.com.prisonrankup.compat.Ids.of("prisonrankup:service_npc"))));
    public static void register(IEventBus bus){TYPES.register(bus);bus.addListener((EntityAttributeCreationEvent e)->e.put(TYPE.get(),Villager.createAttributes().build()));net.neoforged.neoforge.common.NeoForge.EVENT_BUS.register(NpcServices.class);}
    public static Service find(String id){return ALL.stream().filter(s->s.id.equals(id)).findFirst().orElse(null);}
    public static boolean near(ServerPlayer p,String id){var s=find(id);return s!=null&&p.level().dimension().equals(PrisonWorld.KEY)&&p.distanceToSqr(s.pos().getX()+.5,s.pos().getY(),s.pos().getZ()+.5)<=36;}
    public static void visit(ServerPlayer player,String id){var s=find(id);if(s==null)throw new IllegalArgumentException("Unknown service.");PrisonWorld.goService(player,s.visitor());}
    @SubscribeEvent public static void join(EntityJoinLevelEvent e){if(!e.getLevel().isClientSide()&&e.getEntity() instanceof ServiceNpc npc){var s=find(npc.getPersistentData().getStringOr("PrisonService",""));if(s==null||!s.uuid().equals(npc.getUUID())||npc.getPersistentData().getIntOr("PrisonLayout",0)!=LAYOUT)e.setCanceled(true);}}
    public static void tick(MinecraftServer server) {
        if(server.getTickCount()%20!=0||!PrisonWorld.isHubReady(server))return;
        var level=PrisonWorld.level(server);
        for(var old:REVISION8)if(REMOVED.contains(old.id())){var obsolete=level.getEntity(old.uuid());if(obsolete instanceof ServiceNpc)obsolete.discard();}

        for(var s:ALL) {
            if(!level.isPositionEntityTicking(s.pos))continue;
            var entity=level.getEntity(s.uuid());
            if(entity==null) {
                var npc=TYPE.get().create(level,net.minecraft.world.entity.EntitySpawnReason.COMMAND);if(npc==null)continue;
                npc.setUUID(s.uuid());npc.getPersistentData().putInt("PrisonLayout",LAYOUT);npc.getPersistentData().putString("PrisonService",s.id);
                npc.setVillagerData(new VillagerData(net.minecraft.core.registries.BuiltInRegistries.VILLAGER_TYPE.getOrThrow(s.skin),level.registryAccess().getOrThrow(s.profession),Math.min(5,1+ALL.indexOf(s)%5)));
                npc.setCustomName(Component.literal(s.name));npc.setCustomNameVisible(true);
                npc.snapTo(s.pos.getX()+.5,s.pos.getY(),s.pos.getZ()+.5,s.yaw(),0);level.addFreshEntity(npc);entity=npc;
            }
            entity.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
            entity.setCustomName(Component.literal(s.name));
            if(entity.distanceToSqr(s.pos.getX()+.5,s.pos.getY(),s.pos.getZ()+.5)>.1)entity.teleportTo(s.pos.getX()+.5,s.pos.getY(),s.pos.getZ()+.5);
            entity.setYRot(s.yaw());entity.setYHeadRot(s.yaw());if(entity instanceof LivingEntity living)living.setYBodyRot(s.yaw());
            if(server.getTickCount()%60==0)level.sendParticles(ParticleTypes.HAPPY_VILLAGER,s.pos.getX()+.5,s.pos.getY()+2.2,s.pos.getZ()+.5,2,.15,.1,.15,.01);
        }
    }
}
