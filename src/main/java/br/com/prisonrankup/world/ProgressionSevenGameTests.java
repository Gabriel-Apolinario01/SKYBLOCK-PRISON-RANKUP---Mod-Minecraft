package br.com.prisonrankup.world;

import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import br.com.prisonrankup.game.*;
import br.com.prisonrankup.farm.*;
import br.com.prisonrankup.equipment.HarvestHoe;

public final class ProgressionSevenGameTests {
    @br.com.prisonrankup.compat.DeepTest(template="empty",timeoutTicks=200,batch="progression_seven")
    public static void progressSurvivesClosingAndReopeningStorage(GameTestHelper h) {
        try { checkProfileFiles(h); }
        catch (java.io.IOException failure) { throw new java.io.UncheckedIOException(failure); }
        h.succeed();
    }

    private static void checkProfileFiles(GameTestHelper h) throws java.io.IOException {
        var level = h.getLevel();
        var player = new net.neoforged.neoforge.common.util.FakePlayer(level,new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"save-returning"));
        var teammate = new net.neoforged.neoforge.common.util.FakePlayer(level,new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"save-second"));
        var world = java.nio.file.Files.createTempDirectory("sky-prison-reopen-");
        var folder = world.resolve("dimensions/minecraft/overworld/data");
        var file = folder.resolve("prisonrankup/prisonrankup_players.dat");
        try {
            var original = new br.com.prisonrankup.data.PrisonData();
            var p = original.profile(player);
            p.initialized = true; p.rank = p.highestRank = 6; p.money = 90001;
            original.profile(teammate).money = 42;
            // Reconstruct the exact pre-1.0 disk format, including both UUIDs.
            var legacy = new net.minecraft.nbt.CompoundTag();
            var entries = new net.minecraft.nbt.CompoundTag();
            for (var who : java.util.List.of(player, teammate))
                entries.putString(who.getUUID().toString(), br.com.prisonrankup.data.PrisonData.JSON.toJson(original.profile(who)));
            legacy.putInt("schema", 1); legacy.putInt("nextPlot", 2); legacy.put("players", entries);
            var root = new net.minecraft.nbt.CompoundTag(); root.put("data", legacy);
            java.nio.file.Files.createDirectories(file.getParent());
            net.minecraft.nbt.NbtIo.writeCompressed(root, file);
            br.com.prisonrankup.data.PlayerProgressFiles.prepare(world);
            var type = br.com.prisonrankup.compat.SaveTypes.of("prisonrankup_players", br.com.prisonrankup.data.PrisonData::new,
                br.com.prisonrankup.data.PrisonData::load, data -> data.save(new net.minecraft.nbt.CompoundTag()));
            try (var session = new net.minecraft.world.level.storage.SavedDataStorage(folder,level.getServer().getFixerUpper(),level.registryAccess())) {
                var loaded = java.util.Objects.requireNonNull(session.get(type)); var active = loaded.profile(player);
                h.assertTrue(active.initialized && active.pickaxeId.equals(p.pickaxeId) && active.money == p.money, "Legacy save resumes with its original identity");
                for (long i = 0; i < 9000; i++) { active.plantedCrops.put(i, "wheat"); active.cropNextGrowth.put(i, 23456L); }
                active.tokens = 1234;
                h.assertTrue(br.com.prisonrankup.data.PrisonData.JSON.toJson(active).length() > 65535, "Regression fixture exceeds the old NBT string limit");
                loaded.setDirty();
            }
            br.com.prisonrankup.data.PlayerProgressFiles.prepare(world);
            try (var reopened = new net.minecraft.world.level.storage.SavedDataStorage(folder,level.getServer().getFixerUpper(),level.registryAccess())) {
                var loaded = java.util.Objects.requireNonNull(reopened.get(type)); var active = loaded.profile(player);
                h.assertTrue(active.initialized && active.rank == 6 && active.money == 90001 && active.tokens == 1234 && active.plotId == p.plotId &&
                    active.pickaxeId.equals(p.pickaxeId) && active.plantedCrops.size() == 9000 && active.cropNextGrowth.get(8999L) == 23456L,
                    "Reopened large profile retains its prison, island, wallet, equipment and crop timers");
                h.assertTrue(loaded.profile(teammate).money == 42 && loaded.profile(teammate).plotId != active.plotId, "Other UUID retains its own data");
            }
            byte[] damaged = new byte[]{1, 2, 3};
            java.nio.file.Files.write(file, damaged);
            br.com.prisonrankup.data.PlayerProgressFiles.prepare(world);
            try (var restored = new net.minecraft.world.level.storage.SavedDataStorage(folder,level.getServer().getFixerUpper(),level.registryAccess())) {
                h.assertTrue(restored.get(type).profile(player).money == p.money, "Unreadable primary restores the previous verified checkpoint");
            }
            java.nio.file.Files.delete(file.resolveSibling(file.getFileName() + ".backup"));
            java.nio.file.Files.write(file, damaged);
            boolean stopped = false;
            try { br.com.prisonrankup.data.PlayerProgressFiles.prepare(world); }
            catch (IllegalStateException expected) { stopped = true; }
            h.assertTrue(stopped && java.util.Arrays.equals(damaged,java.nio.file.Files.readAllBytes(file)), "Unreadable primary without backup is kept intact");
            java.nio.file.Files.delete(file);
            var mapFile = world.resolve("dimensions/prisonrankup/prison/data/prisonrankup/schematic_world06.dat");
            java.nio.file.Files.createDirectories(mapFile.getParent());
            var mapRoot = new net.minecraft.nbt.CompoundTag(); var mapData = new SchematicWorldData();
            mapData.request("island:0"); mapRoot.put("data", mapData.save()); net.minecraft.nbt.NbtIo.writeCompressed(mapRoot, mapFile);
            stopped = false;
            try { br.com.prisonrankup.data.PlayerProgressFiles.prepare(world); }
            catch (IllegalStateException expected) { stopped = true; }
            h.assertTrue(stopped && java.nio.file.Files.notExists(file), "Existing island without its player registry cannot become a new prison");
            // The independent world save may have progressed past the last player checkpoint.
            var checkpoint = file.resolveSibling(file.getFileName() + ".backup");
            net.minecraft.nbt.NbtIo.writeCompressed(root, checkpoint);
            for (String missing : java.util.List.of("island:2", "plot:2")) {
                var newerMap = new SchematicWorldData();
                newerMap.request("island:0");
                newerMap.request(missing);
                mapRoot.put("data", newerMap.save());
                net.minecraft.nbt.NbtIo.writeCompressed(mapRoot, mapFile);
                stopped = false;
                try { br.com.prisonrankup.data.PlayerProgressFiles.prepare(world); }
                catch (IllegalStateException expected) { stopped = true; }
                h.assertTrue(stopped && java.nio.file.Files.notExists(file) && java.nio.file.Files.exists(checkpoint),
                    "A stale checkpoint cannot authorize reallocation of " + missing);
            }
            mapRoot.put("data", mapData.save());
            net.minecraft.nbt.NbtIo.writeCompressed(mapRoot, mapFile);
            br.com.prisonrankup.data.PlayerProgressFiles.prepare(world);
            h.assertTrue(java.nio.file.Files.mismatch(file, checkpoint) == -1,
                "A matching owner registry restores the missing primary");
            // A visitor can be sent home from a retiring Plot before using Start.
            mapData.request("island:1");
            mapRoot.put("data", mapData.save());
            net.minecraft.nbt.NbtIo.writeCompressed(mapRoot, mapFile);
            br.com.prisonrankup.data.PlayerProgressFiles.prepare(world);
            h.assertTrue(java.nio.file.Files.mismatch(file, checkpoint) == -1,
                "A returning visitor keeps the island reserved for their existing profile");
            original.profile(teammate).plotId = p.plotId;
            original.profile(teammate).primaryPlotDeleted = true;
            stopped = false;
            try { br.com.prisonrankup.data.PrisonData.load(original.save(new net.minecraft.nbt.CompoundTag())); }
            catch (IllegalStateException expected) { stopped = true; }
            h.assertTrue(stopped, "Deleting a Plot cannot make its island available to another profile");
        } finally {
            try (var paths = java.nio.file.Files.walk(world)) {
                for (var path : paths.sorted(java.util.Comparator.reverseOrder()).toList()) java.nio.file.Files.deleteIfExists(path);
            }
        }
    }

    @br.com.prisonrankup.compat.DeepTest(template="empty",timeoutTicks=1200,batch="progression_seven")
    public static void mossAzaleasRespectIslandTreeRanks(GameTestHelper h) {
        var level = PrisonWorld.level(h.getLevel().getServer());
        int id = 2751; var world = SchematicWorldData.get(level); world.request("island:" + id);
        // This test needs an owned island and a patch of moss. World generation has its own tests.
        var job = world.jobs.get("island:" + id);
        var definition = SchematicCatalog.get("island");
        job.cursor = job.checked = definition.nonAir() - definition.markers().size();
        job.complete = true;
        var player = new net.neoforged.neoforge.common.util.FakePlayer(level,new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"tree-rank"));
        var p = br.com.prisonrankup.data.PrisonData.get(level).profile(player);
        p.initialized = true; p.plotId = id;
        var ground = PrisonWorld.islandSpawn(id).offset(3, 3, 0);
        level.setBlockAndUpdate(ground, Blocks.MOSS_BLOCK.defaultBlockState());
        player.snapTo(ground.getX()+2, ground.getY()+1, ground.getZ(), 0, 0);
        var hit = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(ground), net.minecraft.core.Direction.UP, ground, false);
        for (int rank : new int[]{2, 5, 6}) {
            p.rank = p.highestRank = rank;
            for (var block : java.util.List.of(Blocks.AZALEA, Blocks.FLOWERING_AZALEA, Blocks.BIRCH_SAPLING, Blocks.OAK_SAPLING)) {
                level.setBlockAndUpdate(ground.above(), Blocks.AIR.defaultBlockState());
                var stack = new net.minecraft.world.item.ItemStack(block, 2);
                player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, stack);
                stack.useOn(new net.minecraft.world.item.context.UseOnContext(player,net.minecraft.world.InteractionHand.MAIN_HAND,hit));
                h.assertTrue(level.getBlockState(ground.above()).is(rank == 6 ? block : Blocks.AIR), "Tree placement enforces Rank G for " + block + " at rank " + rank);
                if (rank < 6) h.assertTrue(player.getMainHandItem().getCount() == 2, "Rejected sapling retained");
                if (block instanceof net.minecraft.world.level.block.AzaleaBlock azalea) {
                    // Moss can produce an already placed shrub. Bone meal must enforce the same gate.
                    var state = azalea.defaultBlockState(); level.setBlockAndUpdate(ground.above(), state);
                    h.assertTrue(azalea.isValidBonemealTarget(level,ground.above(),state) == (rank == 6), "Generated azalea bone meal follows island owner rank");
                }
            }
        }
        h.succeed();

    }
    @br.com.prisonrankup.compat.DeepTest(template="empty",timeoutTicks=200,batch="progression_seven")
    public static void allKeysStackMigrateAndKeepReceiptLimits(GameTestHelper h){
        var level=PrisonWorld.level(h.getLevel().getServer());var player=new net.neoforged.neoforge.common.util.FakePlayer(level,new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"keys-feedback"));
        var data=br.com.prisonrankup.data.PrisonData.get(level);var p=data.profile(player);p.initialized=true;MenuStar.reconcile(player);
        for(int n=0;n<10;n++){for(String id:br.com.prisonrankup.collection.DeepCrates.IDS)p.keys.put(id,1);br.com.prisonrankup.collection.PhysicalKeys.materialize(player);}
        for(String id:br.com.prisonrankup.collection.DeepCrates.IDS)h.assertTrue(br.com.prisonrankup.collection.PhysicalKeys.available(player,id)==10,"Ten repeated rewards remain spendable for "+id);
        h.assertTrue(player.getInventory().getNonEquipmentItems().stream().filter(br.com.prisonrankup.collection.PhysicalKeys::isKey).count()==4,"Four types occupy four slots, not forty");
        var common=player.getInventory().getNonEquipmentItems().stream().filter(v->v.is(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(br.com.prisonrankup.compat.Ids.of("prisonrankup:common_key")))).findFirst().orElseThrow();
        var old=common.copyWithCount(2);String legacy=java.util.UUID.randomUUID().toString();br.com.prisonrankup.compat.ItemData.mutable(old).putString("DeepKeyReceipt",legacy);p.keyReceipts.put(legacy,new br.com.prisonrankup.collection.PhysicalKeys.Receipt("common",2));
        player.getInventory().setItem(12,old);br.com.prisonrankup.collection.PhysicalKeys.normalize(player);
        h.assertTrue(br.com.prisonrankup.collection.PhysicalKeys.available(player,"common")==12&&!p.keyReceipts.containsKey(legacy),"Legacy receipt moves its exact count into the stackable pool");
        player.getInventory().setItem(13,common.copy());h.assertTrue(br.com.prisonrankup.collection.PhysicalKeys.available(player,"common")==12,"Copied items cannot exceed the saved grant balance");player.getInventory().setItem(13,net.minecraft.world.item.ItemStack.EMPTY);
        br.com.prisonrankup.collection.PhysicalKeys.exchange(player,"common");h.assertTrue(br.com.prisonrankup.collection.PhysicalKeys.available(player,"common")==7&&br.com.prisonrankup.collection.PhysicalKeys.available(player,"epic")==11,"Five Basic Keys become exactly one Epic Key");
        long before=p.cratesOpened;br.com.prisonrankup.collection.PhysicalKeys.open(player,"common");p=data.profile(player);
        h.assertTrue(p.cratesOpened==before+1&&br.com.prisonrankup.collection.PhysicalKeys.available(player,"common")==6,"Opening consumes exactly one from the pooled receipt");
        boolean cooldown=false;try{br.com.prisonrankup.collection.PhysicalKeys.open(player,"common");}catch(IllegalArgumentException ex){cooldown=true;}h.assertTrue(cooldown,"Immediate replay cannot consume another key");
        var saved=br.com.prisonrankup.data.PrisonData.load(data.save(new net.minecraft.nbt.CompoundTag())).profile(player);h.assertTrue(saved.keyReceipts.size()==4&&saved.cratesOpened==before+1,"Pooled key rights survive SavedData serialization");
        System.out.println("SKY_092: all key types stack, old receipts migrate, copies are capped, exchange and opening persist");h.succeed();
    }
    @br.com.prisonrankup.compat.DeepTest(template="empty",timeoutTicks=100,batch="progression_seven")
    public static void fullCreativeInventoryKeepsPendingKeys(GameTestHelper h){
        var level=PrisonWorld.level(h.getLevel().getServer());var player=new net.neoforged.neoforge.common.util.FakePlayer(level,new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"keys-full"));
        var p=br.com.prisonrankup.data.PrisonData.get(level).profile(player);p.initialized=true;player.getAbilities().instabuild=true;MenuStar.reconcile(player);
        for(int i=0;i<36;i++)if(i!=8)player.getInventory().setItem(i,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIRT,64));
        p.keys.put("boss",130);for(int n=0;n<10;n++)br.com.prisonrankup.collection.PhysicalKeys.materialize(player);
        h.assertTrue(p.pendingStacks.size()==3&&p.keyReceipts.values().stream().mapToInt(r->r.remaining).sum()==130&&br.com.prisonrankup.collection.PhysicalKeys.available(player,"boss")==0,"Creative overflow preserves all 130 queued keys");
        player.getInventory().setItem(0,net.minecraft.world.item.ItemStack.EMPTY);br.com.prisonrankup.collection.PhysicalKeys.materialize(player);
        h.assertTrue(br.com.prisonrankup.collection.PhysicalKeys.available(player,"boss")==64&&p.pendingStacks.size()==2,"Only free slot capacity is delivered");
        System.out.println("SKY_092: full Creative inventory keeps keys pending without loss");h.succeed();
    }
    @br.com.prisonrankup.compat.DeepTest(template="empty",timeoutTicks=100,batch="progression_seven")
    public static void spawnerMoneyBonusesMatchDirectStorageAndInventorySales(GameTestHelper h){
        var level=PrisonWorld.level(h.getLevel().getServer());var player=new net.neoforged.neoforge.common.util.FakePlayer(level,new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"spawner-bonus"));
        var p=br.com.prisonrankup.data.PrisonData.get(level).profile(player);p.initialized=true;p.prestige=2;p.rebirths=3;p.upgrades.put("money",2);p.cosmetics.add("aura_0");p.activeCosmetic="aura_0";var pet=new br.com.prisonrankup.collection.PetData("money",0);pet.equipped=true;p.pets.add(pet);
        p.storedSpawnerDrops.put("minecraft:beef",100L);long stored=br.com.prisonrankup.spawner.SpawnerStorage.sell(p,"minecraft:beef");
        var placed=new br.com.prisonrankup.spawner.SpawnerCatalog.Placed("cow",1,0);placed.stock=100;long automatic=br.com.prisonrankup.spawner.SpawnerStorage.sellPlaced(p,placed);
        h.assertTrue(stored==1368&&automatic==stored&&placed.stock==0,"Prestige, Rebirth, money upgrade, pet and trait bonuses apply once in storage and placed/Auto Sell");
        var menu=new SellItemsMenu(71,player.getInventory(),player);player.containerMenu=menu;menu.getContainer().setItem(0,br.com.prisonrankup.spawner.SpawnerStorageMenu.drop("minecraft:beef",64));menu.getContainer().setItem(1,br.com.prisonrankup.spawner.SpawnerStorageMenu.drop("minecraft:beef",36));
        menu.getContainer().setItem(2,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BEEF,10));long cash=p.money;
        menu.clicked(49,0,net.minecraft.world.inventory.ContainerInput.PICKUP,player);
        h.assertTrue(p.money-cash==1448,"Earned spawner drops get +71% in inventory; ten ordinary/purchased beef retain $80 base sale value");
        long previous=p.money;menu.clicked(49,0,net.minecraft.world.inventory.ContainerInput.PICKUP,player);h.assertTrue(p.money==previous,"Inventory sale cannot be replayed");
        System.out.println("SKY_092: spawner bonuses match all sale routes, with shop resale protected");h.succeed();
    }
    @br.com.prisonrankup.compat.DeepTest(template="empty",timeoutTicks=100,batch="progression_seven")
    public static void petReleaseRequiresReviewAndNewProgressPersists(GameTestHelper h){
        var level=PrisonWorld.level(h.getLevel().getServer());var player=new net.neoforged.neoforge.common.util.FakePlayer(level,new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"pet-feedback"));
        var data=br.com.prisonrankup.data.PrisonData.get(level);var p=data.profile(player);p.initialized=true;p.petShards=200;p.bossFirstClears.add("goblin");p.bossTrialTier=1;p.contractsCompleted.put("mining",9);
        var pet=new br.com.prisonrankup.collection.PetData("xp",0);pet.xp=1000;p.pets.add(pet);
        br.com.prisonrankup.collection.TraitMilestones.claim(p,0);p.activeCosmetic="aura_0";br.com.prisonrankup.collection.PetCare.upgrade(p,pet.id);
        h.assertTrue(MenuViews.create(player,"pet_"+pet.id).choices().stream().anyMatch(c->c.action().equals("petupgrade"))&&MenuViews.create(player,"pet_"+pet.id).choices().stream().anyMatch(c->c.argument().equals("pet_release_"+pet.id)),"Pet upgrades and release review are reachable");
        var saved=br.com.prisonrankup.data.PrisonData.load(data.save(new net.minecraft.nbt.CompoundTag())).profile(player);
        h.assertTrue(saved.petShards==120&&saved.pets.getFirst().id.equals(pet.id)&&saved.pets.getFirst().xp==1000&&saved.pets.getFirst().rarity==1&&saved.bossFirstClears.contains("goblin")&&saved.bossTrialTier==1&&saved.cosmetics.contains("aura_0"),"New currencies, pets, first clears, difficulty and traits survive reload");
        GameActions.execute(player,"petrelease",pet.id);h.assertTrue(p.pets.size()==1,"An unreviewed release request is rejected");
        h.runAfterDelay(5,()->{GameActions.execute(player,"page","pet_release_"+pet.id);h.assertTrue(MenuNavigation.back(player.getUUID(),"pet_release_"+pet.id).equals("pet_"+pet.id),"Back returns to this pet");});
        h.runAfterDelay(10,()->{GameActions.execute(player,"petrelease",pet.id);h.assertTrue(p.pets.isEmpty()&&p.petShards==150,"Confirmed release removes only the chosen companion and returns Shards");});
        h.runAfterDelay(15,()->{GameActions.execute(player,"petrelease",pet.id);h.assertTrue(p.petShards==150,"Release cannot be replayed");System.out.println("SKY_092: pet review, exact release, upgrade persistence and trait milestones passed");h.succeed();});
    }
    @br.com.prisonrankup.compat.DeepTest(template="empty",timeoutTicks=2000,batch="progression_seven")
    public static void bossTrialsUseRealDamagePersistAndStopTicketLoops(GameTestHelper h){
        var level=PrisonWorld.level(h.getLevel().getServer());var world=SchematicWorldData.get(level);world.request("arena:2701");boolean[] done={false};
        h.onEachTick(()->{if(done[0])return;h.assertTrue(world.jobs.get("arena:2701").error.isEmpty(),"Trial arena generation failed");if(!world.ready("arena:2701"))return;done[0]=true;
            var player=new net.neoforged.neoforge.common.util.FakePlayer(level,new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"boss-feedback"));var p=br.com.prisonrankup.data.PrisonData.get(level).profile(player);p.initialized=true;p.plotId=2701;p.rank=p.highestRank=17;p.bossKills=3;p.bossTrialTier=1;
            MenuStar.reconcile(player);br.com.prisonrankup.equipment.MainEquipment.reconcile(player);var sword=p.swords.get(p.mainSwordId);sword.tier=4;sword.xp=br.com.prisonrankup.equipment.EquipmentExperience.threshold(10,true);
            for(int i=0;i<36;i++)if(br.com.prisonrankup.equipment.MainEquipment.active(player,player.getInventory().getItem(i))){player.getInventory().setSelectedSlot(i);break;}
            br.com.prisonrankup.equipment.EquipmentItems.update(player.getMainHandItem(),sword);player.getInventory().setItem(6,new net.minecraft.world.item.ItemStack(br.com.prisonrankup.boss.BossManager.ticket("goblin_king"),2));
            var spawn=PrisonWorld.bossSpawn(p.plotId);player.snapTo(spawn.getX()+.5,spawn.getY(),spawn.getZ()+2.5,0,0);
            for(int run=0;run<2;run++){
                h.assertTrue(br.com.prisonrankup.boss.BossManager.summon(player,"goblin_king"),"Valid ticket summons selected Trial");var data=br.com.prisonrankup.boss.BossSavedData.get(level.getServer());var e=data.pending(player.getUUID());var boss=(br.com.prisonrankup.boss.GoblinKingEntity)level.getEntity(e.id);float maximum=e.maxHealth;
                br.com.prisonrankup.boss.BossManager.attack(new net.neoforged.neoforge.event.entity.player.AttackEntityEvent(player,boss));
                h.assertTrue(e.health>0&&Math.abs((maximum-e.health)-br.com.prisonrankup.equipment.SwordEnchants.damage(sword))<.01,"Old finisher-qualified sword deals real damage instead of instantly killing the Boss");
                var restored=br.com.prisonrankup.boss.BossSavedData.load(data.save(new net.minecraft.nbt.CompoundTag())).pending(player.getUUID());h.assertTrue(restored.maxHealth==maximum&&restored.health==e.health&&restored.trialTier==1&&restored.reward.equals(e.reward),"Trial health and rewards are fixed across reload");
                for(int n=0;n<1000&&e.health>0;n++){e.lastHitTick=-1000;br.com.prisonrankup.boss.BossManager.attack(new net.neoforged.neoforge.event.entity.player.AttackEntityEvent(player,boss));}
                h.assertTrue(e.health==0,"Normal damage eventually defeats the Trial");for(int n=0;n<30;n++)br.com.prisonrankup.boss.BossManager.entityTick(boss);
                h.assertTrue(br.com.prisonrankup.boss.BossManager.claim(player),"Trial loot is claimable");h.assertFalse(br.com.prisonrankup.boss.BossManager.claim(player),"Trial loot cannot be reclaimed");
            }
            h.assertTrue(p.pendingItems.getOrDefault("prisonrankup:goblin_overlord_ticket",0)==1&&p.keys.getOrDefault("boss",0)==2&&p.keys.getOrDefault("epic",0)==2,"Only first clear grants next ticket; both Trials award Boss and Epic Keys");
            h.assertTrue(br.com.prisonrankup.collection.DeepCrates.rewards("boss").stream().noneMatch(r->r.kind().equals("ticket")),"Default Boss Crate cannot restart the ticket loop");
            System.out.println("SKY_092: actual summon, sword attacks, Trial persistence, defeat, loot replay and ticket-cycle checks passed");h.succeed();
        });
    }


    @br.com.prisonrankup.compat.DeepTest(template="empty",timeoutTicks=100,batch="progression_seven")
    public static void contractsUseActualActionsAndAdvertiseReadyRewards(GameTestHelper h){
        var level=PrisonWorld.level(h.getLevel().getServer());var player=new net.neoforged.neoforge.common.util.FakePlayer(level,new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"contracts-feedback"));
        var p=br.com.prisonrankup.data.PrisonData.get(level).profile(player);p.initialized=true;p.backpackTier=3;
        h.assertTrue(MenuViews.create(player,"home").choices().stream().anyMatch(c->c.argument().equals("contracts")),"Personal menu exposes Contracts");
        GameActions.execute(player,"contractaccept","mining");var job=p.activeContracts.get("mining");h.assertTrue(job!=null,"Accept button routes to a saved contract");
        h.assertTrue(MenuViews.create(player,"contracts").choices().stream().anyMatch(c->c.action().equals("contractclaim")&&!c.enabled()),"Incomplete contract claim is disabled");
        for(int n=0;n<job.goal;n++)h.assertTrue(br.com.prisonrankup.core.Economy.mine(p,0,"minecraft:oak_log",20),"New accepted mine work is counted");
        h.assertTrue(MenuViews.objective(p).startsWith("Contract reward ready!"),"HUD advertises a completed active contract");
        h.runAfterDelay(5,()->{
            long cash=job.money,tokens=p.tokens+job.tokens;GameActions.execute(player,"contractclaim",job.receipt);
            h.assertTrue(p.activeContracts.isEmpty()&&p.money==cash&&p.tokens==tokens&&p.contractsCompleted.get("mining")==1,"Claim button pays the quote once and unlocks the next contract");
            h.assertTrue(MenuViews.create(player,"contracts").choices().stream().anyMatch(c->c.action().equals("contractaccept")&&c.argument().equals("mining")),"Next repeatable contract is available after claim");
            System.out.println("SKY_FEEDBACK: actual accept/mine/claim actions, locked claims, HUD reward readiness and repeatable offers passed");h.succeed();
        });
    }
    @br.com.prisonrankup.compat.DeepTest(template="empty",timeoutTicks=100,batch="progression_seven")
    public static void storedDropsNeverOverflowAndLegacyQueuesRecover(GameTestHelper h){
        var level=PrisonWorld.level(h.getLevel().getServer());var player=new net.neoforged.neoforge.common.util.FakePlayer(level,new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"stored-drops-fix"));
        var data=br.com.prisonrankup.data.PrisonData.get(level);var p=data.profile(player);p.initialized=true;p.spawnerStorageRevision=0;p.pendingItems.put("minecraft:beef",500000);p.money=1234;p.spawnerAutoSell.add("cow");
        MenuStar.reconcile(player);player.getAbilities().instabuild=true;for(int slot=0;slot<36;slot++)if(slot!=8)player.getInventory().setItem(slot,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIRT,64));
        ShopService.deliver(player);h.assertTrue(p.pendingItems.isEmpty()&&p.storedSpawnerDrops.get("minecraft:beef")==500000,"Legacy flood moves out of automatic delivery without losing drops");
        br.com.prisonrankup.spawner.SpawnerStorageMenu.withdraw(player,"cow",false);h.assertTrue(p.storedSpawnerDrops.get("minecraft:beef")==500000&&player.getInventory().countItem(net.minecraft.world.item.Items.BEEF)==0,"A full Creative inventory cannot discard withdrawn drops");
        player.getInventory().setItem(4,br.com.prisonrankup.spawner.SpawnerStorageMenu.drop("minecraft:beef",60));
        br.com.prisonrankup.spawner.SpawnerStorageMenu.withdraw(player,"cow",true);h.assertTrue(player.getInventory().getItem(4).getCount()==64&&p.storedSpawnerDrops.get("minecraft:beef")==499996,"Partial space transfers only four, never silently consumes the remaining sixty");
        for(int i=0;i<60;i++){ShopService.deliver(player);MenuStar.deliver(player);}h.assertTrue(p.storedSpawnerDrops.get("minecraft:beef")==499996,"Storage is not an automatic delivery queue");
        br.com.prisonrankup.core.ActiveContracts.accept(p,"mining");br.com.prisonrankup.core.ActiveContracts.record(p,"mining","A");var job=p.activeContracts.get("mining");
        var saved=br.com.prisonrankup.data.PrisonData.load(data.save(new net.minecraft.nbt.CompoundTag())).profile(player);h.assertTrue(saved.storedSpawnerDrops.equals(p.storedSpawnerDrops)&&saved.spawnerAutoSell.contains("cow")&&saved.money==1234,"Actual player SavedData preserves drops, purchased upgrade and wallet");
        h.assertTrue(saved.activeContracts.get("mining").progress==1&&saved.activeContracts.get("mining").receipt.equals(job.receipt)&&saved.activeContracts.get("mining").money==job.money,"Accepted contract receipt, frozen reward and progress survive real SavedData reload");
        var oldConfig=br.com.prisonrankup.data.PrisonData.JSON.fromJson("{\"economyRevision\":8}",br.com.prisonrankup.core.Balance.Config.class);oldConfig.rankCosts[0]=5300;oldConfig.validate();h.assertTrue(oldConfig.spawnerPaybackSeconds==7200&&oldConfig.spawnerStackExponentPercent==65&&oldConfig.rankCosts[0]==5300,"Existing configuration gains new production fields without replacing custom economy tables");
        var menu=MenuViews.create(player,"stored_drop_cow");h.assertTrue(menu.choices().stream().anyMatch(c->c.action().equals("withdrawdropstack"))&&menu.choices().stream().anyMatch(c->c.action().equals("sellstoreddrops")),"Manual withdrawal and stored sale are reachable");
        h.assertTrue(MenuNavigation.back(player.getUUID(),"stored_drop_cow").equals("drop_storage")&&MenuNavigation.back(player.getUUID(),"drop_storage").equals("sell"),"Storage Back remains in the Sell flow");
        System.out.println("SKY_FEEDBACK: legacy queue recovery, no automatic refill, Creative/full/partial inventory, real SavedData and storage navigation passed");h.succeed();
    }
    @br.com.prisonrankup.compat.DeepTest(template="empty",timeoutTicks=1500,batch="progression_seven")
    public static void islandDefaultRespawnUsesOriginalBedrockAndPersists(GameTestHelper h){
        var level=h.getLevel().getServer().overworld();var island=PrisonWorld.level(level.getServer());int id=2501;
        var world=SchematicWorldData.get(island);boolean[] done={false};
        var player=new net.neoforged.neoforge.common.util.FakePlayer(level,new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"spawn-default"));
        var p=br.com.prisonrankup.data.PrisonData.get(level).profile(player);p.plotId=id;
        IslandRespawn.installIfMissing(player);
        h.assertTrue(player.getRespawnConfig()==null&&IslandRespawn.fallback(player,net.minecraft.world.level.portal.TeleportTransition.DO_NOTHING,false)==null,"Uninitialized players keep the vanilla spawn behavior");
        p.initialized=true;var marker=PrisonWorld.islandSpawn(id);
        var early=player.findRespawnPositionAndUseSpawnBlock(true,net.minecraft.world.level.portal.TeleportTransition.DO_NOTHING);
        h.assertTrue(early.newLevel()==island&&net.minecraft.core.BlockPos.containing(early.position()).equals(marker)&&island.getBlockState(marker.below()).is(Blocks.BEDROCK),"A death before first island generation creates only the safe original bedrock anchor");
        h.onEachTick(()->{
            if(done[0])return;var job=world.jobs.get("island:"+id);h.assertTrue(job.error.isEmpty(),"Respawn island generation: "+job.error);if(!world.ready("island:"+id))return;done[0]=true;
            IslandRespawn.setDefault(player);var configured=player.getRespawnConfig();
            h.assertTrue(configured!=null&&configured.forced()&&configured.respawnData().dimension().equals(PrisonWorld.KEY)&&configured.respawnData().pos().equals(marker),"Starting Sky Prison sets the player's own island feet position as the forced default");
            h.assertTrue(island.getBlockState(marker.below()).is(Blocks.BEDROCK)&&island.isEmptyBlock(marker)&&island.isEmptyBlock(marker.above()),"Default arrival uses the original schematic bedrock and clear headroom");
            var target=player.findRespawnPositionAndUseSpawnBlock(true,net.minecraft.world.level.portal.TeleportTransition.DO_NOTHING);
            h.assertTrue(target.newLevel()==island&&net.minecraft.core.BlockPos.containing(target.position()).equals(marker)&&target.yRot()==PrisonWorld.islandYaw(),"Actual vanilla respawn resolution chooses the island dimension, marker and facing directly");
            var saved=net.minecraft.server.level.ServerPlayer.RespawnConfig.CODEC.encodeStart(com.mojang.serialization.JsonOps.INSTANCE,configured).getOrThrow();
            var restored=net.minecraft.server.level.ServerPlayer.RespawnConfig.CODEC.parse(com.mojang.serialization.JsonOps.INSTANCE,saved).getOrThrow();
            h.assertTrue(configured.equals(restored),"The native respawn config preserves dimension, coordinates, forced flag and facing when saved");
            player.setRespawnPosition(null,false);target=player.findRespawnPositionAndUseSpawnBlock(true,net.minecraft.world.level.portal.TeleportTransition.DO_NOTHING);
            h.assertTrue(target.newLevel()==island&&net.minecraft.core.BlockPos.containing(target.position()).equals(marker),"An initialized legacy player with no spawn config resolves directly to the island");
            IslandRespawn.installIfMissing(player);h.assertTrue(player.getRespawnConfig()!=null&&player.getRespawnConfig().respawnData().dimension().equals(PrisonWorld.KEY),"Legacy migration installs the island default");
            System.out.println("SKY_NINE_RESPAWN: pre-generation anchor accepted, generated bedrock marker, native config persistence, legacy default and direct island resolution passed");h.succeed();
        });
    }
    @br.com.prisonrankup.compat.DeepTest(template="empty",timeoutTicks=200,batch="progression_seven")
    public static void vanillaBedOverridesIslandAndMissingBedFallsBack(GameTestHelper h){
        var level=h.getLevel().getServer().overworld();var island=PrisonWorld.level(level.getServer());
        var player=new net.neoforged.neoforge.common.util.FakePlayer(level,new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"spawn-bed"));
        var p=br.com.prisonrankup.data.PrisonData.get(level).profile(player);p.initialized=true;p.plotId=2502;
        var marker=PrisonWorld.islandSpawn(p.plotId);island.setBlock(marker.below(),Blocks.BEDROCK.defaultBlockState(),2);island.setBlock(marker,Blocks.AIR.defaultBlockState(),2);island.setBlock(marker.above(),Blocks.AIR.defaultBlockState(),2);
        IslandRespawn.setDefault(player);var foot=new net.minecraft.core.BlockPos(401,180,401);var head=foot.east();
        for(int x=-3;x<=3;x++)for(int z=-3;z<=3;z++){
            var at=foot.offset(x,0,z);level.setBlock(at.below(),Blocks.STONE.defaultBlockState(),2);level.setBlock(at,Blocks.AIR.defaultBlockState(),2);level.setBlock(at.above(),Blocks.AIR.defaultBlockState(),2);
        }
        var bed=net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(br.com.prisonrankup.compat.Ids.of("minecraft:red_bed")).defaultBlockState().setValue(net.minecraft.world.level.block.BedBlock.FACING,net.minecraft.core.Direction.EAST);
        level.setBlock(foot,bed.setValue(net.minecraft.world.level.block.BedBlock.PART,net.minecraft.world.level.block.state.properties.BedPart.FOOT),2);
        level.setBlock(head,bed.setValue(net.minecraft.world.level.block.BedBlock.PART,net.minecraft.world.level.block.state.properties.BedPart.HEAD),2);
        player.snapTo(foot.getX()+.5,foot.getY(),foot.getZ()+1.5,45,0);player.startSleepInBed(head);var bedConfig=player.getRespawnConfig();
        h.assertTrue(bedConfig!=null&&!bedConfig.forced()&&bedConfig.respawnData().dimension().equals(net.minecraft.world.level.Level.OVERWORLD)&&bedConfig.respawnData().pos().equals(head),"Using an ordinary bed replaces the island default through vanilla code");
        IslandRespawn.installIfMissing(player);h.assertTrue(player.getRespawnConfig().equals(bedConfig),"Login migration never replaces a player's chosen bed");
        var target=player.findRespawnPositionAndUseSpawnBlock(true,net.minecraft.world.level.portal.TeleportTransition.DO_NOTHING);
        h.assertTrue(target.newLevel()==level&&target.position().distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(head))<16,"A valid bed in another dimension remains the actual respawn destination");
        for(int x=-3;x<=3;x++)for(int z=-3;z<=3;z++){
            var at=foot.offset(x,0,z);if(!at.equals(foot)&&!at.equals(head))level.setBlock(at,Blocks.STONE.defaultBlockState(),2);level.setBlock(at.above(),Blocks.STONE.defaultBlockState(),2);
        }
        target=player.findRespawnPositionAndUseSpawnBlock(true,net.minecraft.world.level.portal.TeleportTransition.DO_NOTHING);
        h.assertTrue(target.newLevel()==island&&net.minecraft.core.BlockPos.containing(target.position()).equals(marker),"A blocked bed resolves directly to the own island, never the Overworld default");
        player.setRespawnPosition(bedConfig,false);level.setBlock(head,Blocks.AIR.defaultBlockState(),2);level.setBlock(foot,Blocks.AIR.defaultBlockState(),2);
        target=player.findRespawnPositionAndUseSpawnBlock(true,net.minecraft.world.level.portal.TeleportTransition.DO_NOTHING);
        h.assertTrue(target.newLevel()==island&&net.minecraft.core.BlockPos.containing(target.position()).equals(marker),"A broken bed uses the same direct island fallback");
        System.out.println("SKY_NINE_RESPAWN: real vanilla bed selection, preserved override, blocked bed and broken bed fallback passed");h.succeed();
    }
    @br.com.prisonrankup.compat.DeepTest(template="empty",timeoutTicks=1500,batch="progression_seven")
    public static void respawnPreservesBlockedAnchorAndDoesNotTeleportAgain(GameTestHelper h){
        var level=PrisonWorld.level(h.getLevel().getServer());int[] teleports={0};
        var world=SchematicWorldData.get(level);world.request("island:2503");boolean[] done={false};
        h.onEachTick(()->{
        if(done[0])return;var job=world.jobs.get("island:2503");h.assertTrue(job.error.isEmpty(),"Blocked-anchor island generation: "+job.error);if(!world.ready("island:2503"))return;done[0]=true;
        var player=new net.neoforged.neoforge.common.util.FakePlayer(level,new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"spawn-event")){
            @Override public boolean teleportTo(net.minecraft.server.level.ServerLevel destination,double x,double y,double z,java.util.Set<net.minecraft.world.entity.Relative> relatives,float yaw,float pitch,boolean reset){teleports[0]++;return true;}
        };
        var p=br.com.prisonrankup.data.PrisonData.get(level).profile(player);p.initialized=true;p.plotId=2503;
        var marker=PrisonWorld.islandSpawn(p.plotId);level.setBlock(marker.below(),Blocks.BEDROCK.defaultBlockState(),2);level.setBlock(marker,Blocks.DIAMOND_BLOCK.defaultBlockState(),2);level.setBlock(marker.above(),Blocks.EMERALD_BLOCK.defaultBlockState(),2);
        level.setBlock(marker.above(2),Blocks.AIR.defaultBlockState(),2);level.setBlock(marker.above(3),Blocks.AIR.defaultBlockState(),2);
        IslandRespawn.setDefault(player);var target=player.findRespawnPositionAndUseSpawnBlock(true,net.minecraft.world.level.portal.TeleportTransition.DO_NOTHING);var feet=net.minecraft.core.BlockPos.containing(target.position());
        h.assertTrue(target.newLevel()==level&&feet.distSqr(marker)<256&&level.getBlockState(feet).getCollisionShape(level,feet).isEmpty()&&level.getBlockState(feet.above()).getCollisionShape(level,feet.above()).isEmpty(),"An obstructed island marker finds nearby safe headroom");
        h.assertTrue(level.getBlockState(marker).is(Blocks.DIAMOND_BLOCK)&&level.getBlockState(marker.above()).is(Blocks.EMERALD_BLOCK)&&level.getBlockState(marker.below()).is(Blocks.BEDROCK),"Fallback never destroys the player's blocks or original anchor");
        player.snapTo(target.position().x,target.position().y,target.position().z,target.yRot(),target.xRot());var arrived=player.position();
        GameEvents.respawn(new net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerRespawnEvent(player,false));
        h.assertTrue(teleports[0]==0&&player.position().equals(arrived),"Post-respawn equipment recovery does not send a second teleport to the lobby or island");
        h.assertTrue(MenuStar.valid(player,player.getInventory().getItem(8))&&player.getInventory().countItem(PrisonItems.HOE.get())==1,"Removing the extra teleport preserves menu-star and hoe recovery");
        System.out.println("SKY_NINE_RESPAWN: safe obstructed anchor, player block preservation and zero post-respawn teleports passed");h.succeed();
        });
    }
    @br.com.prisonrankup.compat.DeepTest(template="empty",timeoutTicks=120,batch="progression_seven")
    public static void hoeSurvivesDelayedRespawnOnNewPlayerEntity(GameTestHelper h){
        var level=PrisonWorld.level(h.getLevel().getServer());var player=new net.neoforged.neoforge.common.util.FakePlayer(level,new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"hoe-death-delay"));
        var data=br.com.prisonrankup.data.PrisonData.get(level);var p=data.profile(player);p.initialized=true;p.hoeReceived=true;p.hoeXp=54321;p.hoeTier=7;p.hoePrestige=2;p.autoReplant=true;p.hoeAutoSell=true;p.hoeAutoSellEnabled=true;p.hoeEnchants.put("fortune",4);
        MenuStar.reconcile(player);HarvestHoe.recover(player);var original=player.getInventory().getItem(0).copy();String identity=p.hoeId;
        player.setHealth(0);player.getInventory().dropAll();
        h.assertTrue(p.pendingStacks.size()==1,"Death retains the actual bound hoe");boolean[] respawnDone={false};
        h.onEachTick(()->{
            if(respawnDone[0])return;
            MenuStar.deliver(player);br.com.prisonrankup.equipment.MainEquipment.reconcile(player);HarvestHoe.restoreMissing(player);
            h.assertTrue(player.getInventory().countItem(PrisonItems.HOE.get())==0&&p.pendingStacks.size()==1,"Waiting on the death screen must never return items to the dead entity");
        });
        h.runAfterDelay(60,()->{
            respawnDone[0]=true;
            var respawned=new net.neoforged.neoforge.common.util.FakePlayer(level,new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"hoe-new-entity"));respawned.setUUID(player.getUUID());
            GameEvents.respawn(new net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerRespawnEvent(respawned,false));
            h.assertTrue(data.profile(respawned)==p&&p.hoeId.equals(identity),"New player entity retains the save-owned hoe identity");
            h.assertTrue(respawned.getInventory().countItem(PrisonItems.HOE.get())==1&&net.minecraft.world.item.ItemStack.matches(original,respawned.getInventory().getItem(0)),"The original upgraded hoe is delivered once after respawn");
            h.assertTrue(p.hoeXp==54321&&p.hoeTier==7&&p.hoePrestige==2&&p.autoReplant&&p.hoeAutoSell&&p.hoeAutoSellEnabled&&p.hoeEnchants.get("fortune")==4,"XP, evolution, Prestige and permanent enchantments survive death");
            HarvestHoe.restoreMissing(respawned);h.assertTrue(respawned.getInventory().countItem(PrisonItems.HOE.get())==1&&p.pendingStacks.isEmpty(),"Respawn recovery cannot duplicate the hoe");
            System.out.println("SKY_HOE_HOTFIX: 60-tick death wait, new player entity, exact item and progression preservation passed");h.succeed();
        });
    }
    @br.com.prisonrankup.compat.DeepTest(template="empty",timeoutTicks=100,batch="progression_seven")
    public static void missingLegacyHoeRestoresOnceWithFullInventory(GameTestHelper h){
        var level=PrisonWorld.level(h.getLevel().getServer());var player=new net.neoforged.neoforge.common.util.FakePlayer(level,new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"hoe-legacy-fix"));
        player.getAbilities().instabuild=true; // Creative overflow must also keep the bound item queued.
        var p=br.com.prisonrankup.data.PrisonData.get(level).profile(player);p.initialized=true;p.hoeReceived=true;p.hoeXp=18000;p.hoePrestige=3;p.autoReplant=true;p.hoeEnchants.put("token_finder",5);
        MenuStar.reconcile(player);for(int slot=0;slot<36;slot++)if(slot!=8)player.getInventory().setItem(slot,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIRT,64));
        GameEvents.login(new net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent(player));String replacement=p.hoeId;
        HarvestHoe.restoreMissing(player);HarvestHoe.restoreMissing(player);
        h.assertTrue(p.pendingStacks.size()==1&&p.hoeId.equals(replacement),"An already-lost hoe is queued once when inventory is full");
        player.getInventory().setItem(4,net.minecraft.world.item.ItemStack.EMPTY);MenuStar.deliver(player);
        h.assertTrue(HarvestHoe.valid(player,player.getInventory().getItem(4))&&p.pendingStacks.isEmpty(),"Recovery waits for room and delivers the saved progression");
        h.assertTrue(p.hoeXp==18000&&p.hoePrestige==3&&p.autoReplant&&p.hoeEnchants.get("token_finder")==5,"Legacy repair preserves every purchased upgrade");
        var held=player.getInventory().getItem(4);player.getInventory().setItem(4,net.minecraft.world.item.ItemStack.EMPTY);player.inventoryMenu.setCarried(held);HarvestHoe.restoreMissing(player);
        h.assertTrue(p.pendingStacks.isEmpty()&&p.hoeId.equals(replacement),"A hoe held on the cursor is present, not missing");
        System.out.println("SKY_HOE_HOTFIX: old missing hoe, full inventory and cursor recovery passed");h.succeed();
    }
    @br.com.prisonrankup.compat.DeepTest(template="empty",timeoutTicks=1500,batch="progression_seven")
    public static void hoeProtectsGrowingCropsAndSugarCaneRoots(GameTestHelper h){
        var level=PrisonWorld.level(h.getLevel().getServer());int id=2401;var world=SchematicWorldData.get(level);world.request("island:"+id);boolean[] done={false};
        h.onEachTick(()->{
            if(done[0]||!world.ready("island:"+id))return;done[0]=true;
            var player=new net.neoforged.neoforge.common.util.FakePlayer(level,new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"hoe-safe-harvest")){
                @Override public net.minecraft.world.level.GameType gameMode(){return net.minecraft.world.level.GameType.SURVIVAL;}
            };player.getAbilities().instabuild=false;var p=br.com.prisonrankup.data.PrisonData.get(level).profile(player);p.initialized=true;p.plotId=id;p.rank=17;p.highestRank=17;
            HarvestHoe.recover(player);var at=SchematicCatalog.islandOrigin(id).offset(30,14,30);player.snapTo(at.getX(),at.getY(),at.getZ(),0,0);
            level.setBlock(at.below(),Blocks.FARMLAND.defaultBlockState(),2);
            var growing=java.util.List.of(Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE,6),Blocks.CARROTS.defaultBlockState(),Blocks.POTATOES.defaultBlockState(),Blocks.BEETROOTS.defaultBlockState(),Blocks.NETHER_WART.defaultBlockState(),Blocks.COCOA.defaultBlockState(),Blocks.PUMPKIN_STEM.defaultBlockState(),Blocks.MELON_STEM.defaultBlockState().setValue(net.minecraft.world.level.block.StemBlock.AGE,7),Blocks.ATTACHED_PUMPKIN_STEM.defaultBlockState(),Blocks.ATTACHED_MELON_STEM.defaultBlockState());
            for(var state:growing){
                level.setBlock(at,state,2);h.assertTrue(PrisonWorld.isOwnedBuild(player,at),"The regression runs on editable owned land");
                var event=new net.neoforged.neoforge.event.level.block.BreakBlockEvent(level,at,state,player);GameEvents.breakBlock(event);GameEvents.manualCropHarvest(event);
                h.assertTrue(event.isCanceled()&&level.getBlockState(at).equals(state),"Hoe blocks actual break event for growing plant: "+state);
                h.assertTrue(!PlantedCrops.harvest(player,at,state),"Direct harvest also refuses growing plants");
            }
            h.assertTrue(p.farmHarvested==0&&p.manualFarmHarvests==0&&p.hoeXp==0,"Protected plants yield no items, quest progress or XP");
            int savedRank=p.rank;p.rank=0;br.com.prisonrankup.core.ActiveContracts.accept(p,"harvest");p.rank=savedRank;
            var ripe=((CropBlock)Blocks.WHEAT).getStateForAge(7);level.setBlock(at,ripe,2);
            var ripeEvent=new net.neoforged.neoforge.event.level.block.BreakBlockEvent(level,at,ripe,player);GameEvents.breakBlock(ripeEvent);h.assertTrue(!ripeEvent.isCanceled(),"Fully grown wheat passes the break protection");GameEvents.manualCropHarvest(ripeEvent);
            h.assertTrue(ripeEvent.isCanceled()&&level.isEmptyBlock(at)&&player.getInventory().countItem(net.minecraft.world.item.Items.WHEAT)>0&&p.manualFarmHarvests==1,"Mature crops still harvest and update quests");
            h.assertTrue(p.activeContracts.get("harvest").progress==1,"One mature plant advances the accepted matching Harvest Contract once");
            level.setBlock(at.below(),Blocks.SAND.defaultBlockState(),2);level.setBlock(at.below().east(),Blocks.WATER.defaultBlockState(),2);level.setBlock(at,Blocks.SUGAR_CANE.defaultBlockState(),2);
            level.setBlock(at.above(),Blocks.SUGAR_CANE.defaultBlockState(),2);level.setBlock(at.above(2),Blocks.SUGAR_CANE.defaultBlockState(),2);
            var rootEvent=new net.neoforged.neoforge.event.level.block.BreakBlockEvent(level,at,level.getBlockState(at),player);GameEvents.breakBlock(rootEvent);GameEvents.manualCropHarvest(rootEvent);
            h.assertTrue(rootEvent.isCanceled()&&level.getBlockState(at.above(2)).is(Blocks.SUGAR_CANE),"Breaking the bottom cane never destroys the column");
            var upper=at.above();var upperEvent=new net.neoforged.neoforge.event.level.block.BreakBlockEvent(level,upper,level.getBlockState(upper),player);GameEvents.breakBlock(upperEvent);h.assertTrue(!upperEvent.isCanceled(),"Upper cane is harvestable");GameEvents.manualCropHarvest(upperEvent);
            h.assertTrue(level.getBlockState(at).is(Blocks.SUGAR_CANE)&&level.isEmptyBlock(upper)&&level.isEmptyBlock(at.above(2))&&player.getInventory().countItem(net.minecraft.world.item.Items.SUGAR_CANE)==2,"Upper cane yields exactly two products and leaves its root");
            h.assertTrue(p.activeContracts.get("harvest").progress==1,"Different produce cannot advance the wheat contract");
            long count=p.manualFarmHarvests;p.autoReplant=true;
            h.assertTrue(!PlantedCrops.harvest(player,at,level.getBlockState(at))&&p.manualFarmHarvests==count,"Auto Replant cannot turn the base into repeatable harvest rewards");
            player.getInventory().setSelectedSlot(7);h.assertTrue(!PlantedCrops.preventHoeBreak(player,at,level.getBlockState(at)),"Other tools or an empty hand can still clear planting space");
            System.out.println("SKY_HOE_HOTFIX: immature crops, stems, mature harvest, protected cane root and upper cane rewards passed");h.succeed();
        });
    }
    @br.com.prisonrankup.compat.DeepTest(template="empty",timeoutTicks=100,batch="progression_seven")
    public static void boundEquipmentCannotBeDroppedOrLostOnCursor(GameTestHelper h){
        var level=PrisonWorld.level(h.getLevel().getServer());var player=new net.neoforged.neoforge.common.util.FakePlayer(level,new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"bound-drops"));
        var p=br.com.prisonrankup.data.PrisonData.get(level).profile(player);p.initialized=true;p.pickaxeXp=12345;p.hoeXp=54321;
        MenuStar.reconcile(player);br.com.prisonrankup.equipment.MainEquipment.reconcile(player);HarvestHoe.recover(player);
        var inventory=player.getInventory();var menu=player.inventoryMenu;
        for(int slot:new int[]{0,1,2,8}){
            inventory.setSelectedSlot(slot);var original=inventory.getItem(slot).copy();
            h.assertTrue(BoundItems.protectedItem(original),"Test covers each progression tool and the menu star");
            for(boolean all:new boolean[]{false,true}){
                h.assertTrue(inventory.removeFromSelected(all).isEmpty(),"Q prediction cannot remove protected equipment");
                player.drop(all);
                h.assertTrue(net.minecraft.world.item.ItemStack.matches(original,inventory.getItem(slot)),"Q/Ctrl+Q preserves the complete original item");
                menu.clicked(36+slot,all?1:0,net.minecraft.world.inventory.ContainerInput.THROW,player);
                h.assertTrue(net.minecraft.world.item.ItemStack.matches(original,inventory.getItem(slot)),"Inventory Q/Ctrl+Q cannot throw protected equipment");
            }
            if(slot==8)continue;
            menu.clicked(36+slot,0,net.minecraft.world.inventory.ContainerInput.PICKUP,player);
            h.assertTrue(inventory.getItem(slot).isEmpty()&&!menu.getCarried().isEmpty(),"Tools can still be moved inside the inventory");
            String pickId=p.pickaxeId,swordId=p.mainSwordSerial,hoeId=p.hoeId;
            br.com.prisonrankup.equipment.MainEquipment.reconcile(player);
            h.assertTrue(p.pickaxeId.equals(pickId)&&p.mainSwordSerial.equals(swordId)&&p.hoeId.equals(hoeId)&&p.pendingStacks.isEmpty(),"Holding a tool on the cursor never replaces or duplicates it");
            for(int button:new int[]{0,1}){
                menu.clicked(-999,button,net.minecraft.world.inventory.ContainerInput.PICKUP,player);
                h.assertTrue(net.minecraft.world.item.ItemStack.matches(original,menu.getCarried()),"Dragging a tool outside the inventory cannot discard it");
            }
            menu.clicked(36+slot,0,net.minecraft.world.inventory.ContainerInput.PICKUP,player);
            h.assertTrue(net.minecraft.world.item.ItemStack.matches(original,inventory.getItem(slot)),"Tool returns to its slot with all progress intact");
        }
        inventory.setItem(3,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.NETHER_STAR,2));inventory.setSelectedSlot(3);
        h.assertTrue(inventory.removeFromSelected(false).getCount()==1&&inventory.getItem(3).getCount()==1,"Ordinary vanilla Nether Stars remain normal resources");
        h.assertTrue(!BoundItems.protectedItem(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_PICKAXE)),"Unrelated vanilla tools are unaffected");
        System.out.println("SKY_BOUND_ITEMS: Q, Ctrl+Q, inventory throws, outside clicks and cursor identity passed");h.succeed();
    }
    @br.com.prisonrankup.compat.DeepTest(template="empty",timeoutTicks=100,batch="progression_seven")
    public static void menuStarStaysInHotbarNine(GameTestHelper h){
        var level=PrisonWorld.level(h.getLevel().getServer());var player=new net.neoforged.neoforge.common.util.FakePlayer(level,new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"bound-star"));
        var p=br.com.prisonrankup.data.PrisonData.get(level).profile(player);p.initialized=true;
        var inventory=player.getInventory();inventory.setItem(8,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND,7));MenuStar.reconcile(player);MenuStar.deliver(player);
        h.assertTrue(MenuStar.valid(player,inventory.getItem(8))&&inventory.countItem(net.minecraft.world.item.Items.DIAMOND)==7,"Installing the reserved star keeps the previous slot contents");
        var original=inventory.getItem(8).copy();var menu=player.inventoryMenu;
        for(var input:net.minecraft.world.inventory.ContainerInput.values()){
            menu.clicked(44,0,input,player);
            h.assertTrue(net.minecraft.world.item.ItemStack.matches(original,inventory.getItem(8))&&menu.getCarried().isEmpty(),"Star rejects inventory movement: "+input);
        }
        menu.clicked(36,8,net.minecraft.world.inventory.ContainerInput.SWAP,player);
        inventory.setSelectedSlot(8);inventory.setSelectedItem(net.minecraft.world.item.ItemStack.EMPTY);inventory.setItem(8,net.minecraft.world.item.ItemStack.EMPTY);
        h.assertTrue(inventory.removeItem(8,1).isEmpty()&&net.minecraft.world.item.ItemStack.matches(original,inventory.getItem(8)),"Hotbar keys and slot writes cannot remove or replace the star");
        h.assertTrue(BoundItems.denyHandSwap(player),"F cannot move the reserved star to the offhand");
        var packet=inventory.createInventoryUpdatePacket(8);
        h.assertTrue(packet.slot()==8&&net.minecraft.world.item.ItemStack.matches(packet.contents(),original),"26.2 uses the actual player-inventory packet to restore the client slot");
        System.out.println("SKY_BOUND_ITEMS: fixed hotbar slot 9, movement protection, offhand rule and 26.2 synchronization passed");h.succeed();
    }
    @br.com.prisonrankup.compat.DeepTest(template="empty",timeoutTicks=100,batch="progression_seven")
    public static void detachedEquipmentAndDeathKeepOriginalProgress(GameTestHelper h){
        var level=PrisonWorld.level(h.getLevel().getServer());var player=new net.neoforged.neoforge.common.util.FakePlayer(level,new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"bound-recovery"));
        var p=br.com.prisonrankup.data.PrisonData.get(level).profile(player);p.initialized=true;p.pickaxeXp=12345;p.hoeXp=54321;
        MenuStar.reconcile(player);br.com.prisonrankup.equipment.MainEquipment.reconcile(player);HarvestHoe.recover(player);
        var inventory=player.getInventory();var original=inventory.getItem(2).copy();inventory.setItem(2,net.minecraft.world.item.ItemStack.EMPTY);
        for(int slot=0;slot<36;slot++)if(inventory.getItem(slot).isEmpty())inventory.setItem(slot,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIRT,64));
        h.assertTrue(player.drop(original.copy(),false,false)==null,"A detached tool never becomes an item entity when inventory is full");
        h.assertTrue(p.pendingStacks.size()==1,"Full-inventory recovery retains one serialized item");
        player.drop(original.copy(),false,false);h.assertTrue(p.pendingStacks.size()==1,"Repeated recovery cannot duplicate the same bound item");
        inventory.setItem(2,net.minecraft.world.item.ItemStack.EMPTY);MenuStar.deliver(player);
        h.assertTrue(net.minecraft.world.item.ItemStack.matches(original,inventory.getItem(2))&&p.pendingStacks.isEmpty(),"Pending delivery restores the original hoe including XP and identity");
        String pickId=p.pickaxeId,swordId=p.mainSwordSerial,hoeId=p.hoeId;
        // Exercise vanilla's death inventory path without introducing unrelated ordinary drops.
        for(int slot=0;slot<36;slot++)if(!BoundItems.protectedItem(inventory.getItem(slot)))inventory.setItem(slot,net.minecraft.world.item.ItemStack.EMPTY);
        player.setHealth(0);inventory.dropAll();
        h.assertTrue(p.pendingStacks.size()==3,"Death retains all three tools instead of dropping them");
        player.setHealth(20);MenuStar.reconcile(player);MenuStar.deliver(player);br.com.prisonrankup.equipment.MainEquipment.reconcile(player);
        h.assertTrue(p.pendingStacks.isEmpty()&&p.pickaxeId.equals(pickId)&&p.mainSwordSerial.equals(swordId)&&p.hoeId.equals(hoeId),"Respawn retains original tool identities");
        h.assertTrue(inventory.countItem(PrisonItems.PICKAXE.get())==1&&inventory.countItem(PrisonItems.HOE.get())==1&&MenuStar.valid(player,inventory.getItem(8)),"Exactly one pickaxe, hoe and reserved star are restored");
        h.assertTrue(p.pickaxeXp==12345&&p.hoeXp==54321,"Equipment progress survives recovery");
        System.out.println("SKY_BOUND_ITEMS: detached/full inventory and death recovery preserve progress without duplicates");h.succeed();
    }
    @br.com.prisonrankup.compat.DeepTest(template="empty",timeoutTicks=60000,batch="progression_seven")
    public static void lobbyCertoNpcsWarpsAndSpawn(GameTestHelper h){
        var level=PrisonWorld.level(h.getLevel().getServer());var world=SchematicWorldData.get(level);world.request("hub");boolean[] done={false};int[] elapsed={0};
        h.onEachTick(()->{
            if(done[0])return;h.assertTrue(world.jobs.get("hub").error.isEmpty(),"Lobby generation: "+world.jobs.get("hub").error);
            if(++elapsed[0]%10000==0)System.out.println("SKY_LOBBY_PROGRESS: "+PrisonWorld.mapUpdateStatus(level.getServer()));
            if(!world.ready("hub"))return;
            for(var service:br.com.prisonrankup.npc.NpcServices.ALL)level.setChunkForced(service.pos().getX()>>4,service.pos().getZ()>>4,true);
            br.com.prisonrankup.npc.NpcServices.tick(level.getServer());
            if(br.com.prisonrankup.npc.NpcServices.ALL.stream().anyMatch(s->level.getEntity(s.uuid())==null))return;
            done[0]=true;
            var player=new net.neoforged.neoforge.common.util.FakePlayer(level,new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"lobby-eight")){
                @Override public boolean teleportTo(net.minecraft.server.level.ServerLevel destination,double x,double y,double z,java.util.Set<net.minecraft.world.entity.Relative> relatives,float yaw,float pitch,boolean reset){snapTo(x,y,z,yaw,pitch);return true;}
            };
            h.assertTrue(br.com.prisonrankup.npc.NpcServices.ALL.size()==12,"All twelve existing services remain available");
            for(var service:br.com.prisonrankup.npc.NpcServices.ALL){
                var npc=level.getEntity(service.uuid());
                h.assertTrue(npc.blockPosition().equals(service.pos())&&Math.abs(net.minecraft.util.Mth.wrapDegrees(npc.getYRot()-SchematicCatalog.npcYaw(service.id())))<.01,"NPC uses its own marker and exact sign angle: "+service.id());
                br.com.prisonrankup.npc.NpcServices.visit(player,service.id());
                h.assertTrue(player.blockPosition().equals(service.visitor())&&Math.abs(net.minecraft.util.Mth.wrapDegrees(player.getYRot()-SchematicCatalog.visitorYaw(service.id())))<.01,"Service Warp uses the separate player marker and angle: "+service.id());
                h.assertTrue(!service.visitor().equals(service.pos()),"Player never arrives inside its NPC");
            }
            for(var marker:SchematicCatalog.get("lobby").markers()){
                var feet=SchematicCatalog.lobbyOrigin().offset(marker.local());
                h.assertTrue(level.isEmptyBlock(feet)&&level.isEmptyBlock(feet.above())&&!level.getBlockState(feet.below()).getCollisionShape(level,feet.below()).isEmpty(),"Marker removed, solid floor and clear headroom: "+marker.id()+" "+marker.role());
            }
            PrisonWorld.enter(player);
            h.assertTrue(player.blockPosition().equals(new net.minecraft.core.BlockPos(0,80,-12288))&&Math.abs(player.getYRot())<.01,"Lobby arrival is the supplied spawn sign, facing south");
            var decoration=SchematicCatalog.lobbyOrigin().offset(148,21,150);
            h.assertTrue(level.getBlockEntity(decoration) instanceof net.minecraft.world.level.block.entity.SignBlockEntity,"Decorative signs remain in the original build");
            var saved=SchematicWorldData.load(world.save());h.assertTrue(saved.ready("hub"),"Completed replacement lobby survives restart");
            for(var service:br.com.prisonrankup.npc.NpcServices.ALL)level.setChunkForced(service.pos().getX()>>4,service.pos().getZ()>>4,false);
            System.out.println("SKY_LOBBY_08: LobbyCerto generated; 12 NPC positions/yaws, 12 real warp routes, lobby spawn, 25 removed markers and decorative signs passed");h.succeed();
        });
    }
    @br.com.prisonrankup.compat.DeepTest(template="empty",timeoutTicks=100,batch="progression_seven")
    public static void lobbyCertoMigrationPreservesOtherBuilds(GameTestHelper h){
        for(boolean complete:new boolean[]{false,true}){
            var before=new SchematicWorldData();before.request("hub");var old=before.jobs.get("hub");old.hash=SchematicCatalog.PREVIOUS_LOBBY_HASH;
            old.checked=SchematicCatalog.PREVIOUS_LOBBY_SIZE;old.cursor=complete?old.checked:123;old.complete=complete;
            for(String key:java.util.List.of("mine:0","plot:78","island:78","arena:78")){before.request(key);var job=before.jobs.get(key);job.checked=SchematicGeneration.definition(key).nonAir()-SchematicGeneration.definition(key).markers().size();job.cursor=17;}
            var state=new PrisonWorldData.MineState();state.cursor=-1;state.cycle=4;state.nextReset=76543;state.natural.set(7);before.mines.put(0,state);
            var original=before.save();var after=SchematicWorldData.load(original);var replacement=after.jobs.get("hub");
            h.assertTrue(replacement.hash.equals(SchematicCatalog.get("lobby").sha256())&&replacement.cursor==0&&replacement.checked==0&&!replacement.complete&&replacement.error.isEmpty(),"Old complete/partial lobby becomes a fresh job in the new reserved area");
            var archived=after.save().getCompoundOrEmpty("archivedLobby06");h.assertTrue(archived.equals(original.getListOrEmpty("jobs").get(0)),"Entire previous lobby job remains recoverable");
            var actual=after.save().getListOrEmpty("jobs");var expected=original.getListOrEmpty("jobs");for(int i=1;i<expected.size();i++)h.assertTrue(actual.get(i).equals(expected.get(i)),"Other build cursors/hashes are unchanged");
            h.assertTrue(after.save().getCompoundOrEmpty("mines").equals(original.getCompoundOrEmpty("mines")),"Mine provenance, cycle and next reset are unchanged");
            replacement.checked=100;replacement.cursor=50;var resumed=SchematicWorldData.load(after.save());
            h.assertTrue(resumed.jobs.get("hub").checked==100&&resumed.jobs.get("hub").cursor==50&&resumed.save().getCompoundOrEmpty("archivedLobby06").equals(archived),"Replacement resumes after restart without restarting migration");
        }
        h.assertTrue(SchematicCatalog.previousLobbyContains(new net.minecraft.core.BlockPos(0,80,-4096))&&!SchematicCatalog.previousLobbyContains(PrisonWorld.HUB_SPAWN),"Only players inside the previous lobby are redirected");
        System.out.println("SKY_LOBBY_08: complete/partial old save migration and resume passed; other builds and mine progress unchanged");h.succeed();
    }
    @br.com.prisonrankup.compat.DeepTest(template="empty",timeoutTicks=1500,batch="progression_seven")
    public static void spawnerBundlesPlacementMergingDropsAndReload(GameTestHelper h){
        var level=PrisonWorld.level(h.getLevel().getServer());int id=2304;var world=SchematicWorldData.get(level);world.request("island:"+id);boolean[] done={false};
        h.onEachTick(()->{
            if(done[0]||!world.ready("island:"+id))return;done[0]=true;
            var player=new net.neoforged.neoforge.common.util.FakePlayer(level,new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"spawner-eight"));
            var p=br.com.prisonrankup.data.PrisonData.get(level).profile(player);p.initialized=true;p.plotId=id;p.rank=17;p.highestRank=17;p.money=1_000_000;
            var at=SchematicCatalog.islandOrigin(id).offset(3,18,3);level.setBlock(at.below(),Blocks.STONE.defaultBlockState(),3);level.removeBlock(at,false);player.snapTo(at.getX()+3,at.getY(),at.getZ()+.5,0,0);
            var seller=br.com.prisonrankup.npc.NpcServices.find("spawners").visitor();player.snapTo(seller.getX(),seller.getY(),seller.getZ(),0,0);
            br.com.prisonrankup.spawner.PlacedSpawners.buy(player,"cow");h.assertTrue(p.money==990000&&br.com.prisonrankup.spawner.PlacedSpawners.bundle(player,player.getMainHandItem()).count==1,"NPC purchase creates a physical held receipt and charges exactly 10k");
            h.assertTrue(br.com.prisonrankup.spawner.PlacedSpawners.give(player,"cow",9997,true),"Matching units combine in one held bundle");
            var stale=player.getMainHandItem().copy();player.snapTo(at.getX()+3,at.getY(),at.getZ()+.5,0,0);
            br.com.prisonrankup.spawner.PlacedSpawners.place(player,at.below(),net.minecraft.core.Direction.UP);
            String key=br.com.prisonrankup.spawner.PlacedSpawners.at(p,at);var stack=p.placedSpawners.get(key);
            h.assertTrue(stack.count==9998&&level.getBlockState(at).is(Blocks.SPAWNER)&&br.com.prisonrankup.spawner.PlacedSpawners.bundle(player,stale)==null,"Entire bundle is placed once; copied receipt becomes invalid");
            br.com.prisonrankup.spawner.PlacedSpawners.give(player,"cow",2,true);br.com.prisonrankup.spawner.PlacedSpawners.merge(player,key);
            h.assertTrue(stack.count==9999&&br.com.prisonrankup.spawner.PlacedSpawners.bundle(player,player.getMainHandItem()).count==1,"Merge caps at 9,999 and keeps the unmerged remainder");
            br.com.prisonrankup.spawner.PlacedSpawners.give(player,"pig",1,true);boolean rejected=false;try{br.com.prisonrankup.spawner.PlacedSpawners.merge(player,key);}catch(IllegalArgumentException e){rejected=true;}
            h.assertTrue(rejected&&stack.count==9999,"Different mob types cannot merge");
            var tag=((net.minecraft.world.level.block.entity.SpawnerBlockEntity)level.getBlockEntity(at)).saveWithoutMetadata(level.registryAccess());
            h.assertTrue(tag.getShortOr("SpawnCount",(short)-1)==0&&tag.getCompoundOrEmpty("SpawnData").getCompoundOrEmpty("entity").getStringOr("id","").equals("minecraft:cow"),"Placed cage displays Cow and creates no uncontrolled mobs");
            br.com.prisonrankup.spawner.SpawnerCatalog.produce(p,stack);h.assertTrue(stack.stock>0,"Stack produces bounded drops");
            stack.stock=20;int before=player.getInventory().countItem(net.minecraft.world.item.Items.BEEF);br.com.prisonrankup.spawner.PlacedSpawners.action(player,"collect",key);
            h.assertTrue(stack.stock==0&&player.getInventory().countItem(net.minecraft.world.item.Items.BEEF)==before+20,"Collect delivers physical drops exactly once");
            long money=p.money;br.com.prisonrankup.spawner.PlacedSpawners.action(player,"autosell",key);h.assertTrue(p.money==money-200000&&stack.autoSell&&p.spawnerAutoSell.contains("cow"),"First Auto Sell costs 200k and is permanently owned per mob");
            br.com.prisonrankup.spawner.PlacedSpawners.action(player,"toggle",key);long produced=p.spawnerProduced;br.com.prisonrankup.spawner.SpawnerCatalog.produce(p,stack);h.assertTrue(p.spawnerProduced==produced,"Paused spawner stops production");
            var off=((net.minecraft.world.level.block.entity.SpawnerBlockEntity)level.getBlockEntity(at)).getUpdateTag(level.registryAccess());h.assertTrue(off.getShortOr("RequiredPlayerRange",(short)-1)==0,"OFF sync disables client mob rotation");
            br.com.prisonrankup.spawner.PlacedSpawners.action(player,"toggle",key);
            var on=((net.minecraft.world.level.block.entity.SpawnerBlockEntity)level.getBlockEntity(at)).getUpdateTag(level.registryAccess());h.assertTrue(on.getShortOr("RequiredPlayerRange",(short)-1)==64&&on.getShortOr("Delay",(short)-1)==0&&on.getShortOr("SpawnCount",(short)-1)==0,"ON enables the vanilla client spin without generating real mobs");
            br.com.prisonrankup.spawner.PlacedSpawners.action(player,"toggle",key);
            var saved=br.com.prisonrankup.data.PrisonData.JSON.fromJson(br.com.prisonrankup.data.PrisonData.JSON.toJson(p),br.com.prisonrankup.core.PlayerProfile.class);saved.validate();h.assertTrue(saved.placedSpawners.get(key).count==9999&&!saved.placedSpawners.get(key).enabled&&saved.spawnerAutoSell.contains("cow"),"Quantity, location, enabled state and Auto Sell survive save/load");
            var view=MenuViews.create(player,"generator_"+key);h.assertTrue(view.choices().stream().anyMatch(c->c.action().equals("generatorsell"))&&view.choices().stream().anyMatch(c->c.argument().equals("drop_storage")),"Placed menu exposes explicit sale and safe Drop Storage");
            stack.stock=1000000;int stored=player.getInventory().countItem(net.minecraft.world.item.Items.BEEF);
            br.com.prisonrankup.spawner.PlacedSpawners.action(player,"remove",key);h.assertTrue(level.isEmptyBlock(at)&&!p.placedSpawners.containsKey(key)&&p.spawnerAutoSell.contains("cow"),"Pickup returns receipt while preserving purchased Auto Sell");
            for(int i=0;i<120;i++)ShopService.deliver(player);
            h.assertTrue(player.getInventory().countItem(net.minecraft.world.item.Items.BEEF)==stored&&!p.pendingItems.containsKey("minecraft:beef")&&br.com.prisonrankup.spawner.SpawnerStorage.amount(p,"minecraft:beef")==1000000,"Pickup never refills the inventory from its million stored drops");
            br.com.prisonrankup.spawner.SpawnerStorageMenu.withdraw(player,"cow",true);
            h.assertTrue(player.getInventory().countItem(net.minecraft.world.item.Items.BEEF)==stored+64&&br.com.prisonrankup.spawner.SpawnerStorage.amount(p,"minecraft:beef")==999936,"Explicit withdrawal takes only 64 and leaves the rest stored");
            var storedProfile=br.com.prisonrankup.data.PrisonData.JSON.fromJson(br.com.prisonrankup.data.PrisonData.JSON.toJson(p),br.com.prisonrankup.core.PlayerProfile.class);storedProfile.validate();h.assertTrue(storedProfile.storedSpawnerDrops.equals(p.storedSpawnerDrops),"Picked-up drops persist independently of receipts");
            long cash=p.money;long sold=br.com.prisonrankup.spawner.SpawnerStorage.sell(p,"minecraft:beef");h.assertTrue(sold==999936L*8&&p.money==cash+sold&&p.storedSpawnerDrops.isEmpty(),"Stored drops sell once for the same unit price without inventory overflow");
            player.snapTo(seller.getX(),seller.getY(),seller.getZ(),0,0);p.money=2_000_000;long balance=p.money;
            br.com.prisonrankup.spawner.PlacedSpawners.buy(player,"cow",64);h.assertTrue(p.money==balance-640000&&br.com.prisonrankup.spawner.PlacedSpawners.bundle(player,player.getMainHandItem()).count>=64,"NPC pack buys 64 at the exact unit price");
            System.out.println("DEEP_EIGHT_SPAWNERS: real purchase, 9999 merge cap, receipt replay prevention, mob identity, collect, toggle, Auto Sell and reload passed");h.succeed();
        });
    }
    @br.com.prisonrankup.compat.DeepTest(template="empty",timeoutTicks=100,batch="progression_seven")
    public static void questStageColorsAndAtoREquipment(GameTestHelper h){
        var level=PrisonWorld.level(h.getLevel().getServer());var player=new net.neoforged.neoforge.common.util.FakePlayer(level,new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"quests-eight"));var p=br.com.prisonrankup.data.PrisonData.get(level).profile(player);p.initialized=true;
        var locked=MenuViews.create(player,"quests").choices().stream().filter(c->c.argument().equals("chain_rank_1")).findFirst().orElseThrow();h.assertTrue(!locked.enabled()&&locked.tooltip().startsWith("Locked:"),"Incomplete Quest is gray and disabled");
        p.rank=1;p.highestRank=1;GameActions.execute(player,"quest","chain_rank_1");
        h.assertTrue(MenuViews.create(player,"quests").choices().stream().anyMatch(c->c.argument().equals("chain_rank_2")),"Claim advances from Rank B to C");
        h.assertTrue(MenuViews.create(player,"quest_history").choices().stream().anyMatch(c->c.tooltip().startsWith("Claimed:")),"Claimed Quest uses the green completed style");
        for(int tier=0;tier<18;tier++){p.pickaxeTier=tier;p.hoeTier=tier;var pick=new net.minecraft.world.item.ItemStack(PrisonItems.PICKAXE.get());PrisonItems.update(pick,p);h.assertTrue(br.com.prisonrankup.compat.ItemData.read(pick).getIntOr("CustomModelData",-1)==tier,"Pickaxe has model for every A–R tier");h.assertTrue(br.com.prisonrankup.equipment.EquipmentItems.swordItem(tier)!=null,"All 18 sword registry forms are available");}
        h.assertTrue(MenuViews.create(player,"spawners").choices().size()==20,"NPC offers all 20 mob spawner types");
        p.rank=1;p.highestRank=1;p.money=br.com.prisonrankup.core.Balance.rankCost(1,0);h.assertTrue(MenuViews.objective(p).startsWith("Rank up ready!"),"HUD announces readiness including the Money requirement");p.money=0;h.assertTrue(!MenuViews.objective(p).startsWith("Rank up ready!"),"HUD cannot promise Rank Up without Money");
        for(var k:br.com.prisonrankup.collection.PetCatalog.ALL)for(int r=0;r<6;r++)h.assertTrue(br.com.prisonrankup.collection.PetCatalog.model(k.id(),r)>=0&&br.com.prisonrankup.collection.PetCatalog.model(k.id(),r)<78,"Pet species and rarity each have a specific 3D model");h.succeed();
    }
    @br.com.prisonrankup.compat.DeepTest(template="empty",timeoutTicks=100,batch="progression_seven")
    public static void npcBackAndExtraQuestClaimStayInTheirMenu(GameTestHelper h){
        var level=PrisonWorld.level(h.getLevel().getServer());var player=new net.neoforged.neoforge.common.util.FakePlayer(level,new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"navigation-eight"));var p=br.com.prisonrankup.data.PrisonData.get(level).profile(player);p.initialized=true;p.blocksMined=1;
        var seller=br.com.prisonrankup.npc.NpcServices.find("spawners").visitor();player.snapTo(seller.getX(),seller.getY(),seller.getZ(),0,0);GameActions.openNpc(player,"spawners");
        h.assertTrue(MenuNavigation.back(player.getUUID(),"spawners").equals("spawners")&&MenuNavigation.back(player.getUUID(),"spawner_cow").equals("spawners"),"NPC menus return to the current NPC, never personal home");
        h.assertTrue(MenuViews.create(player,"spawner_cow").choices().stream().anyMatch(c->c.action().equals("buyspawnerpack")),"Every spawner detail offers a pack of 64");
        GameActions.open(player,"home");h.assertTrue(MenuNavigation.back(player.getUUID(),"stats").equals("home"),"Opening Nether Star clears the old NPC context");
        GameActions.execute(player,"quest","first_block");h.assertTrue(p.claimedQuests.contains("first_block"),"Additional Quest action claims its real reward");
        h.assertTrue(MenuViews.create(player,"quest_extra").choices().stream().anyMatch(c->c.argument().equals("first_block")&&c.tooltip().startsWith("Claimed:")),"Claimed additional quests retain their visible completed state");h.succeed();
    }
    @br.com.prisonrankup.compat.DeepTest(template="empty",timeoutTicks=1500,batch="progression_seven")
    public static void suppliedIslandHoeHarvestAndGrowthAwayFromPlot(GameTestHelper h){
        var level=PrisonWorld.level(h.getLevel().getServer());int id=2301;var data=SchematicWorldData.get(level);data.request("island:"+id);boolean[] done={false};
        h.onEachTick(()->{
            if(done[0])return;var job=data.jobs.get("island:"+id);h.assertTrue(job.error.isEmpty(),"Island generation: "+job.error);if(!data.ready("island:"+id))return;done[0]=true;
            var player=new net.neoforged.neoforge.common.util.FakePlayer(level,new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"island-seven"));
            var p=br.com.prisonrankup.data.PrisonData.get(level).profile(player);p.plotId=id;p.initialized=true;p.rank=3;p.highestRank=Math.max(p.highestRank,3);p.money=200000;
            var origin=SchematicCatalog.islandOrigin(id);var marker=origin.offset(7,10,7);
            h.assertTrue(level.isEmptyBlock(marker)&&level.isEmptyBlock(marker.above())&&level.getBlockState(marker.below()).is(Blocks.BEDROCK),"Only the supplied sign is removed; arrival rests on its original bedrock");
            h.assertTrue(!PrisonWorld.isOwnedBuild(player,marker.below())&&PrisonWorld.isOwnedBuild(player,origin.offset(5,9,5)),"Island terrain is editable; bedrock anchor survives");
            h.assertTrue(marker.distSqr(PrisonWorld.HUB_SPAWN)>1e12,"Island is far from the lobby and mines");
            HarvestHoe.recover(player);h.assertTrue(HarvestHoe.valid(player,player.getMainHandItem()),"New bound hoe is usable");
            HarvestHoe.change(p,"replant");HarvestHoe.change(p,"autosell");h.assertTrue(p.money==0&&p.autoReplant&&p.hoeAutoSellEnabled,"Both permanent enchantments cost exactly 100k");
            var at=origin.offset(5,10,5);level.setBlock(at.below(),Blocks.FARMLAND.defaultBlockState(),3);level.setBlock(at,((CropBlock)Blocks.POTATOES).getStateForAge(7),3);
            h.assertTrue(PlantedCrops.harvest(player,at,level.getBlockState(at)),"Mature crop harvested by the real loot table");
            h.assertTrue(level.getBlockState(at).is(Blocks.POTATOES)&&((CropBlock)Blocks.POTATOES).getAge(level.getBlockState(at))==0,"One potato reserved and replanted before sale");
            h.assertTrue(p.money>0&&p.money%10==0&&p.hoeXp==1&&p.farmHarvested>=2,"Exact $10 unit sale plus Hoe XP");
            int potatoes=player.getInventory().countItem(net.minecraft.world.item.Items.POTATO);h.assertTrue(potatoes==0,"Sold potatoes are not also delivered");
            player.snapTo(PrisonWorld.HUB_SPAWN.getX(),80,PrisonWorld.HUB_SPAWN.getZ(),0,0);
            p.cropNextGrowth.put(at.asLong(),0L);PlantedCrops.tickPlayer(player,level.getServer().overworld().getGameTime()+10000,Long.MAX_VALUE);
            h.assertTrue(((CropBlock)Blocks.POTATOES).getAge(level.getBlockState(at))>=1,"Crop grows while owner is far away at the lobby");
            HarvestHoe.change(p,"toggle");level.setBlock(at,((CropBlock)Blocks.POTATOES).getStateForAge(7),3);long money=p.money;
            h.assertTrue(PlantedCrops.harvest(player,at,level.getBlockState(at))&&p.money==money&&player.getInventory().countItem(net.minecraft.world.item.Items.POTATO)>0,"Disabled Auto Sell delivers harvest to inventory");
            p.hoeEnchants.put("fortune",10);p.hoeEnchants.put("token_finder",5);long yieldBefore=p.farmHarvested,tokensBefore=p.tokens;level.setBlock(at,((CropBlock)Blocks.POTATOES).getStateForAge(7),3);
            PlantedCrops.harvest(player,at,level.getBlockState(at));h.assertTrue((p.farmHarvested-yieldBefore)%2==0&&p.farmHarvested-yieldBefore>=4&&p.tokens==tokensBefore+5,"Hoe Fortune doubles produce at Level 10 and Token Finder grants its paid bonus");
            player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,net.minecraft.world.item.ItemStack.EMPTY);long beforeHarvest=p.farmHarvested;level.setBlock(at,((CropBlock)Blocks.POTATOES).getStateForAge(7),3);
            h.assertTrue(PlantedCrops.harvest(player,at,level.getBlockState(at))&&p.farmHarvested>beforeHarvest&&level.isEmptyBlock(at),"Harvest quest counts real produce even without the special hoe");
            h.assertTrue(br.com.prisonrankup.core.Quests.progress(p,"farmer")==p.farmHarvested,"Plot Grower reads the actual harvest counter");
            var saved=br.com.prisonrankup.data.PrisonData.JSON.fromJson(br.com.prisonrankup.data.PrisonData.JSON.toJson(p),br.com.prisonrankup.core.PlayerProfile.class);saved.validate();h.assertTrue(saved.autoReplant&&saved.hoeAutoSell&&!saved.hoeAutoSellEnabled&&saved.plantedCrops.containsKey(at.asLong()),"Permanent upgrades, toggle and planted block registry survive save/load");
            System.out.println("DEEP_SEVEN_ISLAND: original bedrock sign, safe isolation, bound hoe, paid enchantments, reserved replant, exact sale, inventory delivery, off-area growth and reload passed");h.succeed();
        });
    }
    @br.com.prisonrankup.compat.DeepTest(template="empty",timeoutTicks=100,batch="progression_seven")
    public static void menuLocksShopPricesAndNewFarmer(GameTestHelper h){
        var level=PrisonWorld.level(h.getLevel().getServer());var player=new net.neoforged.neoforge.common.util.FakePlayer(level,new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"menu-seven"));var p=br.com.prisonrankup.data.PrisonData.get(level).profile(player);p.initialized=true;
        var home=MenuViews.create(player,"home");h.assertTrue(home.choices().stream().noneMatch(c->c.label().equals("Backpack")||c.argument().equals("achievements")),"Obsolete Home buttons removed");
        for(String id:java.util.List.of("mines","rebirth","traits"))h.assertTrue(home.choices().stream().anyMatch(c->c.argument().equals(id)),"Home includes "+id);
        h.assertTrue(MenuViews.create(player,"warps").choices().stream().noneMatch(c->c.action().equals("mine")),"Mines occur only in the Mines catalogue");
        var entry=MenuViews.create(player,"enchants").choices().stream().filter(c->c.argument().equals("enchant_token_finder")).findFirst().orElseThrow();h.assertTrue(entry.enabled()&&entry.tooltip().startsWith("Locked:")&&entry.tooltip().contains("Rank B"),"Locked enchantments remain clickable and explain the lock");
        h.assertTrue(MenuViews.create(player,"enchant_token_finder").choices().stream().noneMatch(c->c.action().equals("enchant")&&c.enabled()),"Unavailable purchase is disabled");
        h.assertTrue(MenuViews.create(player,"farms").choices().size()==8&&MenuViews.create(player,"crop_wheat").choices().size()==3,"Farmer has exactly eight crops, each with single purchase, stack purchase and growth");
        for(var offer:ShopService.shopOffers("Ores and Resources")){String id=net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(offer.item().get()).toString();h.assertTrue(InventorySales.PRICES.get(id)*offer.count()==offer.price(),"Matching buy and sell resource price: "+id);}
        h.assertTrue(MenuViews.create(player,"shop_Ores and Resources").choices().getFirst().argument().equals("shop"),"Category Back returns to Shop");
        h.assertTrue(MenuViews.create(player,"archer").choices().stream().anyMatch(c->c.action().equals("arrows")),"Archer sells arrows");h.succeed();
    }
    @br.com.prisonrankup.compat.DeepTest(template="empty",timeoutTicks=100,batch="progression_seven")
    public static void actualRebirthAndHoePrestigeActionsAndStackPurchase(GameTestHelper h){
        var level=PrisonWorld.level(h.getLevel().getServer());var player=new net.neoforged.neoforge.common.util.FakePlayer(level,new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"actions-seven"));
        var p=br.com.prisonrankup.data.PrisonData.get(level).profile(player);p.initialized=true;p.rank=8;p.highestRank=8;p.money=8000;p.tokens=555;p.autoReplant=true;p.hoeAutoSell=true;p.hoeEnchants.put("fortune",5);p.cropGrowthLevels.put("wheat",12);
        HarvestHoe.recover(player);p.hoeXp=196020;p.hoeTier=17;String identity=p.hoeId;
        var farmer=br.com.prisonrankup.npc.NpcServices.find("farms").visitor();player.snapTo(farmer.getX()+.5,farmer.getY(),farmer.getZ()+.5,0,0);
        CropPurchases.buy(player,"potato",64);h.assertTrue(p.money==7360&&player.getInventory().countItem(net.minecraft.world.item.Items.POTATO)==64,"Stack purchase charges exactly 64 times the displayed unit price");
        GameActions.execute(player,"page","rebirth");
        h.runAfterDelay(5,()->{
            GameActions.execute(player,"rebirth","0");h.assertTrue(p.rebirths==1&&p.rank==0&&p.money==0&&p.tokens==555&&p.hoeXp==196020&&p.hoeId.equals(identity),"Real Rebirth action resets only Rank and Money and keeps equipment and Tokens");
            h.assertTrue(p.hoeEnchants.get("fortune")==5&&p.cropGrowthLevels.get("wheat")==12,"Rebirth preserves purchased Hoe and crop upgrades");
        });
        h.runAfterDelay(10,()->GameActions.execute(player,"page","hoe_prestige"));
        h.runAfterDelay(15,()->{
            GameActions.execute(player,"hoeprestige","0");h.assertTrue(p.hoePrestige==1&&p.hoeXp==0&&p.hoeTier==0&&p.autoReplant&&p.hoeAutoSell&&p.hoeEnchants.get("fortune")==5,"Real Hoe Prestige action works and keeps every enchantment");
        });
        h.runAfterDelay(20,()->{
            GameActions.execute(player,"hoeprestige","0");h.assertTrue(p.hoePrestige==1,"An old Prestige confirmation cannot be replayed");h.succeed();
        });
    }
    @br.com.prisonrankup.compat.DeepTest(template="empty",timeoutTicks=500,batch="progression_seven")
    public static void plotDeletionKeepsOtherBuildsAndPersistsItsCursor(GameTestHelper h){
        var level=PrisonWorld.level(h.getLevel().getServer());var player=new net.neoforged.neoforge.common.util.FakePlayer(level,new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"delete-seven"));var p=br.com.prisonrankup.data.PrisonData.get(level).profile(player);p.plotId=2302;p.initialized=true;p.additionalPlots.add(2303);
        var target=SchematicCatalog.plotOrigin(2302).offset(0,PlotDeletion.height()-1,0);var neighbor=target.west();level.setBlock(target,Blocks.DIAMOND_BLOCK.defaultBlockState(),2);level.setBlock(neighbor,Blocks.EMERALD_BLOCK.defaultBlockState(),2);
        PlotDeletion.get(level).cursors.remove(2302);var island=SchematicCatalog.islandOrigin(p.plotId);PlotDeletion.delete(player,2302);
        h.assertTrue(!br.com.prisonrankup.core.PlotPurchases.owns(p,2302)&&br.com.prisonrankup.core.PlotPurchases.owns(p,2303)&&island.equals(SchematicCatalog.islandOrigin(p.plotId)),"Deleting primary Plot keeps Island identity and additional Plot ownership");
        var deletion=PlotDeletion.get(level);boolean[] done={false};h.onEachTick(()->{if(done[0]||deletion.cursors.get(2302)==0)return;done[0]=true;
            h.assertTrue(level.isEmptyBlock(target)&&level.getBlockState(neighbor).is(Blocks.EMERALD_BLOCK),"Bounded clearing removes only the selected Plot footprint");
            var restored=PlotDeletion.load(deletion.save());h.assertTrue(restored.cursors.get(2302).equals(deletion.cursors.get(2302)),"Deletion resumes from its saved cursor");h.succeed();});
    }
}
