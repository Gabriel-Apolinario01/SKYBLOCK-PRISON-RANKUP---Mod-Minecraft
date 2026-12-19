package br.com.prisonrankup.client;

import br.com.prisonrankup.network.PrisonNetwork;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import java.util.*;

/** Responsive equipment bench and compact catalogs, fed by authoritative server state. */
public final class PrisonScreen extends Screen {
    private final PrisonNetwork.View view;
    private int page,lineOffset,x,y,pw,ph,infoY,infoHeight,actionY,rows,columns,count;
    private boolean equipment,equipmentTabs;
    public PrisonScreen(PrisonNetwork.View view){super(Component.literal(view.title()));this.view=view;}
    private void nav(int bx,int by,int bw,String label,String target,boolean selected) {
        addRenderableWidget(new PixelButton(bx,by,bw,20,label,"","",true,selected,()->PrisonNetwork.request("page",target)));
    }
    @Override protected void init() {
        clearWidgets();boolean confirmation=view.page().startsWith("plot_delete_")||view.page().equals("rebirth")||view.page().equals("prestige")||view.page().endsWith("_prestige")||view.page().endsWith("_recover")||view.page().endsWith("_sale");
        equipmentTabs=view.display()!=null&&(view.page().startsWith("pickaxe")||view.page().startsWith("sword")||view.page().startsWith("enchant")||view.page().startsWith("hoe"));
        equipment=equipmentTabs&&!confirmation;
        pw=Math.min(484,width-12);columns=pw>=350?2:1;
        int confirmationLines=view.lines().stream().mapToInt(line->font.split(Component.literal(line),pw-36).size()).sum();
        int target=equipment?316:Math.min(336,123+((Math.min(view.choices().size(),8)+columns-1)/columns)*44);
        if(confirmation)target=136+confirmationLines*10+(equipmentTabs?24:0);
        ph=Math.min(height-12,target);x=(width-pw)/2;y=(height-ph)/2;
        infoY=y+42;infoHeight=equipment?78:Math.min(56,18+view.lines().size()*10);
        if(confirmation)infoHeight=Math.min(ph-120,10+confirmationLines*10);
        if(equipmentTabs){boolean sword=view.page().startsWith("sword"),hoe=view.page().startsWith("hoe");String root=hoe?"hoe":sword?"sword":"pickaxe";int tw=(pw-20)/(hoe?3:4);
            String[] labels=hoe?new String[]{"Evolution","Enchantments","Prestige"}:new String[]{"Evolution","Enchantments","Abilities","Prestige"};String[] tabs=hoe?new String[]{"hoe","hoe_enchants","hoe_prestige"}:new String[]{root,sword?"sword_enchants":"enchants",root+"_skills",root+"_prestige"};
            for(int i=0;i<labels.length;i++)nav(x+10+i*tw,y+31,tw-2,labels[i],tabs[i],view.page().equals(tabs[i]));infoY=y+55;
        }
        int buttonHeight=equipment?38:44;
        actionY=infoY+infoHeight+6;
        rows=Math.max(1,Math.min(equipment?3:4,(y+ph-32-actionY)/buttonHeight));count=rows*columns;
        if(page*count>=view.choices().size())page=0;
        int bw=(pw-24)/columns;
        for(int i=page*count;i<Math.min(view.choices().size(),(page+1)*count);i++) {
            var c=view.choices().get(i);int n=i-page*count;
            addRenderableWidget(new PixelButton(x+10+n%columns*(bw+4),actionY+n/columns*buttonHeight,bw,buttonHeight-4,c.label(),c.tooltip(),c.icon(),c.enabled(),c.tooltip().startsWith("Claimed:")||c.label().startsWith("Unequip")||c.label().startsWith("Pause"),()->{
                if(c.action().equals("crate")&&ClientRuntime.revealUntil>System.currentTimeMillis())return;
                PrisonNetwork.request(c.action(),c.argument());if(Set.of("visit","mine","plot","arena","spawn","island").contains(c.action()))onClose();
            }));
        }
        addRenderableWidget(new PixelButton(x+10,y+ph-27,48,20,"Back","Return to the current service or parent menu","",true,false,()->PrisonNetwork.request("back",view.page())));
        addRenderableWidget(new PixelButton(x+62,y+ph-27,48,20,"Close","Close this menu","",true,false,this::onClose));
        if(view.choices().size()>count){
            int last=(view.choices().size()-1)/count;
            int base=x+pw-168;
            addRenderableWidget(new PixelButton(base,y+ph-27,25,20,"<<","First Page","",page>0,false,()->{page=0;init();}));
            addRenderableWidget(new PixelButton(base+28,y+ph-27,22,20,"<","Previous Page","",page>0,false,()->{page--;init();}));
            addRenderableWidget(new PixelButton(base+110,y+ph-27,22,20,">","Next Page","",page<last,false,()->{page++;init();}));
            addRenderableWidget(new PixelButton(base+135,y+ph-27,25,20,">>","Last Page","",page<last,false,()->{page=last;init();}));
        }
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float dt) {
        // Screen's 26.2 extraction wrapper already draws/blurs the background once.
        PixelUi.panel(g,x,y,pw,ph,view.page().contains("farm")||view.page().contains("pet"));
        PixelUi.text(g,title.getString(),x+12,y+12,PixelUi.GOLD,pw-24);
        if(!equipmentTabs) {
            int tx=x+12;for(var pair:List.of(new String[]{"money",ClientRuntime.number(view.money())},new String[]{"tokens",ClientRuntime.number(view.tokens())},new String[]{"gems",ClientRuntime.number(view.gems())})) {
                PixelUi.icon(g,pair[0],tx,y+26);PixelUi.text(g,pair[1],tx+15,y+28,PixelUi.CREAM,100);tx+=Math.min(118,(pw-24)/3);
            }
        }
        PixelUi.inset(g,x+10,infoY,pw-20,infoHeight);
        int textX=x+18,textW=pw-36;
        if(equipment&&view.display()!=null) {
            var d=view.display();int preview=62;PixelUi.panel(g,x+14,infoY+4,preview,infoHeight-8,false);
            PixelUi.item(g,d.icon(),d.model(),x+24,infoY+14,2.5F);
            PixelUi.text(g,"P"+d.prestige(),x+24,infoY+infoHeight-19,PixelUi.GOLD,42);
            textX=x+84;textW=pw-102;
            PixelUi.text(g,d.rarity()+"  |  Level "+d.level(),textX,infoY+6,PixelUi.rarity(d.rarity()),textW);
            PixelUi.bar(g,textX,infoY+19,textW,"Level XP",Math.max(0,d.xp()-d.start()),Math.max(0,d.next()-d.start()),0xFF50A9CB);
            PixelUi.text(g,"Total XP earned: "+ClientRuntime.number(d.xp()),textX,infoY+42,PixelUi.CREAM,textW);
            PixelUi.text(g,d.caption(),textX,infoY+54,PixelUi.MUTED,textW);
            if(!view.lines().isEmpty())PixelUi.text(g,view.lines().get(Math.min(lineOffset,view.lines().size()-1)),textX,infoY+65,PixelUi.MUTED,textW);
        }else {
            var wrapped=new ArrayList<net.minecraft.util.FormattedCharSequence>();
            for(String line:view.lines())wrapped.addAll(font.split(Component.literal(line),textW));
            int max=(infoHeight-10)/10;lineOffset=Math.max(0,Math.min(lineOffset,Math.max(0,wrapped.size()-max)));
            for(int i=0;i<max&&lineOffset+i<wrapped.size();i++)g.text(font,wrapped.get(lineOffset+i),textX,infoY+5+i*10,PixelUi.CREAM,false);
            if(wrapped.size()>max)PixelUi.text(g,"+",x+pw-20,infoY+infoHeight-12,PixelUi.GOLD,8);
        }
        if(view.choices().size()>count)PixelUi.text(g,(page+1)+" / "+((view.choices().size()+count-1)/count),x+pw-111,y+ph-21,PixelUi.MUTED,52);
        super.extractRenderState(g,mx,my,dt);
        if(view.page().startsWith("crate_")&&ClientRuntime.revealUntil>System.currentTimeMillis()){
            int cx=width/2,cy=height/2;PixelUi.panel(g,cx-105,cy-48,210,96,false);
            double t=(ClientRuntime.revealUntil-System.currentTimeMillis())/1600D;
            PixelUi.item(g,br.com.prisonrankup.collection.DeepCrates.icon(view.page().substring(6)),-1,cx-17,cy-30,2.2F);
            for(int i=0;i<8;i++){double a=i*Math.PI/4+t*3;int sx=cx+(int)(Math.cos(a)*(32+12*(1-t))),sy=cy-12+(int)(Math.sin(a)*28);g.fill(sx,sy,sx+2,sy+2,PixelUi.GOLD);}
            PixelUi.text(g,"Revealing your reward...",cx-87,cy+28,PixelUi.GOLD,180);
        }

    }
    @Override public boolean mouseScrolled(double mx,double my,double horizontal,double delta){lineOffset=Math.max(0,lineOffset-(int)Math.signum(delta));return true;}
    @Override public boolean isPauseScreen(){return false;}
}
