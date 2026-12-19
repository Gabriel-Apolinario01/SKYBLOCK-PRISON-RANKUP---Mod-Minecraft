package br.com.prisonrankup.boss;

import br.com.prisonrankup.PrisonRankup;
import br.com.prisonrankup.core.PlayerProfile;
import br.com.prisonrankup.core.Economy;
import br.com.prisonrankup.data.PrisonData;
import br.com.prisonrankup.world.PrisonWorld;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;


import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.minecraft.core.registries.BuiltInRegistries;
import java.util.function.Supplier;

import java.util.List;
import java.util.UUID;

/** All gameplay decisions happen on the integrated server thread. */
public final class BossManager {
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(PrisonRankup.MODID);
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE, PrisonRankup.MODID);
    public static final java.util.function.Supplier<Item> GOBLIN_KING_TICKET = ITEMS.registerItem("goblin_king_ticket", props->new TicketItem("goblin_king",props));
    public static final java.util.function.Supplier<Item> GOBLIN_SLAYER = ITEMS.registerItem("goblin_slayer", SlayerItem::new);
    public static final java.util.function.Supplier<EntityType<GoblinKingEntity>> GOBLIN_KING = ENTITIES.register("goblin_king",
            () -> EntityType.Builder.of(GoblinKingEntity::new, MobCategory.CREATURE).sized(0.6F, 1.95F)
                    .clientTrackingRange(8).build(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.ENTITY_TYPE,br.com.prisonrankup.compat.Ids.of(PrisonRankup.MODID + ":goblin_king"))));
    private static final java.util.Map<String,java.util.function.Supplier<Item>> TICKETS=new java.util.LinkedHashMap<>();
    static {for(var kind:BossCatalog.ALL)if(!kind.id().equals("goblin_king"))TICKETS.put(kind.id(),ITEMS.registerItem(kind.id()+"_ticket",props->new TicketItem(kind.id(),props)));}
    public static Item ticket(String id){return id.equals("goblin_king")?GOBLIN_KING_TICKET.get():TICKETS.get(id).get();}
    public static boolean isTicket(ItemStack stack){return stack.getItem() instanceof TicketItem;}
    public static final java.util.function.Supplier<EntityType<DamageNumberEntity>> DAMAGE_NUMBER=ENTITIES.register("damage_number",()->EntityType.Builder.of(DamageNumberEntity::new,MobCategory.MISC).sized(.1F,.1F).clientTrackingRange(6).updateInterval(2).build(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.ENTITY_TYPE,br.com.prisonrankup.compat.Ids.of("prisonrankup:damage_number"))));
    private static final String BOSS_ID = "PrisonBossId";
    private static final String CHEST_ID = "PrisonBossLootId";
    private BossManager() {}

    public static void register(IEventBus modBus) {
        ITEMS.register(modBus);
        ENTITIES.register(modBus);
        modBus.addListener(BossManager::attributes);
        NeoForge.EVENT_BUS.register(BossManager.class);
    }
    private static void attributes(EntityAttributeCreationEvent event) {
        event.put(GOBLIN_KING.get(), Zombie.createAttributes().build());
        event.put(DAMAGE_NUMBER.get(),net.minecraft.world.entity.LivingEntity.createLivingAttributes().build());
    }
    public static void giveStarter(ServerPlayer player) {
        var profile=PrisonData.get(player.level()).profile(player);
        if(profile.rank<2||profile.cratesOpened<1)return;
        BossSavedData data = BossSavedData.get(player.level().getServer());
        int flags = data.ledger.starter.getOrDefault(player.getUUID(), 0);
        flags |= 1; // Main sword is supplied once and evolves through its own menu.
        if ((flags & 2) == 0 && insertWhole(player, new ItemStack(GOBLIN_KING_TICKET.get()))) flags |= 2;
        if (data.ledger.starter.getOrDefault(player.getUUID(), 0) != flags) {
            data.ledger.starter.put(player.getUUID(), flags);
            data.setDirty();
        }
    }
    public static boolean summon(ServerPlayer player) {return summon(player,null);}
    public static boolean summon(ServerPlayer player,String requested) {
        ServerLevel level = PrisonWorld.level(player.level().getServer());
        PrisonData prison = PrisonData.get(player.level());
        PlayerProfile profile = prison.profile(player);
        if (!profile.initialized || level == null || player.level() != level || player.isSpectator()
                || !PrisonWorld.isArenaReady(player.level().getServer(), profile.plotId)
                || !PrisonWorld.isBossArea(player.blockPosition(), profile.plotId))
            return fail(player, "Summon inside your Plot's Boss Arena.");
        BossSavedData data = BossSavedData.get(player.level().getServer());
        if (data.ledger.pending(player.getUUID()) != null)
            return fail(player, "Defeat your active Boss or claim its loot chest first.");
        BlockPos spawn = PrisonWorld.bossSpawn(profile.plotId);
        BlockPos chest = chestPos(profile.plotId);
        // The supplied entrance marker is inside the arena; tickets work throughout its protected interior.
        if (!level.isEmptyBlock(spawn) || !level.isEmptyBlock(spawn.above()) || !level.isEmptyBlock(chest))
            return fail(player, "Clear the arena and loot chest space. Your ticket was kept.");
        int slot = ticketSlot(player,requested);
        if (slot < 0) return fail(player, "You need a Boss Ticket in your inventory.");
        var kind=BossCatalog.ALL.stream().filter(k->player.getInventory().getItem(slot).is(ticket(k.id()))).findFirst().orElseThrow();
        if(!BossCatalog.unlocked(profile,kind))return fail(player,"Ticket kept. Requires Rank "+br.com.prisonrankup.core.Balance.rankName(kind.rank())+" / Prestige "+kind.prestige()+".");
        GoblinKingEntity boss = GOBLIN_KING.get().create(level,net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        if (boss == null) return fail(player, "The Boss could not spawn. Your ticket was kept.");
        UUID id = UUID.randomUUID();
        BossLedger.Encounter encounter = data.ledger.create(id, player.getUUID(), profile.plotId,kind.id(),Math.min(profile.bossTrialTier,BossTrials.unlocked(profile)),profile.swords.get(profile.mainSwordId));
        if (encounter == null) return fail(player, "Your Plot already has an active encounter.");
        encounter.arenaRevision=10;
        configure(boss, encounter);
        // Entity join validation can now find the ledger. Consume only after successful spawn.
        if (!level.addFreshEntity(boss)) {
            data.ledger.encounters.remove(id);
            return fail(player, "The Boss could not spawn. Your ticket is still in your inventory.");
        }
        player.getInventory().getItem(slot).shrink(1);
        player.getInventory().setChanged();
        data.setDirty();
        player.sendSystemMessage(Component.literal(kind.name()+" summoned! Avoid the attack circle. Recommended sword: "+br.com.prisonrankup.equipment.EquipmentRules.SWORDS[kind.swordTier()]+" Lv"+kind.swordLevel()+".")
                .withStyle(ChatFormatting.GREEN));
        level.playSound(null, spawn, SoundEvents.ZOMBIE_AMBIENT, SoundSource.HOSTILE, 0.7F, 0.8F);
        return true;
    }
    private static void configure(GoblinKingEntity boss, BossLedger.Encounter encounter) {
        BlockPos spawn = encounterSpawn(encounter);
        boss.setUUID(encounter.id);
        boss.getPersistentData().store(BOSS_ID,net.minecraft.core.UUIDUtil.CODEC,encounter.id);
        var kind=BossCatalog.get(encounter.kind);boss.form(kind.id());boss.finishing(encounter.state==BossLedger.State.DYING);
        boss.setCustomName(Component.literal(kind.name()+" • "+(encounter.trialTier>0?"Trial "+encounter.trialTier:kind.rarity())).withStyle(ChatFormatting.GOLD));
        boss.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(encounter.maxHealth);
        boss.maximum(encounter.maxHealth);boss.setHealth(Math.max(1,encounter.health));boss.healthBar(encounter.health);
        boss.setCustomNameVisible(true);
        boss.setNoAi(true);
        boss.setNoGravity(true);
        boss.setInvulnerable(true);
        boss.setPersistenceRequired();
        boss.setBaby(false);
        boss.setCanPickUpLoot(false);
        boss.setItemSlot(EquipmentSlot.HEAD, new ItemStack(kind.rank()<6?Items.GOLDEN_HELMET:kind.rank()<13?Items.IRON_HELMET:Items.NETHERITE_HELMET));
        boss.setDropChance(EquipmentSlot.HEAD, 0);
        boss.snapTo(spawn.getX() + 0.5, spawn.getY(), spawn.getZ() + 0.5, 180, 0);
    }
    private static BossLedger.Encounter encounter(Entity entity) {
        if (!(entity instanceof GoblinKingEntity) || !(entity.level() instanceof ServerLevel level)
                || level.dimension() != PrisonWorld.KEY || !entity.getPersistentData().read(BOSS_ID,net.minecraft.core.UUIDUtil.CODEC).isPresent()) return null;
        UUID id = entity.getPersistentData().read(BOSS_ID,net.minecraft.core.UUIDUtil.CODEC).orElseThrow();
        BossLedger.Encounter e = BossSavedData.get(level.getServer()).ledger.encounters.get(id);
        return e != null && entity.getUUID().equals(id) ? e : null;
    }
    @SubscribeEvent public static void attack(AttackEntityEvent event) {
        if (!(event.getTarget() instanceof GoblinKingEntity)) return;
        event.setCanceled(true);
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        BossLedger.Encounter e = encounter(event.getTarget());
        if (e == null || e.state != BossLedger.State.ACTIVE) return;
        if (!e.owner.equals(player.getUUID())) { fail(player, "This Boss belongs to another Plot."); return; }
        if (player.isSpectator() || !player.isAlive() || player.level() != event.getTarget().level()
                || !PrisonWorld.isBossArea(player.blockPosition(), e.plot)
                || player.distanceToSqr(event.getTarget()) > 36) {
            fail(player, "Move closer to your Boss inside the arena."); return;
        }
        var sword=br.com.prisonrankup.equipment.EquipmentItems.held(player);
        if(sword==null){fail(player,"Hold your Sky Prison sword.");return;}
        long tick=player.level().getGameTime();if(tick-e.lastHitTick<10)return;
        var kind=BossCatalog.get(e.kind);
        float amount=BossTrials.hit(sword,e.health);
        float remaining=Math.max(0,e.health-amount);
        var prison=PrisonData.get(player.level());var profile=prison.profile(player);
        if(remaining==0&&(profile.bossKills==br.com.prisonrankup.core.Balance.MAX_AMOUNT||profile.swordKills==br.com.prisonrankup.core.Balance.MAX_AMOUNT||sword.kills==br.com.prisonrankup.core.Balance.MAX_AMOUNT||sword.xp>br.com.prisonrankup.core.Balance.MAX_AMOUNT-181)) {fail(player,"Statistics limit reached. Your encounter was kept.");return;}
        e.lastHitTick=tick;e.health=remaining;
        var boss=(GoblinKingEntity)event.getTarget();var level=player.level();
        level.broadcastEntityEvent(boss,(byte)2);boss.hurtMarked=true;boss.healthBar(e.health);
        level.sendParticles(ParticleTypes.CRIT,boss.getX(),boss.getY()+1,boss.getZ(),14,.4,.5,.4,.08);
        level.playSound(null,boss.blockPosition(),SoundEvents.PLAYER_ATTACK_CRIT,SoundSource.PLAYERS,.8F,1.3F);
        var number=DAMAGE_NUMBER.get().create(level,net.minecraft.world.entity.EntitySpawnReason.COMMAND);if(number!=null){number.setCustomName(Component.literal("−"+(int)Math.ceil(amount)).withStyle(ChatFormatting.RED));number.snapTo(boss.getX(),boss.getY()+2.2,boss.getZ(),0,0);level.addFreshEntity(number);}
        BossSavedData data=BossSavedData.get(player.level().getServer());
        if(e.health<=0&&data.ledger.beginDefeat(e.id,player.getUUID())){
            profile.bossKills++;br.com.prisonrankup.core.ActiveContracts.record(profile,"boss",e.kind);if(profile.activeCosmetic.equals("kill_void"))level.sendParticles(ParticleTypes.REVERSE_PORTAL,boss.getX(),boss.getY()+1,boss.getZ(),48,1,1,1,.1);br.com.prisonrankup.equipment.EquipmentCombat.reward(player,100);boss.finishing(true);
            player.sendOverlayMessage(Component.literal("Boss defeated! Preparing loot...").withStyle(ChatFormatting.GOLD));
        }else if(sword.xp<br.com.prisonrankup.core.Balance.MAX_AMOUNT-2){br.com.prisonrankup.equipment.EquipmentCombat.gainXp(profile,sword,1);br.com.prisonrankup.equipment.EquipmentItems.update(player.getMainHandItem(),sword);}
        prison.setDirty();data.setDirty();
    }
    public static void entityTick(GoblinKingEntity boss) {
        BossLedger.Encounter e=encounter(boss);if(e==null)return;
        var level=(ServerLevel)boss.level();var data=BossSavedData.get(level.getServer());var kind=BossCatalog.get(e.kind);
        boss.form(e.kind);boss.maximum(e.maxHealth);boss.healthBar(e.health);boss.finishing(e.state==BossLedger.State.DYING);
        if(e.state==BossLedger.State.DYING){
            e.deathTicks++;data.setDirty();
            if(e.deathTicks%3==0)level.sendParticles(ParticleTypes.END_ROD,boss.getX(),boss.getY()+1,boss.getZ(),8,.6,.6,.6,.02);
            if(e.deathTicks>=30&&data.ledger.finishDefeat(e.id)){
                level.sendParticles(ParticleTypes.EXPLOSION_EMITTER,boss.getX(),boss.getY()+1,boss.getZ(),1,0,0,0,0);
                level.playSound(null,boss.blockPosition(),SoundEvents.GENERIC_EXPLODE.value(),SoundSource.HOSTILE,.7F,1.3F);
                boss.discard();ensureChest(level,e);
            }
            return;
        }
        if(e.state!=BossLedger.State.ACTIVE)return;
        var owner=level.getPlayerByUUID(e.owner);
        if(owner==null||!owner.isAlive()||owner.isSpectator()||!PrisonWorld.isBossArea(owner.blockPosition(),e.plot))return;
        e.attackTicks++;data.setDirty();
        boolean ring=e.trialTier>0&&e.attackCycles%2==1;double radius=e.health<e.maxHealth/2?3.4:2.7;
        if(e.attackTicks>=60&&e.attackTicks%5==0){
            for(int i=0;i<24;i++){double a=Math.PI*2*i/24;level.sendParticles(ParticleTypes.FLAME,boss.getX()+Math.cos(a)*(ring?6:radius),boss.getY()+.1,boss.getZ()+Math.sin(a)*(ring?6:radius),1,0,0,0,0);}
            if(e.attackTicks==60){boss.swing(InteractionHand.MAIN_HAND,true);level.playSound(null,boss.blockPosition(),SoundEvents.NOTE_BLOCK_BELL.value(),SoundSource.HOSTILE,.8F,.7F);owner.sendOverlayMessage(Component.literal(ring?"Shockwave! Stay close to the Boss!":"Danger! Leave the attack circle!").withStyle(ChatFormatting.RED));}
        }
        if(e.attackTicks>=80){e.attackTicks=0;e.attackCycles=(e.attackCycles+1)%4;double distance=owner.distanceToSqr(boss);float damage=kind.damage()*(1+e.trialTier*.15F);if(ring?distance>radius*radius&&distance<36:distance<radius*radius){owner.hurtOrSimulate(level.damageSources().mobAttack(boss),damage);owner.knockback(.35,boss.getX()-owner.getX(),boss.getZ()-owner.getZ(),level.damageSources().mobAttack(boss),damage);}level.playSound(null,boss.blockPosition(),SoundEvents.PLAYER_ATTACK_SWEEP,SoundSource.HOSTILE,.8F,.8F);}
    }
    @SubscribeEvent public static void protectBoss(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof GoblinKingEntity) event.setCanceled(true);
    }
    @SubscribeEvent public static void join(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof GoblinKingEntity)) return;
        BossLedger.Encounter e = encounter(event.getEntity());
        if (e == null || (e.state != BossLedger.State.ACTIVE&&e.state!=BossLedger.State.DYING)) event.setCanceled(true);
    }
    public static boolean claim(ServerPlayer player) {
        BossSavedData data = BossSavedData.get(player.level().getServer());
        BossLedger.Encounter e = data.ledger.pending(player.getUUID());
        if (e == null || e.state != BossLedger.State.LOOT) return fail(player, "You have no unclaimed Boss Loot Chest.");
        if (player.isSpectator() || !player.isAlive() || player.level().dimension() != PrisonWorld.KEY
                || player.distanceToSqr(Vec3.atCenterOf(chestPos(e))) > 36)
            return fail(player, "Move within 6 blocks of your Boss Loot Chest.");
        PrisonData prison = PrisonData.get(player.level());
        PlayerProfile profile = prison.profile(player);
        if (profile.plotId != e.plot) return fail(player, "This chest belongs to another Plot.");
        var kind=BossCatalog.get(e.kind);var next=BossCatalog.next(kind);String nextTicket=BossCatalog.ticketId(next);
        boolean first=!profile.bossFirstClears.contains(kind.id())&&!next.id().equals(kind.id());
        String extraKey=BossTrials.extraKey(e);int extraCount=extraKey.isEmpty()?0:profile.keys.getOrDefault(extraKey,0);
        int pending=profile.pendingItems.getOrDefault(nextTicket,0);
        int spawners=profile.spawnerItems.getOrDefault(kind.spawner(),0),bossKeys=profile.keys.getOrDefault("boss",0);
        if(first&&pending==Integer.MAX_VALUE||extraCount==Integer.MAX_VALUE||spawners==Integer.MAX_VALUE||bossKeys==Integer.MAX_VALUE||profile.bossEssence>br.com.prisonrankup.core.Balance.MAX_AMOUNT-kind.essence())return fail(player,"Make room for rewards. Your loot is safe.");
        if (!e.reward.fits(profile.money, profile.tokens, profile.gems))
            return fail(player, "A currency balance would exceed its limit. Your reward stays in the chest.");
        ItemStack iron = new ItemStack(Items.IRON_INGOT, e.reward.iron());
        if (!canFit(player, iron)) return fail(player, "Make room in your inventory. All loot is safely stored.");
        // Economy validates lifetime counters as well as balances before any mutation.
        // Single server thread: nothing can claim this encounter between validation and transition.
        long moneyBefore=profile.money,tokensBefore=profile.tokens;
        try { Economy.earnedReward(profile, e.reward.money(), e.reward.tokens(), e.reward.gems()); }
        catch (IllegalArgumentException ex) { return fail(player, "Reward kept: " + ex.getMessage()); }
        data.ledger.claim(e.id, player.getUUID());
        profile.spawnerItems.put(kind.spawner(),spawners+1);profile.keys.put("boss",bossKeys+1);profile.bossEssence+=kind.essence();if(first)profile.pendingItems.put(nextTicket,pending+1);profile.bossFirstClears.add(kind.id());if(!extraKey.isEmpty())profile.keys.put(extraKey,extraCount+1);
        if (!iron.isEmpty()) player.getInventory().add(iron);
        player.getInventory().setChanged();
        prison.setDirty();
        data.setDirty();
        removeChest(player.level(), e);
        if(e.arenaRevision<8)PrisonWorld.finishLegacyArena(player.level().getServer(),e.plot);
        player.sendSystemMessage(Component.literal("Boss loot claimed: +" + (profile.money-moneyBefore) + " Money, +"
                + (profile.tokens-tokensBefore) + " Tokens, +" + e.reward.gems() + " Gem"
                + ", +1 "+br.com.prisonrankup.spawner.SpawnerRules.type(kind.spawner()).name()+", +1 Boss Key, +"+kind.essence()+" essence"+(first?" and first-clear Ticket "+next.name():"")+(extraKey.isEmpty()?"":", +1 "+br.com.prisonrankup.collection.DeepCrates.name(extraKey)+" Key")
                + (e.reward.iron() > 0 ? ", +" + e.reward.iron() + " iron ingots." : "."))
                .withStyle(ChatFormatting.GREEN));
        return true;
    }
    @SubscribeEvent(priority = EventPriority.HIGHEST) public static void useChest(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        BossLedger.Encounter e = atChest(level, event.getPos());
        if (e == null) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (event.getHand() != InteractionHand.MAIN_HAND || !(event.getEntity() instanceof ServerPlayer player)) return;
        if (!e.owner.equals(player.getUUID())) { fail(player, "Only the owner can claim this Boss Loot Chest."); return; }
        claim(player);
    }
    @SubscribeEvent(priority = EventPriority.HIGHEST) public static void breakChest(net.neoforged.neoforge.event.level.block.BreakBlockEvent event) {
        if (event.getLevel() instanceof ServerLevel level && atChest(level, event.getPos()) != null) {
            event.setCanceled(true);
            if (event.getPlayer() instanceof ServerPlayer player) fail(player, "Your loot is protected. Right-click the chest to claim it.");
        }
    }
    @SubscribeEvent public static void explosion(ExplosionEvent.Detonate event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        event.getAffectedBlocks().removeIf(pos -> atChest(level, pos) != null);
    }
    private static BossLedger.Encounter atChest(ServerLevel level, BlockPos pos) {
        if (level.dimension() != PrisonWorld.KEY) return null;
        return BossSavedData.get(level.getServer()).ledger.encounters.values().stream()
                .filter(e -> e.state == BossLedger.State.LOOT && chestPos(e).equals(pos)).findFirst().orElse(null);
    }
    private static BlockPos chestPos(int plot) { return PrisonWorld.bossSpawn(plot).offset(0, 0, 2); }
    private static BlockPos encounterSpawn(BossLedger.Encounter e){if(e.arenaRevision>=10)return PrisonWorld.bossSpawn(e.plot);return new BlockPos(e.arenaRevision<8?12:80,80,PrisonWorld.plotBaseZ(e.plot)+(e.arenaRevision<8?12:0));}
    private static BlockPos chestPos(BossLedger.Encounter e){return encounterSpawn(e).offset(0,0,2);}
    private static void ensureChest(ServerLevel level, BossLedger.Encounter e) {
        BlockPos pos = chestPos(e);
        if (!level.hasChunkAt(pos)) return;
        if (level.isEmptyBlock(pos)) level.setBlock(pos, Blocks.BARREL.defaultBlockState(), 3);
        if (level.getBlockEntity(pos) instanceof BarrelBlockEntity barrel) {
            if (!barrel.getPersistentData().read(CHEST_ID,net.minecraft.core.UUIDUtil.CODEC).isPresent()) {
                // Never turn a player's existing storage into our reward marker.
                if (!barrel.isEmpty()) return;
                barrel.getPersistentData().store(CHEST_ID,net.minecraft.core.UUIDUtil.CODEC,e.id);
            }
            if (!barrel.getPersistentData().read(CHEST_ID,net.minecraft.core.UUIDUtil.CODEC).orElseThrow().equals(e.id)) return;
            var barrelTag=barrel.saveWithFullMetadata(level.registryAccess());
            barrelTag.store("CustomName",net.minecraft.network.chat.ComponentSerialization.CODEC,level.registryAccess().createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE),Component.literal("Boss Loot Chest • " + e.id.toString().substring(0, 8)));
            br.com.prisonrankup.compat.EntityNbt.loadBlock(barrel,barrelTag);
            barrel.setChanged();
        }
    }
    private static void removeChest(ServerLevel level, BossLedger.Encounter e) {
        BlockPos pos = chestPos(e);
        if (level.getBlockEntity(pos) instanceof BarrelBlockEntity barrel
                && barrel.getPersistentData().read(CHEST_ID,net.minecraft.core.UUIDUtil.CODEC).isPresent()
                && barrel.getPersistentData().read(CHEST_ID,net.minecraft.core.UUIDUtil.CODEC).orElseThrow().equals(e.id)) {
            level.removeBlock(pos, false);
        }
    }
    public static void tick(MinecraftServer server) {
        if (server.getTickCount() % 20 != 0) return;
        ServerLevel level = PrisonWorld.level(server);
        if (level == null) return;
        BossSavedData data = BossSavedData.get(server);
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (PrisonData.get(player.level()).profile(player).initialized
                    && data.ledger.starter.getOrDefault(player.getUUID(), 0) != 3) giveStarter(player);
        }
        for (BossLedger.Encounter e : data.ledger.encounters.values()) {
            BlockPos pos = encounterSpawn(e);
            // No chunk loading: only reconcile chunks whose entities completed their load.
            if (!level.isPositionEntityTicking(pos)) continue;
            Entity entity = level.getEntity(e.id);
            if (e.state == BossLedger.State.ACTIVE||e.state==BossLedger.State.DYING) {
                if (entity == null) {
                    GoblinKingEntity boss = GOBLIN_KING.get().create(level,net.minecraft.world.entity.EntitySpawnReason.COMMAND);
                    if (boss != null) { configure(boss, e); level.addFreshEntity(boss); }
                } else if (entity instanceof GoblinKingEntity) {
                    entity.setDeltaMovement(Vec3.ZERO);
                    if (entity.distanceToSqr(Vec3.atBottomCenterOf(pos)) > 0.16) {
                        entity.teleportTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
                    }
                }
            } else {
                if (entity instanceof GoblinKingEntity) entity.discard();
                if (e.state == BossLedger.State.LOOT) {
                    ensureChest(level, e);
                    level.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 2.5,
                            3, 0.3, 0.2, 0.3, 0.01);
                } else removeChest(level, e);
            }
        }
    }
    private static int ticketSlot(ServerPlayer player,String requested) {
        if(requested!=null)BossCatalog.get(requested);
        if(requested==null&&player.getMainHandItem().getItem() instanceof TicketItem)return player.getInventory().getSelectedSlot();
        for (int i=0;i<player.getInventory().getNonEquipmentItems().size();i++)
            for(var kind:BossCatalog.ALL)if((requested==null||kind.id().equals(requested))&&player.getInventory().getNonEquipmentItems().get(i).is(ticket(kind.id())))return i;
        return -1;
    }
    public static void buyTicket(ServerPlayer player,String id){
        var p=PrisonData.get(player.level()).profile(player);var kind=BossCatalog.get(id);long cost=BossTrials.ticketPrice(kind);
        if(!BossCatalog.unlocked(p,kind)||p.money<cost)throw new IllegalArgumentException("Requires Rank "+br.com.prisonrankup.core.Balance.rankName(kind.rank())+" / Prestige "+kind.prestige()+" and $"+cost+".");
        String item=BossCatalog.ticketId(kind);int total=Math.addExact(p.pendingItems.getOrDefault(item,0),1);p.money-=cost;p.pendingItems.put(item,total);PrisonData.get(player.level()).setDirty();
    }
    public static void recycleTickets(ServerPlayer player,String id){
        var p=PrisonData.get(player.level()).profile(player);var kind=BossCatalog.get(id);int n=0;for(var stack:player.getInventory().getNonEquipmentItems())if(stack.is(ticket(id)))n=Math.min(64,n+stack.getCount());
        if(n==0)throw new IllegalArgumentException("No matching tickets in your inventory.");
        long reward=(long)n*BossTrials.ticketTokens(kind);Economy.earnedReward(p,0,reward,0);int left=n;
        for(var stack:player.getInventory().getNonEquipmentItems())if(stack.is(ticket(id))){int used=Math.min(left,stack.getCount());stack.shrink(used);left-=used;if(left==0)break;}
        player.getInventory().setChanged();PrisonData.get(player.level()).setDirty();br.com.prisonrankup.game.GameActions.tell(player,"Exchanged "+n+" tickets for Tokens.");
    }
    private static boolean canFit(ServerPlayer player, ItemStack item) {
        if (item.isEmpty()) return true;
        int capacity = 0;
        for (ItemStack existing : player.getInventory().getNonEquipmentItems()) {
            if (existing.isEmpty()) capacity += item.getMaxStackSize();
            else if (ItemStack.isSameItemSameComponents(existing, item)) capacity += existing.getMaxStackSize() - existing.getCount();
            if (capacity >= item.getCount()) return true;
        }
        return false;
    }
    private static boolean insertWhole(ServerPlayer player, ItemStack item) {
        if (!canFit(player, item)) return false;
        player.getInventory().add(item);
        player.getInventory().setChanged();
        return true;
    }
    private static boolean fail(ServerPlayer player, String message) {
        player.sendSystemMessage(Component.literal(message).withStyle(ChatFormatting.RED));
        return false;
    }
    private static final class TicketItem extends Item {
        final String kind;
        TicketItem(String kind,Item.Properties properties) { super(properties.stacksTo(64).rarity(Rarity.UNCOMMON)); this.kind=kind; }
        @Override public InteractionResult use(Level level, Player player, InteractionHand hand) {
            if (!level.isClientSide() && hand==InteractionHand.MAIN_HAND && player instanceof ServerPlayer serverPlayer) summon(serverPlayer,kind);
            return InteractionResult.SUCCESS;
        }
        @Override public void appendHoverText(ItemStack stack, Item.TooltipContext context, net.minecraft.world.item.component.TooltipDisplay display, java.util.function.Consumer<Component> lines, TooltipFlag flag) {
            lines.accept(Component.literal("Right-click inside your Plot's Boss Arena.").withStyle(ChatFormatting.GRAY));
            lines.accept(Component.literal(BossCatalog.get(kind).name()+" • Rank "+br.com.prisonrankup.core.Balance.rankName(BossCatalog.get(kind).rank())+" / P"+BossCatalog.get(kind).prestige()).withStyle(ChatFormatting.GOLD));
        }
    }
    private static final class SlayerItem extends br.com.prisonrankup.equipment.EquipmentItems.RpgSword {
        SlayerItem(Item.Properties properties) { super(3,properties); }
        @Override public boolean isDamageable(ItemStack stack) { return false; }
        @Override public void appendHoverText(ItemStack stack, Item.TooltipContext context, net.minecraft.world.item.component.TooltipDisplay display, java.util.function.Consumer<Component> lines, TooltipFlag flag) {
            super.appendHoverText(stack,context,display,lines,flag);
            lines.accept(Component.literal("Upgrade this sword to deal more damage to bosses.").withStyle(ChatFormatting.GREEN));
        }
    }
}
