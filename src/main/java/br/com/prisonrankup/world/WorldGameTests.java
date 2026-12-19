package br.com.prisonrankup.world;

import net.minecraft.core.BlockPos;
import br.com.prisonrankup.boss.GoblinKingEntity;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;

import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;



/** Runs against the real dimension on a disposable Forge GameTest server. */


public final class WorldGameTests {
    private WorldGameTests() {}
    // Register vanilla callbacks once. Adding onEachTick callbacks from a running callback
    // mutates GameTestInfo's fastutil task iterator and can crash the test harness.
    private static final java.util.Map<GameTestHelper,Timeline> TIMELINES=new java.util.WeakHashMap<>();
    private static Timeline timeline(GameTestHelper helper){
        return TIMELINES.computeIfAbsent(helper,h->{var t=new Timeline();h.onEachTick(t::tick);return t;});
    }
    private static final class Timeline {
        record Delayed(int at,Runnable action) {}
        int now;final java.util.List<Runnable> polling=new java.util.ArrayList<>();
        final java.util.List<Delayed> delayed=new java.util.ArrayList<>();
        void each(Runnable action){polling.add(action);}
        void after(int ticks,Runnable action){delayed.add(new Delayed(now+ticks,action));}
        void tick(){now++;for(var task:java.util.List.copyOf(polling))task.run();
            for(var task:java.util.List.copyOf(delayed))if(task.at<=now){delayed.remove(task);task.action.run();}}
    }


    @br.com.prisonrankup.compat.DeepTest(template = "empty", timeoutTicks = 16000, batch = "prison_world")
    public static void generationProtectionRefillAndPersistence(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        ServerLevel level = PrisonWorld.level(server);
        helper.assertTrue(level != null, "The embedded prison dimension must load");
        var data=SchematicWorldData.get(level);int plot=123;
        for(String key:java.util.List.of("hub","mine:0","mine:1","plot:"+plot,"arena:"+plot))data.request(key);
        var mine=PrisonWorld.MINES.get(0);int[] phase={0};ServerPlayer[] player={null};
        BlockPos changedPlot=PrisonWorld.plotCenter(plot).offset(-12,0,-10);BlockPos[] target={null};
        int[] natural={0};long[] refillStarted={0};
        timeline(helper).each(()->{
            var current=SchematicWorldData.get(level);
            for(var job:current.jobs.values())helper.assertTrue(job.error.isEmpty(),job.error);
            if(phase[0]==0) {
                if(!current.ready("hub")||!current.ready("plot:"+plot)||!current.ready("arena:"+plot)||!mineReady(current,0)||!mineReady(current,1))return;
                target[0]=mine.position(current.mines.get(0).natural.nextSetBit(0));natural[0]=current.mines.get(0).natural.cardinality();
                helper.assertTrue(natural[0]>20000,"Actual supplied mine has natural rewards");
                helper.assertFalse(PrisonWorld.canMine(level,mine.spawn().below()),"Entry infrastructure never grants resources");
                helper.assertFalse(PrisonWorld.canMine(helper.getLevel(),target[0]),"Rewards are dimension-specific");
                helper.assertTrue(PrisonWorld.consume(level,target[0]),"Natural block is consumed once");
                helper.assertFalse(PrisonWorld.consume(level,target[0]),"Duplicate consumption fails");
                level.setBlock(target[0],mine.material(mine.index(target[0]),current.mines.get(0).cycle),2);
                helper.assertFalse(PrisonWorld.canMine(level,target[0]),"Replacing material cannot restore provenance");
                level.setBlock(changedPlot,Blocks.DIAMOND_BLOCK.defaultBlockState(),2);current.request("plot:"+plot);
                var restored=SchematicWorldData.load(current.save());
                level.getDataStorage().set(br.com.prisonrankup.compat.SaveTypes.of("schematic_world06",SchematicWorldData::new,SchematicWorldData::load,SchematicWorldData::save),restored);
                helper.assertFalse(PrisonWorld.canMine(level,target[0]),"Consumed bit survives NBT reload");
                player[0]=new net.neoforged.neoforge.common.util.FakePlayer(level,new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"prison-map-test")) {
                    @Override public boolean teleportTo(ServerLevel target,double x,double y,double z,java.util.Set<net.minecraft.world.entity.Relative> relatives,float yaw,float pitch,boolean resetCamera) {
                        if(target!=level())throw new IllegalStateException("Unexpected dimension change");snapTo(x,y,z,yaw,pitch);return true;
                    }
                };
                var profile=br.com.prisonrankup.data.PrisonData.get(level).profile(player[0]);profile.plotId=plot;
                player[0].snapTo(target[0].getX()+.5,mine.maximum().getY()+1,target[0].getZ()+.5,0,0);level.addNewPlayer(player[0]);
                helper.assertTrue(PrisonWorld.isPlotBuild(player[0],changedPlot,plot),"Owner may build");
                var bottom=SchematicCatalog.plotOrigin(plot).offset(29,1,29);
                helper.assertTrue(PrisonWorld.isPlotBuild(player[0],bottom,plot),"Owner may dig to the last layer above bedrock");
                helper.assertFalse(PrisonWorld.isPlotBuild(player[0],bottom.below(),plot),"Bedrock is protected");
                helper.assertFalse(PrisonWorld.isPlotBuild(player[0],changedPlot,plot+1),"Other plots stay protected");
                restored.mines.get(0).nextReset=0;restored.setDirty();refillStarted[0]=System.nanoTime();phase[0]=1;
            }else if(phase[0]==1) {
                var state=current.mines.get(0);if(state.cursor<0)return;
                helper.assertFalse(mine.containsPlayer(player[0].blockPosition()),"Refill evacuates player before writing");
                helper.assertFalse(PrisonWorld.canMine(level,target[0]),"Partial refill cannot be mined");
                if(state.cursor==0)return;
                helper.assertTrue(state.cursor<=PrisonWorld.WORK_PER_TICK,"Refill respects the block work budget");
                var restored=SchematicWorldData.load(current.save());
                helper.assertTrue(restored.mines.get(0).natural.equals(state.natural)&&restored.mines.get(0).cursor==state.cursor,"Interrupted refill resumes exactly");
                level.getDataStorage().set(br.com.prisonrankup.compat.SaveTypes.of("schematic_world06",SchematicWorldData::new,SchematicWorldData::load,SchematicWorldData::save),restored);phase[0]=2;
            }else if(phase[0]==2&&mineReady(current,0)) {
                helper.assertTrue(current.mines.get(0).natural.cardinality()==natural[0]&&PrisonWorld.canMine(level,target[0]),"Refill restores natural resources and keeps supports");
                helper.assertTrue(level.getBlockState(changedPlot).is(Blocks.DIAMOND_BLOCK),"Player construction survives reentry and reload");
                System.out.println("DEEP_REFILL_06: "+natural[0]+" blocks, elapsedMs="+(System.nanoTime()-refillStarted[0])/1_000_000);
                var at=PrisonWorld.bossSpawn(plot);level.setChunkForced(at.getX()>>4,at.getZ()>>4,true);phase[0]=3;
            }else if(phase[0]==3&&level.isPositionEntityTicking(PrisonWorld.bossSpawn(plot))) {
                phase[0]=4;var at=mine.spawn();player[0].snapTo(at.getX()+.5,at.getY(),at.getZ()+.5,0,0);
                gameplayAcceptance(helper,player[0],plot,mine);
            }
        });
    }
    private static void gameplayAcceptance(GameTestHelper helper,ServerPlayer player,int plot,Mine mine) {
        var level=player.level();
        var data=br.com.prisonrankup.data.PrisonData.get(level);
        var p=data.profile(player); p.plotId=plot; p.initialized=true;
        helper.assertTrue(br.com.prisonrankup.game.PrisonItems.recover(player),"Starter pickaxe delivery");
        player.getInventory().setSelectedSlot(0);
        var target=mine.position(SchematicWorldData.get(level).mines.get(0).natural.nextSetBit(0));
        var event=new net.neoforged.neoforge.event.level.block.BreakBlockEvent(level,target,level.getBlockState(target),player);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(event);
        helper.assertTrue(event.isCanceled() && level.isEmptyBlock(target),"Natural mining is replaced with virtual rewards");
        helper.assertTrue(p.blocksMined==1 && br.com.prisonrankup.core.Balance.usedCapacity(p)==1 && p.pickaxeXp==1,"One block, one XP, one bag unit");
        long value=br.com.prisonrankup.core.Economy.saleValue(p);
        helper.assertTrue(br.com.prisonrankup.core.Economy.sell(p)==value && p.money==value,"Exact sale credit");
        helper.assertTrue(br.com.prisonrankup.core.Economy.sell(p)==0,"Duplicate sale gives zero");
        p.money=br.com.prisonrankup.core.Balance.rankCost(0,0)-1;
        helper.assertFalse(br.com.prisonrankup.core.Economy.rankUp(p),"Rank B rejects insufficient balance");
        p.money++; helper.assertTrue(br.com.prisonrankup.core.Economy.rankUp(p) && p.rank==1 && p.money==0,"Exact rank purchase unlocks B");
        var saved=br.com.prisonrankup.data.PrisonData.load(data.save(new CompoundTag()));
        helper.assertTrue(saved.profile(player).rank==1 && saved.profile(player).blocksMined==1,"Profile NBT survives reload");
        p.rank=2;p.highestRank=2;p.cratesOpened=1;
        br.com.prisonrankup.boss.BossManager.giveStarter(player);
        int tickets=count(player,br.com.prisonrankup.boss.BossManager.GOBLIN_KING_TICKET.get());
        br.com.prisonrankup.boss.BossManager.giveStarter(player);
        helper.assertTrue(tickets==1 && count(player,br.com.prisonrankup.boss.BossManager.GOBLIN_KING_TICKET.get())==1,"Starter cannot duplicate");
        helper.assertFalse(br.com.prisonrankup.boss.BossManager.summon(player),"Ticket fails outside arena");
        helper.assertTrue(count(player,br.com.prisonrankup.boss.BossManager.GOBLIN_KING_TICKET.get())==1,"Invalid summon preserves ticket");
        var at=PrisonWorld.bossSpawn(plot);
        player.snapTo(at.getX()+.5,at.getY(),at.getZ()-2.5,0,0);
        helper.assertTrue(br.com.prisonrankup.boss.BossManager.summon(player),"Valid summon consumes one ticket");
        helper.assertTrue(count(player,br.com.prisonrankup.boss.BossManager.GOBLIN_KING_TICKET.get())==0,"Ticket consumed exactly once");
        helper.assertFalse(br.com.prisonrankup.boss.BossManager.summon(player),"Occupied slot rejects another boss");
        timeline(helper).after(10,()->verifyBoss(helper,player,plot));
    }
    private static void verifyBoss(GameTestHelper helper,ServerPlayer player,int plot) {
        var level=player.level();
        var p=br.com.prisonrankup.data.PrisonData.get(level).profile(player);
        var at=PrisonWorld.bossSpawn(plot);
        var bosses=level.getEntitiesOfClass(br.com.prisonrankup.boss.GoblinKingEntity.class,new net.minecraft.world.phys.AABB(at).inflate(6));
        helper.assertTrue(bosses.size()==1,"Exactly one physical boss; found="+bosses.size()+" ticking="+level.isPositionEntityTicking(at));
        var boss=bosses.get(0);
        var fakeSword=new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_SWORD);
        fakeSword.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,net.minecraft.network.chat.Component.literal("Goblin Slayer"));
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,fakeSword);
        float fullHealth=boss.encounterHealth();
        NeoForge.EVENT_BUS.post(new AttackEntityEvent(player,boss));
        helper.assertTrue(!boss.finishing()&&boss.encounterHealth()==fullHealth,"Renamed vanilla sword deals no boss damage");
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new net.minecraft.world.item.ItemStack(br.com.prisonrankup.equipment.EquipmentItems.swordItem(br.com.prisonrankup.boss.BossCatalog.get("goblin_king").swordTier())));
        NeoForge.EVENT_BUS.post(new AttackEntityEvent(player,boss));
        float afterHit=boss.encounterHealth();
        helper.assertTrue(afterHit>0&&afterHit<fullHealth&&p.bossKills==0,"First sword hit damages the Goblin King without awarding a kill");
        NeoForge.EVENT_BUS.post(new AttackEntityEvent(player,boss));
        helper.assertTrue(boss.encounterHealth()==afterHit,"Same-tick attack cannot bypass the boss hit cooldown");
        timeline(helper).after(10,()->attackUntilDefeated(helper,player,boss,()->{
            helper.assertTrue(!boss.isRemoved()&&p.bossKills==1,"Final hit begins one protected death animation");
            helper.assertFalse(br.com.prisonrankup.boss.BossManager.claim(player),"Loot cannot be claimed during death animation");
            NeoForge.EVENT_BUS.post(new AttackEntityEvent(player,boss));
            helper.assertTrue(p.bossKills==1,"Repeated hit during death cannot award another kill");
            timeline(helper).after(35,()->verifyBossLoot(helper,player,plot,boss));
        }));
    }
    private static void attackUntilDefeated(GameTestHelper helper,ServerPlayer player,GoblinKingEntity boss,Runnable onDefeat) {
        player.snapTo(boss.getX(),boss.getY(),boss.getZ()+2.5,180,0);
        float before=boss.encounterHealth();
        NeoForge.EVENT_BUS.post(new AttackEntityEvent(player,boss));
        helper.assertTrue(boss.encounterHealth()<before,"Sword hit after cooldown must reduce "+boss.kind().name()+" health from "+before);
        // Dodge the attack circle between swings.
        player.snapTo(boss.getX(),boss.getY(),boss.getZ()+4,180,0);
        if(boss.finishing())onDefeat.run();
        else timeline(helper).after(10,()->attackUntilDefeated(helper,player,boss,onDefeat));
    }
    private static void verifyBossLoot(GameTestHelper helper,ServerPlayer player,int plot,br.com.prisonrankup.boss.GoblinKingEntity boss){
        var level=player.level();var p=br.com.prisonrankup.data.PrisonData.get(level).profile(player);var at=PrisonWorld.bossSpawn(plot);
        helper.assertTrue(boss.isRemoved(),"Boss disappears after the bounded death animation");
        helper.assertTrue(level.getBlockState(at.offset(0,0,2)).is(Blocks.BARREL),"Physical boss loot chest appears");
        long before=p.money;
        helper.assertTrue(br.com.prisonrankup.boss.BossManager.claim(player),"Loot is delivered");
        helper.assertTrue(p.money==before+750,"Boss guaranteed exact Money");
        helper.assertFalse(br.com.prisonrankup.boss.BossManager.claim(player),"Second loot claim rejected");
        System.out.println("PRISON_ACCEPTANCE: mining/sell/rank/profile/starter/ticket/slot/sword/chest passed");
        level.setChunkForced(at.getX()>>4,at.getZ()>>4,false);
        modulesAcceptance(helper,player,plot);
    }
    private static void modulesAcceptance(GameTestHelper helper,ServerPlayer player,int plot) {
        var level=player.level();var data=br.com.prisonrankup.data.PrisonData.get(level);var p=data.profile(player);
        p.money=1_000_000;p.tokens=100;p.highestRank=10;
        br.com.prisonrankup.game.AutomationService.buy(p,"auto_mine");
        br.com.prisonrankup.game.PrisonItems.recover(player);
        for(int slot=0;slot<9;slot++)if(player.getInventory().getItem(slot).is(br.com.prisonrankup.game.PrisonItems.PICKAXE.get()))player.getInventory().setSelectedSlot(slot);
        var mine=PrisonWorld.MINES.get(0);var autoPos=mine.position(SchematicWorldData.get(level).mines.get(0).natural.nextSetBit(0));p.autoCursor=mine.index(autoPos);player.snapTo(autoPos.getX()+.5,autoPos.getY(),autoPos.getZ()+.5,0,0);
        long before=p.tokens,blocks=p.blocksMined;
        br.com.prisonrankup.game.AutomationService.tickPlayer(player);
        helper.assertTrue(p.blocksMined==blocks+1&&p.tokens==before-1,"Auto Mine awards one token and charges two for one accepted block");
        p.enabledAutomation.clear();
        var spawn=PrisonWorld.plotSpawn(plot);player.snapTo(spawn.getX()+.5,80,spawn.getZ()+.5,0,0);
        br.com.prisonrankup.farm.FarmService.install(player,"wheat",false);
        var farmPos=br.com.prisonrankup.farm.FarmService.farmPos(p,"wheat");
        helper.assertTrue(level.getBlockState(farmPos).is(Blocks.BARREL)&&level.getBlockState(farmPos.offset(1,0,0)).is(Blocks.WHEAT),"Managed farm places actual barrel and crops: "+level.getBlockState(farmPos)+" / "+level.getBlockState(farmPos.east())+" soil="+level.getBlockState(farmPos.east().below())+" sky="+level.canSeeSky(farmPos.east()));
        var breakFarm=new net.neoforged.neoforge.event.level.block.BreakBlockEvent(level,farmPos,level.getBlockState(farmPos),player);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(breakFarm);helper.assertTrue(breakFarm.isCanceled(),"Managed production infrastructure is protected");
        var snapshots=java.util.List.of(net.neoforged.neoforge.common.util.BlockSnapshot.create(PrisonWorld.KEY,level,spawn.above()),net.neoforged.neoforge.common.util.BlockSnapshot.create(PrisonWorld.KEY,level,farmPos.above()));
        var placeFarm=new net.neoforged.neoforge.event.level.BlockEvent.EntityMultiPlaceEvent(snapshots,Blocks.STONE_BRICKS.defaultBlockState(),player);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(placeFarm);
        helper.assertTrue(placeFarm.isCanceled(),"Multi-block placement cannot obstruct protected farm infrastructure");
        helper.assertTrue(br.com.prisonrankup.farm.FarmRules.upgradePlot(p),"Plot upgrade is affordable");PrisonWorld.expandPlot(player);
        p.farmLevels.put("wheat",3);p.manualFarmHarvests=8;player.getInventory().add(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_INGOT,8));
        br.com.prisonrankup.farm.FarmService.install(player,"auto_harvester",true);
        helper.assertTrue(level.getBlockState(br.com.prisonrankup.farm.FarmService.machinePos(p,"auto_harvester")).is(Blocks.OBSERVER),"Machine exists physically");
        var blocked=br.com.prisonrankup.farm.FarmService.farmPos(p,"carrot");level.setBlock(blocked,Blocks.DIAMOND_BLOCK.defaultBlockState(),2);
        long money=p.money;boolean rejected=false;
        try{br.com.prisonrankup.farm.FarmService.install(player,"carrot",false);}catch(IllegalArgumentException expected){rejected=true;}
        helper.assertTrue(rejected&&p.money==money&&level.getBlockState(blocked).is(Blocks.DIAMOND_BLOCK),"Obstructed installation preserves money and player build");
        p.keys.put("common",1);br.com.prisonrankup.collection.CollectionRules.open(p,"common",new java.util.Random(7));
        p.cosmetics.add("aura_0");br.com.prisonrankup.collection.CollectionRules.cosmetic(p,"aura_0");
        var restored=br.com.prisonrankup.data.PrisonData.load(data.save(new CompoundTag())).profile(player);
        helper.assertTrue(restored.plotLevel==2&&restored.farmLevels.get("wheat")==3&&restored.machineLevels.get("auto_harvester")==1&&restored.automations.contains("auto_mine")&&restored.cratesOpened==2&&restored.activeCosmetic.equals("aura_0"),"All new modules survive actual profile NBT serialization");
        helper.assertTrue(PrisonWorld.isPlotBuild(player,PrisonWorld.plotCenter(plot).offset(0,-120,0),plot),"Production upgrades do not remove underground building rights");
        helper.assertTrue(level.getBlockState(PrisonWorld.plotCenter(plot).offset(-12,0,-10)).is(Blocks.DIAMOND_BLOCK),"Production upgrade preserves construction");
        int original=p.plotId;p.rank=17;p.highestRank=17;p.money=100000;
        int extra=data.buyPlot(player);helper.assertTrue(extra!=original&&p.plotId==original&&p.additionalPlots.contains(extra),"Plot purchase allocates a separate Plot");
        System.out.println("PRISON_MODULES: automation/farm/machine/protection/independent Plot/crate/NBT passed");
        rpgAcceptance(helper,player);
    }
    private static void rpgAcceptance(GameTestHelper helper,ServerPlayer player) {
        var level=player.level();var p=br.com.prisonrankup.data.PrisonData.get(level).profile(player);
        player.snapTo(PrisonWorld.plotSpawn(p.plotId).getX()+.5,80,PrisonWorld.plotSpawn(p.plotId).getZ()+.5,0,0);
        helper.assertTrue(p.spawnerItems.getOrDefault("goblin",0)==1&&p.keys.getOrDefault("boss",0)==1&&p.bossEssence==2,"Boss claim awards one spawner, key and two essence exactly once");
        var master=br.com.prisonrankup.npc.NpcServices.find("spawners").visitor();player.snapTo(master.getX()+.5,master.getY(),master.getZ()+.5,0,0);
        br.com.prisonrankup.spawner.SpawnerService.change(player,"stack","goblin");
        var pos=br.com.prisonrankup.spawner.SpawnerService.position(p,"goblin");
        helper.assertTrue(level.getBlockState(pos).is(Blocks.SPAWNER),"Spawner is a real block in the plot");
        var block=(net.minecraft.world.level.block.entity.SpawnerBlockEntity)level.getBlockEntity(pos);
        var tag=block.saveWithoutMetadata(player.registryAccess());
        helper.assertTrue(tag.getShortOr("SpawnCount",(short)-1)==0&&tag.getCompoundOrEmpty("SpawnData").getCompoundOrEmpty("entity").getStringOr("id","").equals("minecraft:zombie"),"Spawner shows corresponding mob without uncontrolled entity production");
        var breakEvent=new net.neoforged.neoforge.event.level.block.BreakBlockEvent(level,pos,level.getBlockState(pos),player);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(breakEvent);helper.assertTrue(breakEvent.isCanceled(),"Installed spawner cannot be duplicated by block break");
        for(int i=0;i<60;i++)br.com.prisonrankup.spawner.SpawnerRules.tickSecond(p);
        helper.assertTrue(p.spawnerStock.getOrDefault("goblin",0L)==4,"Stack x1 produces the configured four drops per minute");
        var saved=br.com.prisonrankup.data.PrisonData.load(br.com.prisonrankup.data.PrisonData.get(level).save(new CompoundTag())).profile(player);
        helper.assertTrue(saved.spawnerStacks.get("goblin")==1&&saved.spawnerStock.get("goblin")==4,"Spawner stack and pending drops survive profile reload");
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new net.minecraft.world.item.ItemStack(br.com.prisonrankup.equipment.EquipmentItems.swordItem(0)));
        var sword=br.com.prisonrankup.equipment.EquipmentItems.held(player);
        helper.assertFalse(player.getMainHandItem().isDamageableItem(),"RPG sword cannot use durability");
        player.getMainHandItem().use(level,player,net.minecraft.world.InteractionHand.MAIN_HAND);
        helper.assertTrue(p.selectedSword.equals(sword.id),"Right-click selects exactly the held sword for the RPG menu");
        helper.assertFalse(new net.minecraft.world.item.ItemStack(br.com.prisonrankup.game.PrisonItems.PICKAXE.get()).isDamageableItem(),"Prison pickaxe cannot use durability");
        for(var service:br.com.prisonrankup.npc.NpcServices.ALL)level.setChunkForced(service.pos().getX()>>4,service.pos().getZ()>>4,true);
        int[] npcReadyTicks={0};boolean[] checked={false};
        timeline(helper).each(()->{
            if(checked[0])return;
            if(br.com.prisonrankup.npc.NpcServices.ALL.stream().anyMatch(s->!level.isPositionEntityTicking(s.pos()))){npcReadyTicks[0]=0;return;}
            if(++npcReadyTicks[0]<25)return;checked[0]=true;
            for(var service:br.com.prisonrankup.npc.NpcServices.ALL){
                var npc=level.getEntity(service.uuid());
                helper.assertTrue(npc instanceof br.com.prisonrankup.npc.ServiceNpc,"Physical NPC must exist: "+service.id());
                helper.assertTrue(level.getBlockState(service.pos().below()).isSolid()&&level.isEmptyBlock(service.pos())&&level.isEmptyBlock(service.pos().above()),"NPC needs accessible floor and body clearance: "+service.id());
                helper.assertFalse(npc.hurtOrSimulate(level.damageSources().generic(),100),"NPC must reject damage: "+service.id());
                var visitor=service.visitor();
                player.snapTo(visitor.getX()+.5,visitor.getY(),visitor.getZ()+.5,service.yaw()+180,0);
                br.com.prisonrankup.game.GameActions.logout(player);
                helper.assertTrue(((br.com.prisonrankup.npc.ServiceNpc)npc).mobInteract(player,net.minecraft.world.InteractionHand.MAIN_HAND).consumesAction(),"Right-click NPC is consumed by service");
                var menu=br.com.prisonrankup.game.MenuViews.create(player,service.page());
                helper.assertTrue(menu.page().equals(service.page())&&!menu.choices().isEmpty(),"NPC service has functional actions: "+service.id());
            }
            timeline(helper).after(40,()->{
                var origin=SchematicCatalog.lobbyOrigin();
                var size=SchematicCatalog.get("lobby").dimensions();
                var lobby=net.minecraft.world.phys.AABB.encapsulatingFullBlocks(origin,origin.offset(size[0]-1,size[1]-1,size[2]-1));
                var all=level.getEntitiesOfClass(br.com.prisonrankup.npc.ServiceNpc.class,lobby);
                helper.assertTrue(all.size()==12,"Reconciliation cannot duplicate the twelve NPCs");
                for(var service:br.com.prisonrankup.npc.NpcServices.ALL)level.setChunkForced(service.pos().getX()>>4,service.pos().getZ()>>4,false);
                System.out.println("PRISON_RPG: physical spawner/protection/production/NBT, durable-free tools, right-click sword, 12 NPCs/services/reconciliation passed");
                br.com.prisonrankup.game.GameActions.logout(player);
                var arena=PrisonWorld.bossSpawn(p.plotId);level.setChunkForced(arena.getX()>>4,arena.getZ()>>4,true);
                player.snapTo(arena.getX()+.5,arena.getY(),arena.getZ()-2.5,0,0);level.getChunkSource().move(player);
                boolean[] started={false};timeline(helper).each(()->{if(!started[0]&&level.isPositionEntityTicking(arena)){started[0]=true;bossCatalogAcceptance(helper,player,0);}});
            });
        });
    }
    private static void bossCatalogAcceptance(GameTestHelper helper,ServerPlayer player,int index){
        var level=player.level();var p=br.com.prisonrankup.data.PrisonData.get(level).profile(player);
        var at=PrisonWorld.bossSpawn(p.plotId);
        if(index==br.com.prisonrankup.boss.BossCatalog.ALL.size()){
            helper.assertTrue(p.bossKills==12,"Starter and eleven catalogue encounters award exactly twelve kills");
            helper.assertTrue(p.spawnerItems.getOrDefault("bone",0)>0&&p.spawnerItems.getOrDefault("nether",0)>0&&p.spawnerItems.getOrDefault("void",0)>0,"All spawner families are obtainable from corresponding bosses");
            level.setChunkForced(at.getX()>>4,at.getZ()>>4,false);player.discard();
            System.out.println("PRISON_BOSS_CATALOG: all eleven registered tickets/summons/forms/death animations/chests/claims passed");helper.succeed();return;
        }
        p.rank=17;p.highestRank=17;p.prestige=3;player.setHealth(20);
        player.snapTo(at.getX()+.5,at.getY(),at.getZ()-2.5,0,0);
        var kind=br.com.prisonrankup.boss.BossCatalog.ALL.get(index);
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new net.minecraft.world.item.ItemStack(br.com.prisonrankup.boss.BossManager.ticket(kind.id())));
        helper.assertTrue(br.com.prisonrankup.boss.BossManager.summon(player,kind.id()),"Physical summon succeeds for "+kind.id());
        helper.assertTrue(player.getMainHandItem().isEmpty(),"One physical ticket consumed for "+kind.id());
        var bosses=level.getEntitiesOfClass(br.com.prisonrankup.boss.GoblinKingEntity.class,new net.minecraft.world.phys.AABB(at).inflate(6));
        helper.assertTrue(bosses.size()==1&&bosses.get(0).kind().id().equals(kind.id()),"Exactly one correctly synchronized form for "+kind.id());
        var boss=bosses.get(0);
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new net.minecraft.world.item.ItemStack(br.com.prisonrankup.equipment.EquipmentItems.swordItem(17)));
        var sword=br.com.prisonrankup.equipment.EquipmentItems.held(player);sword.xp=50000;
        attackUntilDefeated(helper,player,boss,()->timeline(helper).after(35,()->{
            helper.assertTrue(boss.isRemoved()&&level.getBlockState(at.offset(0,0,2)).is(Blocks.BARREL),"Bounded cinematic produces physical chest for "+kind.id());
            // This fixture carries Prestige 3 (+30%) and the first Money trait (+2%).
            long before=p.money,expected=kind.money()*132/100;
            helper.assertTrue(br.com.prisonrankup.boss.BossManager.claim(player)&&p.money==before+expected,"Correct Prestige and trait reward for "+kind.id());
            helper.assertFalse(br.com.prisonrankup.boss.BossManager.claim(player),"Second reward claim rejected for "+kind.id());
            bossCatalogAcceptance(helper,player,index+1);
        }));
    }
    private static int count(ServerPlayer player,net.minecraft.world.item.Item item) {
        return player.getInventory().getNonEquipmentItems().stream().filter(s->s.is(item)).mapToInt(net.minecraft.world.item.ItemStack::getCount).sum();
    }
    private static boolean mineReady(SchematicWorldData data, int rank) {
        return data.ready("mine:" + rank) && data.mines.containsKey(rank) && data.mines.get(rank).cursor == -1;
    }
    private static long progress(PrisonWorldData data) {
        long total = 0;
        for (var entry : data.structures.entrySet()) {
            String key=entry.getKey();int volume=key.startsWith("polish_")?PolishUpgrade.volume(key):key.startsWith("deep_")?DeepUpgrade.volume(key):key.startsWith("fantasy_")?FantasyUpgrade.volume(key):key.startsWith("road_safety:")?new RoadSafety(Integer.parseInt(key.substring(12))).volume():key.equals("hub_finish_6")?HubRefinement.VOLUME:key.equals("service_access")?ServiceAccess.VOLUME:key.equals("market")?MarketStalls.VOLUME:key.startsWith("road_detail:")?new RoadRefinement(Integer.parseInt(key.substring(12))).volume():key.startsWith("mine_decor:")?MineDecor.VOLUME:key.startsWith("road:")?new PrisonRoad(Integer.parseInt(key.substring(5))).volume():new PrisonBlueprint(key).volume();
            total+=entry.getValue()==-1?volume:entry.getValue();
        }
        for (var state : data.mines.values()) total += state.cursor == -1 ? Mine.VOLUME : state.cursor;
        return total;
    }
}
