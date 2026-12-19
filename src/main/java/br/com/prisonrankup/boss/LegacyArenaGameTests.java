package br.com.prisonrankup.boss;

import br.com.prisonrankup.world.PrisonWorld;
import br.com.prisonrankup.data.PrisonData;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.level.block.Blocks;



public final class LegacyArenaGameTests {
    @br.com.prisonrankup.compat.DeepTest(template="empty",timeoutTicks=100)
    public static void claimOldArenaAtItsOriginalChest(GameTestHelper h){
        var level=PrisonWorld.level(h.getLevel().getServer());
        var player=new net.neoforged.neoforge.common.util.FakePlayer(level,new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"legacy-arena"));
        var p=PrisonData.get(level).profile(player);p.plotId=117;
        var ledger=BossSavedData.get(level.getServer()).ledger;
        var encounter=ledger.create(java.util.UUID.randomUUID(),player.getUUID(),p.plotId,"goblin");
        encounter.arenaRevision=0;encounter.state=BossLedger.State.LOOT;
        var chest=new BlockPos(12,80,PrisonWorld.plotBaseZ(p.plotId)+14);
        level.setBlock(chest,Blocks.BARREL.defaultBlockState(),3);
        level.getBlockEntity(chest).getPersistentData().store("PrisonBossLootId",net.minecraft.core.UUIDUtil.CODEC,encounter.id);
        player.snapTo(12.5,80,chest.getZ()-1.5,0,0);
        h.assertTrue(BossManager.claim(player),"Old loot remains claimable at the old arena");
        h.assertTrue(level.isEmptyBlock(chest),"Claim removes the old chest, even after arena selection changes");
        long money=p.money;h.assertTrue(!BossManager.claim(player)&&p.money==money,"Repeated claim never duplicates the reward");
        h.succeed();
    }
}
