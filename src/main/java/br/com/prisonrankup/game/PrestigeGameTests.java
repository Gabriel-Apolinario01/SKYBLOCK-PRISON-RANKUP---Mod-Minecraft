package br.com.prisonrankup.game;

import net.minecraft.gametest.framework.*;




public final class PrestigeGameTests {
    @br.com.prisonrankup.compat.DeepTest(template="empty",timeoutTicks=100)
    public static void confirmationCannotResetAnotherProgression(GameTestHelper helper){
        var player=new net.neoforged.neoforge.common.util.FakePlayer(helper.getLevel(),new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"prestige-test"));
        var p=br.com.prisonrankup.data.PrisonData.get(helper.getLevel()).profile(player);
        p.initialized=true;p.rank=17;p.highestRank=17;p.money=12345;p.gems=25;p.pickaxeTier=10;p.pickaxeXp=50000;
        GameActions.execute(player,"page","pickaxe_prestige");
        helper.runAfterDelay(5,()->{
            GameActions.execute(player,"prestige","");
            helper.assertTrue(p.prestige==0&&p.rank==17&&p.money==12345,"A pickaxe confirmation must never reset rank or money");
        });
        helper.runAfterDelay(10,()->{
            GameActions.execute(player,"pickprestige","");
            helper.assertTrue(p.pickaxePrestige==1&&p.pickaxeXp==0&&p.gems==0&&p.rank==17&&p.money==12345,"Explicit equipment action resets only the confirmed pickaxe");
        });
        helper.runAfterDelay(15,()->{
            p.pickaxeXp=50000;p.gems=25;GameActions.execute(player,"pickprestige","");
            helper.assertTrue(p.pickaxePrestige==1&&p.gems==25,"Successful reset consumes its confirmation");
            GameActions.logout(player);player.discard();helper.succeed();
        });
    }
}
