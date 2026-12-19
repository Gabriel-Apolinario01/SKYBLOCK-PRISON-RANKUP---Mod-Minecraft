package br.com.prisonrankup.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.*;
import net.minecraft.network.chat.Component;

final class PixelButton extends AbstractWidget {
    private final Runnable action;
    private final String detail,icon;
    private final boolean selected;
    private boolean dimmed;
    private long pressedUntil;
    PixelButton(int x,int y,int w,int h,String label,String detail,String icon,boolean enabled,boolean selected,Runnable action) {
        super(x,y,w,h,Component.literal(label));this.action=action;this.detail=detail;this.icon=icon;this.selected=selected;active=enabled;dimmed=detail.startsWith("Locked:");
        setTooltip(Tooltip.create(Component.literal(label+(detail.isBlank()?"":"\n"+detail))));
    }
    @Override protected void extractWidgetRenderState(GuiGraphicsExtractor g,int mx,int my,float dt) {
        boolean pressed=System.currentTimeMillis()<pressedUntil,hover=isHoveredOrFocused();int x=getX(),y=getY()+(pressed?1:0),w=getWidth(),h=getHeight();
        int bg=detail.startsWith("Claimed:")?0xFF4A714E:(!active||dimmed)?0xFF494247:pressed?0xFF64452F:selected?0xFF4A714E:hover?0xFFAD7445:0xFF86583B;
        g.fill(x,y,x+w,y+h,PixelUi.INK);g.fill(x+1,y+1,x+w-1,y+h-2,bg);
        g.fill(x+2,y+1,x+w-2,y+2,active?0xFFD7A66A:0xFF73646A);g.fill(x+2,y+h-3,x+w-2,y+h-2,0xFF4A332C);
        int tx=x+6,tw=w-12;
        if(!icon.isBlank()){PixelUi.inset(g,x+4,y+4,22,h-8);PixelUi.item(g,icon,-1,x+7,y+(h-16)/2,1);tx=x+31;tw=w-37;}
        var font=Minecraft.getInstance().font;var lines=font.split(getMessage(),tw);
        int ty=y+(h<=24?(h-9)/2:5);
        if(h>=34&&!detail.isBlank())PixelUi.text(g,getMessage().getString(),tx,ty,active?PixelUi.CREAM:0xFFAB9892,tw);
        else for(int i=0;i<Math.min(h<=24?1:2,lines.size());i++)g.text(font,lines.get(i),tx,ty+i*10,active?PixelUi.CREAM:0xFFAB9892,false);
        if(h>=34&&!detail.isBlank())PixelUi.text(g,detail,tx,y+h-13,active?0xFFDFCBAC:0xFFAB9892,tw);
        if(selected)g.fill(x+1,y+2,x+3,y+h-3,0xFF82D38B);
    }
    @Override public void onClick(net.minecraft.client.input.MouseButtonEvent event,boolean doubleClick){pressedUntil=System.currentTimeMillis()+250;action.run();}
    @Override protected void updateWidgetNarration(NarrationElementOutput output){output.add(NarratedElementType.TITLE,getMessage());}
}
