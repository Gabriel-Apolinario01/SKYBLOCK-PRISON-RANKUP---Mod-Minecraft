package br.com.prisonrankup.game;

import br.com.prisonrankup.boss.BossManager;
import br.com.prisonrankup.core.PlayerProfile;
import br.com.prisonrankup.data.PrisonData;
import br.com.prisonrankup.network.PrisonNetwork;
import br.com.prisonrankup.world.PrisonWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.neoforge.event.level.PistonEvent;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;

public final class GameEvents {
    @SubscribeEvent public static void commands(RegisterCommandsEvent event) { PrisonCommands.register(event.getDispatcher()); }
    @SubscribeEvent public static void configure(ServerAboutToStartEvent event) {
        var world = event.getServer().getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT);
        br.com.prisonrankup.world.LegacySaveImport.beforeLoad(world);
        PrisonConfiguration.load(event.getServer());
        br.com.prisonrankup.data.PlayerProgressFiles.prepare(world);
    }
    @SubscribeEvent public static void stopping(net.neoforged.neoforge.event.server.ServerStoppingEvent event) {
        br.com.prisonrankup.data.PlayerProgressFiles.checkpoint(event.getServer());
    }
    @SubscribeEvent public static void tick(ServerTickEvent.Post event) {
        var server = event.getServer();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) MenuStar.reconcile(player);
        PrisonWorld.tick(server); MiningService.tick(server); BossManager.tick(server); br.com.prisonrankup.farm.FarmService.tick(server);
        MiningNotices.tick(server);br.com.prisonrankup.farm.PlantedCrops.tick(server);
        br.com.prisonrankup.collection.PetVisuals.tick(server);
        AutomationService.tick(server);
        br.com.prisonrankup.npc.NpcServices.tick(server);
        br.com.prisonrankup.spawner.PlacedSpawners.tick(server);
        if (server.getTickCount() % 20 == 0) for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (!player.isAlive()) { br.com.prisonrankup.world.IslandRespawn.prepare(player); continue; }
            if (player.isRemoved()) continue;
            MenuStar.deliver(player);
            if (!PrisonData.get(player.level()).profile(player).initialized) continue;
            var data=PrisonData.get(player.level());var p=data.profile(player);
            if(p.refundTokens>0||p.refundMoney>0){long t=Math.min(p.refundTokens,br.com.prisonrankup.core.Balance.MAX_AMOUNT-p.tokens),m=Math.min(p.refundMoney,br.com.prisonrankup.core.Balance.MAX_AMOUNT-p.money);p.tokens+=t;p.money+=m;p.refundTokens-=t;p.refundMoney-=m;data.setDirty();}
            PrisonItems.update(player.getMainHandItem(),p);
            if(!p.hoeReceived&&player.getInventory().getFreeSlot()>=0){br.com.prisonrankup.equipment.HarvestHoe.recover(player);p.hoeReceived=true;data.setDirty();}
            br.com.prisonrankup.equipment.HarvestHoe.update(player.getMainHandItem(),p);
            br.com.prisonrankup.equipment.EquipmentItems.prestigeVisual(player);
            ShopService.deliver(player);
            MenuStar.deliver(player);
            br.com.prisonrankup.collection.PhysicalKeys.materialize(player);
            br.com.prisonrankup.equipment.MainEquipment.reconcile(player);
            ExplorationService.tickSecond(player);
            GameActions.sync(player);
            if (player.level().dimension().equals(PrisonWorld.KEY)) player.getFoodData().setFoodLevel(20);
        }
    }
    @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            br.com.prisonrankup.world.IslandRespawn.installIfMissing(player);
            MenuStar.reconcile(player);
            br.com.prisonrankup.equipment.HarvestHoe.restoreMissing(player);
            if (PrisonData.get(player.level()).profile(player).initialized)
                GameActions.tell(player,"Welcome back to Sky Prison. Right-click your menu star to continue.");
            else GameActions.tell(player,"Welcome to Sky Prison. Right-click your menu star to begin.");
            GameActions.sync(player);
        }
    }
    @SubscribeEvent public static void removeMenuDrop(net.neoforged.neoforge.event.entity.living.LivingDropsEvent event) {
        if (event.getEntity() instanceof ServerPlayer) event.getDrops().removeIf(e -> MenuStar.isStar(e.getItem()));
    }
    @SubscribeEvent public static void noLooseMenu(net.neoforged.neoforge.event.entity.EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide() && event.getEntity() instanceof net.minecraft.world.entity.item.ItemEntity item && MenuStar.isStar(item.getItem())) event.setCanceled(true);
    }
    @SubscribeEvent(priority = EventPriority.HIGHEST) public static void starInteract(PlayerInteractEvent.RightClickBlock event) {
        if (event.getEntity() instanceof ServerPlayer player && MenuStar.valid(player, event.getItemStack())) {
            event.setCanceled(true); event.setCancellationResult(InteractionResult.SUCCESS); GameActions.open(player,"home");
        }
    }
    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent event) { if (event.getEntity() instanceof ServerPlayer player) PrisonNetwork.logout(player); }
    @SubscribeEvent public static void respawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && PrisonData.get(player.level()).profile(player).initialized) {
            MenuStar.reconcile(player); MenuStar.deliver(player);
            br.com.prisonrankup.equipment.MainEquipment.reconcile(player);
            br.com.prisonrankup.equipment.HarvestHoe.restoreMissing(player);
            PrisonWorld.cancelPending(player); GameActions.sync(player);
        }
    }
    @SubscribeEvent(priority = EventPriority.HIGH) public static void breakBlock(net.neoforged.neoforge.event.level.block.BreakBlockEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !level.dimension().equals(PrisonWorld.KEY) || !(event.getPlayer() instanceof ServerPlayer player)) return;
        PlayerProfile profile = PrisonData.get(level).profile(player);
        String generator=br.com.prisonrankup.spawner.PlacedSpawners.at(profile,event.getPos());
        if(generator!=null){event.setCanceled(true);try{br.com.prisonrankup.spawner.PlacedSpawners.action(player,"remove",generator);}catch(IllegalArgumentException ex){GameActions.tell(player,ex.getMessage());}return;}
        if(br.com.prisonrankup.spawner.SpawnerService.at(profile,event.getPos())!=null){event.setCanceled(true);return;}
        if(br.com.prisonrankup.farm.FarmService.protectedAt(player,event.getPos())) {event.setCanceled(true);return;}
        if(br.com.prisonrankup.farm.PlantedCrops.preventHoeBreak(player,event.getPos(),event.getState())) {event.setCanceled(true);return;}
        if (PrisonWorld.isOwnedBuild(player,event.getPos())) return;
        event.setCanceled(true);
        try { MiningService.mine(player,event.getPos(),true); }
        catch (IllegalArgumentException ex) { GameActions.tell(player,ex.getMessage()); }
    }
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void manualCropHarvest(net.neoforged.neoforge.event.level.block.BreakBlockEvent event){
        if(event.isCanceled()||!(event.getLevel() instanceof ServerLevel level)||!level.dimension().equals(PrisonWorld.KEY)||!(event.getPlayer() instanceof ServerPlayer player)||player.isCreative())return;
        var p=PrisonData.get(level).profile(player);if(!PrisonWorld.isOwnedBuild(player,event.getPos()))return;
        var state=event.getState();if(br.com.prisonrankup.farm.PlantedCrops.harvest(player,event.getPos(),state)){event.setCanceled(true);return;} boolean mature=state.getBlock() instanceof net.minecraft.world.level.block.CropBlock crop&&crop.isMaxAge(state)
            ||state.is(Blocks.NETHER_WART)&&state.getValue(net.minecraft.world.level.block.NetherWartBlock.AGE)==3
            ||state.is(Blocks.COCOA)&&state.getValue(net.minecraft.world.level.block.CocoaBlock.AGE)==2;
        if(mature&&p.manualFarmHarvests<br.com.prisonrankup.core.Balance.MAX_AMOUNT){p.manualFarmHarvests++;PrisonData.get(level).setDirty();}
    }
    @SubscribeEvent public static void place(BlockEvent.EntityPlaceEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !level.dimension().equals(PrisonWorld.KEY)) return;
        if (!(event.getEntity() instanceof ServerPlayer player)) {event.setCanceled(true);return;}
        var positions=event instanceof BlockEvent.EntityMultiPlaceEvent multi
            ? multi.getReplacedBlockSnapshots().stream().map(net.neoforged.neoforge.common.util.BlockSnapshot::getPos).toList()
            : java.util.List.of(event.getPos());
        int plot=PrisonData.get(level).profile(player).plotId;
        var crop=br.com.prisonrankup.farm.PlantedCrops.crop(event.getPlacedBlock());
        if(crop!=null&&!br.com.prisonrankup.farm.CropEconomy.unlocked(PrisonData.get(level).profile(player),crop.id())){event.setCanceled(true);GameActions.tell(player,br.com.prisonrankup.farm.CropEconomy.requirement(crop.id()));return;}
        // Beds/doors can place several blocks; every occupied position needs authorization.
        for(var pos:positions)if(!PrisonWorld.isOwnedBuild(player,pos)||br.com.prisonrankup.farm.FarmService.protectedAt(player,pos)) {event.setCanceled(true);return;}
        positions.forEach(pos->{PrisonWorld.invalidate(level,pos);br.com.prisonrankup.farm.PlantedCrops.track(player,pos,level.getBlockState(pos));});
    }
    @SubscribeEvent public static void fluid(BlockEvent.FluidPlaceBlockEvent event) {
        if (event.getLevel() instanceof ServerLevel level && level.dimension().equals(PrisonWorld.KEY)&&!PrisonWorld.isIslandArea(level,event.getPos())) event.setCanceled(true);
    }
    @SubscribeEvent public static void explosion(ExplosionEvent.Detonate event) {
        if (event.getLevel().dimension().equals(PrisonWorld.KEY)) { event.getAffectedBlocks().clear(); event.getAffectedEntities().clear(); }
    }
    @SubscribeEvent public static void piston(PistonEvent.Pre event) {
        if (event.getLevel() instanceof ServerLevel level && level.dimension().equals(PrisonWorld.KEY)&&!PrisonWorld.isIslandArea(level,event.getPos())) event.setCanceled(true);
    }
    @SubscribeEvent public static void interact(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !level.dimension().equals(PrisonWorld.KEY) || !(event.getEntity() instanceof ServerPlayer player)) return;
        if (event.getItemStack().is(net.minecraft.world.item.Items.BONE_MEAL)
                && level.getBlockState(event.getPos()).getBlock() instanceof net.minecraft.world.level.block.AzaleaBlock
                && PrisonWorld.islandTreesLocked(level, event.getPos())) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.FAIL);
            GameActions.tell(player, "Growing trees on this island requires Rank G.");
            return;
        }
        int plot = PrisonData.get(level).profile(player).plotId;
        if(event.getHand()==net.minecraft.world.InteractionHand.MAIN_HAND&&BossManager.isTicket(player.getMainHandItem())){event.setCanceled(true);event.setCancellationResult(InteractionResult.SUCCESS);BossManager.summon(player);return;}
        var generator=br.com.prisonrankup.spawner.PlacedSpawners.at(PrisonData.get(level).profile(player),event.getPos());
        if(generator!=null){event.setCanceled(true);event.setCancellationResult(InteractionResult.SUCCESS);if(event.getHand()==net.minecraft.world.InteractionHand.MAIN_HAND){try{if(player.isShiftKeyDown())br.com.prisonrankup.spawner.PlacedSpawners.merge(player,generator);else GameActions.open(player,"generator_"+generator);}catch(IllegalArgumentException e){GameActions.tell(player,e.getMessage());}}return;}
        var spawner=br.com.prisonrankup.spawner.SpawnerService.at(PrisonData.get(level).profile(player),event.getPos());
        if(spawner!=null){event.setCanceled(true);event.setCancellationResult(InteractionResult.SUCCESS);GameActions.open(player,"spawner_"+spawner);return;}
        if(event.getHand()==net.minecraft.world.InteractionHand.MAIN_HAND&&PrisonItems.valid(player,player.getMainHandItem())){event.setCanceled(true);event.setCancellationResult(InteractionResult.SUCCESS);GameActions.open(player,"pickaxe");return;}
        if(event.getHand()==net.minecraft.world.InteractionHand.MAIN_HAND&&br.com.prisonrankup.equipment.EquipmentItems.tier(player.getMainHandItem())>=0){event.setCanceled(true);event.setCancellationResult(InteractionResult.SUCCESS);br.com.prisonrankup.equipment.EquipmentItems.menu(player);return;}
        if(br.com.prisonrankup.farm.FarmService.protectedAt(player,event.getPos())) {event.setCanceled(true);event.setCancellationResult(InteractionResult.SUCCESS);GameActions.open(player,"farms");return;}
        if (PrisonWorld.isOwnedBuild(player,event.getPos())) return;
        if(Math.abs(event.getPos().getX())<=23&&event.getPos().getZ()>=16&&event.getPos().getZ()<=18&&level.getBlockState(event.getPos()).is(Blocks.STONE_BUTTON))return;
        event.setCanceled(true); event.setCancellationResult(InteractionResult.SUCCESS);
        // Distinct hub kiosks also work by right-clicking their sign; commands remain available everywhere.
        BlockPos pos = event.getPos();
        if (pos.distSqr(PrisonWorld.HUB_SPAWN) < 48*48 && level.getBlockState(pos).getBlock() instanceof net.minecraft.world.level.block.SignBlock) {
            if (pos.getX()==0 && pos.getZ()==8) GameActions.execute(player,"plot","");
            else if (pos.getZ()==-16) GameActions.open(player,switch(pos.getX()) { case -24 -> "shop"; case -12 -> "sell"; case 0 -> "crates"; case 12 -> "quests"; case 24 -> "rankup"; default -> "home"; });
            else if (pos.getX()==23 && pos.getZ()==3) GameActions.execute(player,"page","prestige");
            else GameActions.open(player,"home");
        }
    }
    @SubscribeEvent public static void speed(PlayerEvent.BreakSpeed event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !player.level().dimension().equals(PrisonWorld.KEY) || !PrisonItems.valid(player,player.getMainHandItem())) return;
        PlayerProfile p = PrisonData.get(player.level()).profile(player);
        // Explicit speed controls the intentionally weak starting tool even on late-game palettes.
        event.setNewSpeed(PrisonItems.PICKAXE.get().getDestroySpeed(player.getMainHandItem(),event.getState()));
    }
}
