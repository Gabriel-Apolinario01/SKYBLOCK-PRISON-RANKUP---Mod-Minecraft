package br.com.prisonrankup.client;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

/** Shows the server's already-granted reward; visual animation never rerolls loot. */
public final class CrateRewardScreen extends Screen {
    private final Screen previous;
    private final String reward,icon;
    private final long revealAt=System.currentTimeMillis()+1200;
    private int x,y,w,h;
    private PixelButton done;
    public CrateRewardScreen(Screen previous,String reward,String icon){super(Component.literal("CRATE REWARD"));this.previous=previous;this.reward=reward;this.icon=icon;}
    @Override protected void init(){
        w=Math.min(340,width-20);int lines=font.split(Component.literal(reward),w-30).size();h=Math.min(height-20,Math.max(142,92+lines*11));x=(width-w)/2;y=(height-h)/2;
        done=new PixelButton(x+w/2-54,y+h-30,108,22,"Continue","Reward already received","minecraft:lime_dye",false,false,this::onClose);addRenderableWidget(done);
    }
    @Override public void tick(){done.active=System.currentTimeMillis()>=revealAt;}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float dt){
        PixelUi.panel(g,x,y,w,h,false);boolean revealed=System.currentTimeMillis()>=revealAt;
        PixelUi.text(g,revealed?"YOU RECEIVED":"OPENING YOUR CRATE",x+14,y+12,PixelUi.GOLD,w-28);
        PixelUi.item(g,icon,-1,x+w/2-12,y+29,1.5F);
        if(revealed){int lineY=y+59;for(var line:font.split(Component.literal(reward),w-28)){if(lineY>y+h-40)break;g.text(font,line,x+14,lineY,PixelUi.CREAM,false);lineY+=11;}}
        else PixelUi.text(g,"Revealing your reward...",x+14,y+68,PixelUi.CREAM,w-28);
        super.extractRenderState(g,mx,my,dt);
    }
    @Override public void onClose(){minecraft.gui.setScreen(previous);}
    @Override public boolean isPauseScreen(){return false;}
}
