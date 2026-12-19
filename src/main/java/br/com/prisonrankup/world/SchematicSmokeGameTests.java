package br.com.prisonrankup.world;

import br.com.prisonrankup.game.MenuViews;
import br.com.prisonrankup.npc.NpcServices;
import net.minecraft.gametest.framework.GameTestHelper;

public final class SchematicSmokeGameTests {
    @br.com.prisonrankup.compat.DeepTest(template="empty",timeoutTicks=16000,batch="prison_schematic")
    public static void suppliedBuildsMarkersAndPaidRankShops(GameTestHelper h) {
        var level=PrisonWorld.level(h.getLevel().getServer());
        var data=SchematicWorldData.get(level);
        for(String key:java.util.List.of("hub","mine:0","plot:321","arena:321"))data.request(key);
        int[] ticks={0};boolean[] complete={false};
        h.onEachTick(()->{
            if(complete[0])return;
            if(++ticks[0]%100==0)System.out.println("DEEP_SCHEMATIC_PROGRESS "+PrisonWorld.mapUpdateStatus(level.getServer()));
            for(String key:java.util.List.of("hub","mine:0","plot:321","arena:321")) {
                var job=data.jobs.get(key);h.assertTrue(job.error.isEmpty(),key+": "+job.error);if(!job.complete)return;
            }
            if(data.mines.get(0).cursor!=-1)return;
            for(var s:NpcServices.ALL)level.setChunkForced(s.pos().getX()>>4,s.pos().getZ()>>4,true);
            if(NpcServices.ALL.stream().anyMatch(s->level.getEntity(s.uuid())==null))return;
            complete[0]=true;
            h.assertTrue(NpcServices.ALL.size()==12&&NpcServices.find("mines")==null,"Twelve marked services, no retired NPCs");
            for(var s:NpcServices.ALL) {
                var entity=level.getEntity(s.uuid());
                h.assertTrue(entity instanceof br.com.prisonrankup.npc.ServiceNpc,"Real service entity: "+s.id());
                h.assertTrue(entity.blockPosition().equals(s.pos())&&Math.abs(net.minecraft.util.Mth.wrapDegrees(entity.getYRot()-SchematicCatalog.npcYaw(s.id())))<.1,"Exact NPC sign position/facing");
                h.assertTrue(level.isEmptyBlock(s.visitor())&&level.isEmptyBlock(s.visitor().above()),"Arrival marker is clear: "+s.id());
                h.assertTrue(!s.pos().equals(s.visitor()),"Warp marker is separate from the NPC");
            }
            var player=new net.neoforged.neoforge.common.util.FakePlayer(level,new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"rank-shop-test"));
            var profile=br.com.prisonrankup.data.PrisonData.get(level).profile(player);profile.initialized=true;profile.rank=17;profile.highestRank=17;profile.money=1000000;
            var home=MenuViews.create(player,"home");
            h.assertTrue(home.choices().stream().noneMatch(c->c.action().equals("page")&&java.util.Set.of("pickaxe","sword","crates","plots","farms","spawners","backpack").contains(c.argument())),"Home contains only general systems and Backpack Sell");
            h.assertTrue(home.choices().stream().noneMatch(c->c.label().equals("Backpack")||c.argument().equals("achievements")),"Backpack and Achievements removed from Home");
            h.assertTrue(MenuViews.create(player,"sell").choices().stream().noneMatch(c->c.action().equals("visit")),"Sell has no service warp");
            for(String service:java.util.List.of("blacksmith","archer")) {
                var menu=MenuViews.create(player,service);
                h.assertTrue(menu.choices().stream().filter(c->c.action().equals("rankgear")).count()==18&&menu.choices().stream().allMatch(c->c.action().equals("rankgear")||service.equals("archer")&&c.action().equals("arrows")),"Merchant only sells eighteen rank offers");
                var at=NpcServices.find(service).visitor();player.snapTo(at.getX()+.5,at.getY(),at.getZ()+.5,SchematicCatalog.visitorYaw(service),0);
                long before=profile.money;boolean armor=service.equals("blacksmith");
                br.com.prisonrankup.equipment.RankGearShop.buy(player,armor?"armor:0":"bow:0");
                h.assertTrue(profile.money==before-br.com.prisonrankup.equipment.RankGear.price(0,armor),"Unlocked equipment is still paid");
            }
            var saved=SchematicWorldData.load(data.save());
            h.assertTrue(saved.ready("hub")&&saved.ready("arena:321")&&saved.jobs.get("hub").hash.equals(SchematicCatalog.get("lobby").sha256()),"Persistent job cursor/hash and completion");
            h.assertTrue(PrisonWorld.isBossArea(PrisonWorld.arenaArrival(321),321),"Marked arena entrance accepts tickets");
            for(var s:NpcServices.ALL)level.setChunkForced(s.pos().getX()>>4,s.pos().getZ()>>4,false);
            System.out.println("DEEP_SCHEMATIC_06: actual lobby, mine A, Plot, arena, 12 marker NPCs and two paid rank shops passed in "+ticks[0]+" ticks");
            h.succeed();
        });
    }
}
