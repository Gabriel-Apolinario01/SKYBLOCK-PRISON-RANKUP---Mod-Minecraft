package br.com.prisonrankup.world;

import br.com.prisonrankup.game.*;
import br.com.prisonrankup.collection.*;
import br.com.prisonrankup.data.PrisonData;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.item.*;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;



public final class DeepGameTests {
    private static net.minecraft.server.level.ServerPlayer player(GameTestHelper h){return new net.neoforged.neoforge.common.util.FakePlayer(h.getLevel(),new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"deep-migration"));}
    @br.com.prisonrankup.compat.DeepTest(template="empty",timeoutTicks=100)
    public static void mountedLabelKeepsItsScaleAndIdentity(GameTestHelper h){
        var level=h.getLevel();level.setChunkForced(0,-3,true);
        h.succeedWhen(()->{
        h.assertTrue(level.isPositionEntityTicking(new BlockPos(0,92,-35)),"Waiting for label chunk");
        HubLabels.tick(level);
        var id=java.util.UUID.nameUUIDFromBytes("prisonrankup:label:deep_prison".getBytes(java.nio.charset.StandardCharsets.UTF_8));
        var label=level.getEntity(id);h.assertTrue(label instanceof net.minecraft.world.entity.Display.TextDisplay,"Mounted title is a real text display");
        var tag=br.com.prisonrankup.compat.EntityNbt.save(label);
        var transform=com.mojang.math.Transformation.EXTENDED_CODEC.parse(net.minecraft.nbt.NbtOps.INSTANCE,tag.get("transformation")).result().orElseThrow();
        h.assertTrue(Math.abs(transform.scale().x()-4.5F)<.001F&&tag.read("text",net.minecraft.network.chat.ComponentSerialization.CODEC,level.registryAccess().createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE)).orElseThrow().getString().contains("SKY PRISON"),"Display must retain its large readable scale and title after loading NBT");
        HubLabels.tick(level);h.assertTrue(level.getEntity(id)==label,"Refreshing labels must not replace or duplicate entities");level.setChunkForced(0,-3,false);});
    }
    @br.com.prisonrankup.compat.DeepTest(template="empty",timeoutTicks=100)
    public static void starMigrationAndRealMenuClicks(GameTestHelper h){
        var player=player(h);var data=PrisonData.get(h.getLevel());var p=data.profile(player);p.initialized=true;
        for(int i=0;i<36;i++)player.getInventory().setItem(i,new ItemStack(Items.COBBLESTONE,64));
        var precious=new ItemStack(Items.DIAMOND,17);precious.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,net.minecraft.network.chat.Component.literal("Keep my name"));player.getInventory().setItem(8,precious);
        MenuStar.reconcile(player);h.assertTrue(MenuStar.valid(player,player.getInventory().getItem(8)),"Menu star occupies slot 9");
        h.assertTrue(p.pendingStacks.size()==1&&p.pendingStacks.get(0).contains("Keep my name"),"Displaced named item is safely queued with all NBT");
        var menu=player.inventoryMenu;
        for(var type:new ContainerInput[]{ContainerInput.PICKUP,ContainerInput.QUICK_MOVE,ContainerInput.THROW,ContainerInput.CLONE})menu.clicked(44,0,type,player);
        menu.clicked(36,8,ContainerInput.SWAP,player);
        h.assertTrue(MenuStar.valid(player,player.getInventory().getItem(8))&&menu.getCarried().isEmpty(),"Real menu clicks and hotbar swaps are blocked by the loaded Mixin");
        player.getInventory().setItem(8,new ItemStack(Items.DIRT));h.assertTrue(MenuStar.isStar(player.getInventory().getItem(8)),"Server overwrite is rejected");
        player.getInventory().setItem(0,ItemStack.EMPTY);MenuStar.deliver(player);MenuStar.reconcile(player);MenuStar.reconcile(player);
        h.assertTrue(p.pendingStacks.isEmpty()&&player.getInventory().getItem(0).getCount()==17&&player.getInventory().getItem(0).getHoverName().getString().equals("Keep my name"),"Delivery is exact and migration is idempotent");
        player.getInventory().setSelectedSlot(8);player.drop(false);h.assertTrue(br.com.prisonrankup.game.MenuStar.valid(player,player.getInventory().getItem(8)),"Menu item cannot be dropped");
        var view=MenuViews.create(player,"home");
        h.assertTrue(view.choices().stream().anyMatch(c->c.action().equals("page")&&c.argument().equals("contracts"))
            &&view.choices().stream().noneMatch(c->java.util.Set.of("pickaxe","sword","hoe").contains(c.argument())),
            "Personal menu exposes Contracts and keeps equipment in tool menus");
        h.succeed();
    }
    @br.com.prisonrankup.compat.DeepTest(template="empty",timeoutTicks=100)
    public static void physicalKeyAndCratePersistence(GameTestHelper h){
        var player=player(h);var data=PrisonData.get(h.getLevel());var p=data.profile(player);p.initialized=true;p.keys.put("rare",2);p.keys.put("mythic",1);p.keys.put("common",1);
        MenuStar.reconcile(player);PhysicalKeys.materialize(player);
        h.assertTrue(PhysicalKeys.available(player,"epic")==2&&PhysicalKeys.available(player,"legendary")==1&&PhysicalKeys.available(player,"common")==1,"Legacy numeric keys convert to physical items without losing counts");
        PhysicalKeys.materialize(player);h.assertTrue(PhysicalKeys.available(player,"epic")==2,"Key conversion does not run twice");
        var key=player.getInventory().getNonEquipmentItems().stream().filter(s->br.com.prisonrankup.compat.ItemData.has(s)&&s.getHoverName().getString().equals("Basic Key")).findFirst().orElseThrow();
        ItemStack duplicate=key.copy();PhysicalKeys.open(player,"common");p=data.profile(player);
        long opened=p.cratesOpened;player.getInventory().add(duplicate);p.crateUnlockTick=0;
        boolean refused=false;try{PhysicalKeys.open(player,"common");}catch(IllegalArgumentException expected){refused=true;}
        h.assertTrue(refused&&p.cratesOpened==opened,"Copied consumed receipts cannot redeem another reward");
        var restored=PrisonData.JSON.fromJson(PrisonData.JSON.toJson(p),br.com.prisonrankup.core.PlayerProfile.class);restored.validate();
        h.assertTrue(!restored.lastCrateReceipt.isEmpty()&&restored.lastLoot.equals(p.lastLoot),"Resolved loot and receipt survive serialization before reveal");
        h.succeed();
    }
    @br.com.prisonrankup.compat.DeepTest(template="empty",timeoutTicks=100)
    public static void hubAnnexGeometryAndSafeMineEdges(GameTestHelper h){
        var level=h.getLevel();
        for(var service:br.com.prisonrankup.npc.NpcServices.REVISION9){
            var pos=service.visitor();h.assertTrue(RefinedHub.block(pos).isAir()&&RefinedHub.block(pos.above()).isAir()&&RefinedHub.block(pos.below()).isSolid(),"Every service has a clear landing with a solid floor: "+service.id());
            h.assertTrue(RefinedHub.block(service.pos()).isAir()&&RefinedHub.block(service.pos().above()).isAir(),"NPC is not embedded in a structure: "+service.id());
        }
        for(int x=27;x<=96;x++){var floor=DeepPlot.block(new BlockPos(x,79,0),null);level.setBlock(new BlockPos(x,79,800),floor,3);h.assertTrue(floor.isSolid(),"Boss corridor and arena have continuous real floor");}
        for(int rank=0;rank<18;rank++)for(int x=-16;x<=16;x++){
            var pos=new BlockPos(PrisonWorld.MINES.get(rank).centerX()+x,81,16);var old=FantasyRoutes.mineAfter(rank,pos);level.setBlock(pos,old,2);
            int i=x+16+32*33+2*33*33;String key="deep_mine:"+rank;DeepUpgrade.place(level,key,i);DeepUpgrade.place(level,key,DeepUpgrade.cells(key)+i);DeepUpgrade.place(level,key,2*DeepUpgrade.cells(key)+i);
            h.assertTrue(!level.getBlockState(pos).isAir(),"Every mine's formerly open rear edge now has a real guardrail");
        }
        h.assertTrue(DeepPlot.block(new BlockPos(-10,80,12),Blocks.WHEAT.defaultBlockState()).isAir(),"Prebuilt wheat is removed from the target blueprint");h.succeed();
    }
}
