package br.com.prisonrankup.boss;


import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;



import java.util.UUID;



public final class BossGameTests {
    @br.com.prisonrankup.compat.DeepTest(template = "empty")
    public static void registeredSwordIdentity(GameTestHelper helper) {
        ItemStack fake = new ItemStack(Items.IRON_SWORD);
        fake.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,Component.literal("Goblin Slayer"));
        helper.assertTrue(!fake.is(BossManager.GOBLIN_SLAYER.get()), "Renamed vanilla sword must never gain boss identity");
        ItemStack actual = new ItemStack(BossManager.GOBLIN_SLAYER.get());
        helper.assertTrue(actual.is(BossManager.GOBLIN_SLAYER.get()), "Registered sword identity missing");
        helper.assertTrue(!actual.isDamageableItem(), "Goblin Slayer must be unbreakable");
        helper.assertTrue(BossManager.GOBLIN_KING.get().create(helper.getLevel(),net.minecraft.world.entity.EntitySpawnReason.COMMAND) instanceof GoblinKingEntity,
                "Boss type must instantiate its registered entity");
        helper.succeed();
    }

    @br.com.prisonrankup.compat.DeepTest(template = "empty")
    public static void bossLootNbtRoundTrip(GameTestHelper helper) {
        UUID id = UUID.fromString("497a33a2-2b01-4111-9000-45b198d0643a");
        UUID owner = UUID.fromString("697a33a2-2b01-4111-9000-45b198d0643a");
        BossSavedData source = new BossSavedData();
        BossLedger.Encounter original = source.ledger.create(id, owner, 7);
        source.ledger.starter.put(owner, 3);
        source.ledger.defeat(id, owner);
        BossSavedData loaded = BossSavedData.load(source.save(new CompoundTag()));
        BossLedger.Encounter pending = loaded.ledger.pending(owner);
        helper.assertTrue(pending != null && pending.state == BossLedger.State.LOOT, "Pending loot not restored");
        helper.assertTrue(pending.id.equals(id) && pending.plot == 7 && pending.reward.equals(original.reward),
                "UUID, plot or rolled loot changed across NBT round trip");
        helper.assertTrue(loaded.ledger.starter.get(owner) == 3, "Starter delivery flags lost");
        helper.assertTrue(loaded.ledger.claim(id, owner), "First loot claim must succeed");
        BossSavedData afterClaim = BossSavedData.load(loaded.save(new CompoundTag()));
        helper.assertTrue(!afterClaim.ledger.claim(id, owner), "Claimed loot reappeared after persistence");
        helper.assertTrue(afterClaim.ledger.create(id, owner, 7) == null, "A completed UUID was reused");
        helper.succeed();
    }
    @br.com.prisonrankup.compat.DeepTest(template="empty")
    public static void dyingEncounterKeepsItsRewardAndCannotBeClaimedEarly(GameTestHelper helper){
        var source=new BossSavedData();var owner=UUID.randomUUID();var id=UUID.randomUUID();
        var e=source.ledger.create(id,owner,125,"void_king");
        helper.assertTrue(source.ledger.beginDefeat(id,owner),"Death animation starts once");e.deathTicks=17;
        var loaded=BossSavedData.load(source.save(new CompoundTag()));var restored=loaded.ledger.pending(owner);
        helper.assertTrue(restored.state==BossLedger.State.DYING&&restored.kind.equals("void_king")&&restored.deathTicks==17&&restored.health==0&&restored.reward.equals(e.reward),"Form, elapsed animation, health and fixed loot survive a real NBT roundtrip");
        helper.assertFalse(loaded.ledger.claim(id,owner)||loaded.ledger.beginDefeat(id,owner),"Cannot claim or begin another death during animation");
        helper.assertTrue(loaded.ledger.finishDefeat(id)&&loaded.ledger.claim(id,owner),"Animation completion releases exactly one loot claim");
        helper.assertFalse(loaded.ledger.finishDefeat(id)||loaded.ledger.claim(id,owner),"Finished encounter cannot roll or award again");
        for(var k:BossCatalog.ALL){helper.assertTrue(BossManager.ticket(k.id())!=Items.AIR,"Every boss needs its actual registered ticket");var boss=BossManager.GOBLIN_KING.get().create(helper.getLevel(),net.minecraft.world.entity.EntitySpawnReason.COMMAND);boss.form(k.id());var tag=br.com.prisonrankup.compat.EntityNbt.save(boss);var restoredEntity=BossManager.GOBLIN_KING.get().create(helper.getLevel(),net.minecraft.world.entity.EntitySpawnReason.COMMAND);br.com.prisonrankup.compat.EntityNbt.load(restoredEntity,tag);helper.assertTrue(restoredEntity.kind().id().equals(k.id()),"Entity form persists for "+k.id());}
        helper.succeed();
    }
}
