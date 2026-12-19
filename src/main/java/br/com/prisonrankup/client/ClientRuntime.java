package br.com.prisonrankup.client;

import br.com.prisonrankup.PrisonRankup;
import br.com.prisonrankup.data.PrisonData;
import br.com.prisonrankup.network.PrisonNetwork;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import org.lwjgl.glfw.GLFW;
import java.text.NumberFormat;
import java.util.Locale;

@net.neoforged.fml.common.EventBusSubscriber(modid = PrisonRankup.MODID, value = Dist.CLIENT)
public final class ClientRuntime {
    public static PrisonNetwork.View view;
    public static boolean hud = true;
    private static final br.com.prisonrankup.core.RecentMiningGains GAINS=new br.com.prisonrankup.core.RecentMiningGains();
    public static long revealUntil;private static long lastRoll=-1;
    public static final KeyMapping.Category CATEGORY=new KeyMapping.Category(br.com.prisonrankup.compat.Ids.of("prisonrankup","controls"));
    public static final KeyMapping MENU = new KeyMapping("key.prisonrankup.menu", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_UNKNOWN, CATEGORY);
    public static final KeyMapping HUD = new KeyMapping("key.prisonrankup.hud", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_H, CATEGORY);
    public static String number(long n) { return NumberFormat.getIntegerInstance(Locale.US).format(n); }
    private static String compact(long n){return n<10000?number(n):n<1000000?String.format(Locale.ROOT,"%.1fk",n/1000D):n<1000000000?String.format(Locale.ROOT,"%.1fM",n/1000000D):String.format(Locale.ROOT,"%.1fB",n/1000000000D);}
    public static void receive(PrisonNetwork.State state) {
        view = PrisonData.JSON.fromJson(state.json(), PrisonNetwork.View.class);
        boolean newReward=lastRoll>=0&&view.cratesOpened()>lastRoll;
        if(newReward)revealUntil=System.currentTimeMillis()+1200;lastRoll=view.cratesOpened();
        Minecraft mc = Minecraft.getInstance();
        if(newReward){var previous=state.open()?new PrisonScreen(view):mc.gui.screen();String icon=view.page().startsWith("crate_")?br.com.prisonrankup.collection.DeepCrates.icon(view.page().substring(6)):"minecraft:ender_chest";mc.gui.setScreen(new CrateRewardScreen(previous,view.lastLoot(),icon));}
        else if (state.open()&&!(mc.gui.screen() instanceof CrateRewardScreen)) mc.gui.setScreen(new PrisonScreen(view));
    }
    @SubscribeEvent public static void tick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) { view = null;lastRoll=-1;revealUntil=0;GAINS.clear(); return; }
        while (MENU.consumeClick()) PrisonNetwork.request("page", "home");
        while (HUD.consumeClick()) {
            if(com.mojang.blaze3d.platform.InputConstants.isKeyDown(mc.getWindow(), GLFW.GLFW_KEY_LEFT_CONTROL)) {
                int size=(PrisonClientConfig.HUD_SIZE.get()+1)%4;PrisonClientConfig.HUD_SIZE.set(size);PrisonClientConfig.SPEC.save();
                mc.player.sendOverlayMessage(net.minecraft.network.chat.Component.literal("HUD: "+new String[]{"compact auto","small","medium","large"}[size]));
            }else hud = !hud;
        }
    }
    @net.neoforged.fml.common.EventBusSubscriber(modid = PrisonRankup.MODID, value = Dist.CLIENT)
    public static final class Registration {
        @SubscribeEvent public static void payloads(net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent event) {
            event.register(PrisonNetwork.State.TYPE,(state,context)->ClientRuntime.receive(state));
            event.register(PrisonNetwork.MiningGain.TYPE,(gain,context)->GAINS.add(gain.item(),gain.amount(),System.currentTimeMillis()));
        }
        @SubscribeEvent public static void keys(RegisterKeyMappingsEvent e) { e.registerCategory(CATEGORY); e.register(MENU); e.register(HUD); }
        @SubscribeEvent public static void overlays(RegisterGuiLayersEvent e) {
            e.registerAboveAll(br.com.prisonrankup.compat.Ids.of("prisonrankup","prison_status"), (graphics, partial) -> {
                int width=graphics.guiWidth(),height=graphics.guiHeight();
                Minecraft mc = Minecraft.getInstance();
                if (!hud || view == null || mc.player == null || mc.gui.screen() != null || mc.gui.hud.isHidden()
                    || !mc.player.level().dimension().identifier().toString().equals("prisonrankup:prison")) return;
                var pos=mc.player.blockPosition();String area="Lobby";
                for(var mine:br.com.prisonrankup.world.PrisonWorld.MINES)if(pos.distSqr(mine.spawn())<128*128){area="Mine "+br.com.prisonrankup.core.Balance.rankName(mine.rank())+" • "+mine.name();break;}
                if(pos.getX()<=-8100&&pos.getZ()>=0)area="Plot • Your base";
                if(pos.getX()>=8192&&pos.getZ()>=8192)area="Boss Arena";
                if(pos.getX()<=-7800000&&pos.getZ()<=-8700000)area="Your Island";
                double guiScale=mc.getWindow().getGuiScale();
                float scale=(float)(HudLayout.pixelScale((int)Math.round(width*guiScale),(int)Math.round(height*guiScale),PrisonClientConfig.HUD_SIZE.get())/guiScale);
                graphics.pose().pushMatrix();graphics.pose().scale(scale,scale);
                int x=6,y=6,w=HudLayout.WIDTH;
                PixelUi.panel(graphics,x,y,w,HudLayout.HEIGHT,false);
                PixelUi.text(graphics,"SKY PRISON",x+9,y+8,PixelUi.GOLD,w-18);
                PixelUi.text(graphics,"Rank "+view.rank()+"  |  P"+view.prestige()+"  |  "+area,x+9,y+20,PixelUi.MUTED,w-18);
                String[] ids={"money","tokens","gems"};long[] values={view.money(),view.tokens(),view.gems()};
                for(int i=0;i<3;i++){int sx=x+9+i*(w-18)/3;PixelUi.icon(graphics,ids[i],sx,y+32);PixelUi.text(graphics,compact(values[i]),sx+14,y+34,PixelUi.CREAM,(w-18)/3-16);}
                var held=mc.player.getMainHandItem();var tag=br.com.prisonrankup.compat.ItemData.read(held);
                boolean sword=br.com.prisonrankup.equipment.EquipmentItems.tier(held)>=0&&tag!=null&&tag.contains("PrisonSword")&&tag.read("PrisonOwner",net.minecraft.core.UUIDUtil.CODEC).isPresent()&&tag.read("PrisonOwner",net.minecraft.core.UUIDUtil.CODEC).orElseThrow().equals(mc.player.getUUID());
                boolean hoe=held.is(br.com.prisonrankup.game.PrisonItems.HOE.get())&&tag.getStringOr("PrisonOwner","").equals(mc.player.getUUID().toString());
                long xp=hoe?tag.getLongOr("HoeXp",0L):sword?tag.getLongOr("SwordXp",0L):view.pickaxeXp();
                int level=hoe?Math.min(100,1+(int)Math.sqrt(xp/20.0)):sword?br.com.prisonrankup.equipment.EquipmentExperience.level(xp,true):view.pickaxeLevel();
                long start=hoe?20L*(level-1)*(level-1):sword?br.com.prisonrankup.equipment.EquipmentExperience.threshold(level,true):view.pickaxeStart();
                long next=hoe?20L*level*level:sword?br.com.prisonrankup.equipment.EquipmentExperience.threshold(level+1,true):view.pickaxeNext();
                if(hoe)PixelUi.item(graphics,"prisonrankup:harvest_hoe",tag.getIntOr("CustomModelData",0),x+9,y+47,0.8F);else PixelUi.icon(graphics,sword?"sword":"pickaxe",x+9,y+48);
                PixelUi.bar(graphics,x+25,y+46,w-34,(hoe?"Hoe":sword?"Sword":"Pick.")+" Lv"+level+" XP",Math.max(0,xp-start),Math.max(0,next-start),sword?0xFFAD729D:0xFF438CAA);
                PixelUi.icon(graphics,"bag",x+9,y+68);
                PixelUi.bar(graphics,x+25,y+66,w-34,"Backpack",view.used(),view.capacity(),0xFF79A860);
                PixelUi.text(graphics,view.objective(),x+9,y+85,view.objective().startsWith("Rank up ready!")?0xFF89E3A2:PixelUi.MUTED,w-18);
                graphics.pose().popMatrix();
                var gains=GAINS.visible(System.currentTimeMillis());
                if(!gains.isEmpty()) {
                    graphics.pose().pushMatrix();graphics.pose().scale(scale,scale);
                    int gx=6,gy=(int)(height/scale)-58-gains.size()*21;
                    for(var gain:gains) {
                        graphics.fill(gx,gy,gx+172,gy+20,0xA020222A);
                        PixelUi.item(graphics,gain.item(),-1,gx+3,gy+2,1F);
                        var id=net.minecraft.resources.Identifier.tryParse(gain.item());
                        var item=id==null?net.minecraft.world.item.Items.AIR:net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(id);
                        String name=item==null?"Resources":item.getDefaultInstance().getHoverName().getString();
                        PixelUi.text(graphics,"+"+compact(gain.amount())+" "+name,gx+23,gy+6,0xFFBAE6A0,145);
                        gy+=21;
                    }
                    graphics.pose().popMatrix();
                }
                var bosses=mc.level.getEntitiesOfClass(br.com.prisonrankup.boss.GoblinKingEntity.class,mc.player.getBoundingBox().inflate(20));
                if(!bosses.isEmpty()) {
                    var boss=bosses.get(0);graphics.pose().pushMatrix();graphics.pose().scale(scale,scale);int bx=Math.max(6,(int)(width/scale)-222),by=6;
                    PixelUi.panel(graphics,bx,by,216,62,false);
                    PixelUi.item(graphics,br.com.prisonrankup.boss.BossCatalog.ticketId(boss.kind()),-1,bx+10,by+12,1.5F);
                    PixelUi.text(graphics,boss.kind().name(),bx+42,by+9,PixelUi.rarity(boss.kind().rarity()),165);
                    PixelUi.bar(graphics,bx+42,by+22,162,"Health",(long)Math.ceil(boss.finishing()?0:boss.encounterHealth()),(long)Math.ceil(boss.encounterMaximum()),0xFFBE5350);
                    PixelUi.text(graphics,boss.finishing()?"Boss defeated!":boss.kind().rarity()+" | Watch attack warnings",bx+10,by+46,PixelUi.CREAM,195);graphics.pose().popMatrix();
                }

            });
        }
    }
}
