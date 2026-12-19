package br.com.prisonrankup.equipment;

import br.com.prisonrankup.core.*;
import br.com.prisonrankup.data.PrisonData;
import br.com.prisonrankup.game.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;




public final class SwordGameTests {
    @br.com.prisonrankup.compat.DeepTest(template="empty",timeoutTicks=100)
    public static void swordMenuUpgradesEnchantsAndPrestigeUseTheHeldIdentity(GameTestHelper helper){
        var level=helper.getLevel();var player=new net.neoforged.neoforge.common.util.FakePlayer(level,new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"sword-ui-test"));
        var p=PrisonData.get(level).profile(player);p.initialized=true;p.rank=17;p.highestRank=17;p.tokens=10000;p.money=10000;p.pickaxeXp=400;
        player.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(EquipmentItems.swordItem(0)));
        var sword=EquipmentItems.held(player);String id=sword.id;
        player.getMainHandItem().use(level,player,InteractionHand.MAIN_HAND);
        var view=MenuViews.create(player,"sword");
        helper.assertTrue(p.selectedSword.equals(id)&&view.display()!=null&&view.display().icon().equals("prisonrankup:rusty_sword")&&view.display().next()==40,"Right-click exposes the real sword preview and its own XP threshold");
        helper.assertTrue(MenuViews.create(player,"sword_enchants").choices().size()==3,"Sword enchants have their own functional page");
        GameActions.execute(player,"swordenchant","sharpness");
        helper.assertTrue(sword.enchants.getOrDefault("sharpness",0)==1&&p.tokens==9940,"One enchant purchase consumes its exact price");
        var boss=br.com.prisonrankup.boss.BossManager.GOBLIN_KING.get().create(level,net.minecraft.world.entity.EntitySpawnReason.COMMAND);boss.healthBar(37);helper.assertTrue(boss.encounterHealth()==37,"Contextual HUD health follows the encounter ledger");
        var zombie=net.minecraft.world.entity.EntityTypes.ZOMBIE.create(level,net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        var damage=new net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent(zombie,new net.neoforged.neoforge.common.damagesource.DamageContainer(level.damageSources().playerAttack(player),2));
        EquipmentCombat.damage(damage);helper.assertTrue(Math.abs(damage.getAmount()-2.04F)<.001F,"Sharpness changes the actual Forge damage event");
        helper.runAfterDelay(5,()->{
            sword.xp=50;GameActions.execute(player,"swordtier","");
            helper.assertTrue(sword.tier==1&&id.equals(EquipmentItems.held(player).id)&&sword.enchants.get("sharpness")==1&&!player.getMainHandItem().isDamageableItem(),"Tier upgrade keeps identity, enchant and infinite durability");
            var restored=PrisonData.JSON.fromJson(PrisonData.JSON.toJson(p),PlayerProfile.class);restored.validate();
            helper.assertTrue(restored.swords.get(id).enchants.get("sharpness")==1&&restored.pickaxeXp==400,"Saved enchants are separate from pickaxe progress");
        });
        helper.runAfterDelay(10,()->{
            sword.tier=10;sword.xp=50000;p.gems=25;
            var updated=new ItemStack(EquipmentItems.swordItem(10));br.com.prisonrankup.compat.ItemData.set(updated,br.com.prisonrankup.compat.ItemData.read(player.getMainHandItem()).copy());EquipmentItems.update(updated,sword);player.setItemInHand(InteractionHand.MAIN_HAND,updated);
            GameActions.execute(player,"page","sword_prestige");
        });
        helper.runAfterDelay(15,()->{
            GameActions.execute(player,"swordprestige","");
            helper.assertTrue(sword.prestige==1&&sword.xp==0&&sword.enchants.get("sharpness")==1&&p.pickaxeXp==400&&p.prestige==0,"Confirmed sword Prestige preserves its enchants and unrelated progression");
            GameActions.logout(player);player.discard();System.out.println("PRISON_SWORD_UI: right-click, preview, exact enchant price, real damage, tier identity, save and confirmed Prestige passed");helper.succeed();
        });
    }
}
