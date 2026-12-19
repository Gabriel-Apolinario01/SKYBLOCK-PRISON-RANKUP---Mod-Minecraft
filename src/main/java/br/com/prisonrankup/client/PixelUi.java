package br.com.prisonrankup.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.registries.BuiltInRegistries;

/** Pixel geometry is drawn at GUI scale, never stretched across a screen. */
public final class PixelUi {
    public static final int INK=0xFF211B25,CREAM=0xFFF7E6B4,GOLD=0xFFE7B65B,MUTED=0xFFC6AF93;
    public static void panel(GuiGraphicsExtractor g,int x,int y,int w,int h,boolean leaves) {
        g.fill(x+3,y+4,x+w+3,y+h+4,0x80000000);
        g.fill(x,y,x+w,y+h,INK);g.fill(x+2,y+2,x+w-2,y+h-2,0xFF643C2B);
        g.fill(x+4,y+4,x+w-4,y+h-4,0xFF352E32);
        for(int sy=y+6;sy<y+h-6;sy+=12)g.fill(x+5,sy,x+w-5,sy+1,0xFF3C3335);
        for(int sx=x+4;sx<x+w-4;sx+=8){int end=Math.min(sx+8,x+w-4);g.fill(sx,y+2,end,y+5,0xFFBF8650);g.fill(sx,y+h-5,end,y+h-2,0xFF805535);}
        for(int sy=y+5;sy<y+h-5;sy+=8){g.fill(x+2,sy,x+5,Math.min(sy+8,y+h-5),0xFFA16D43);g.fill(x+w-5,sy,x+w-2,Math.min(sy+8,y+h-5),0xFF805535);}
        for(int rx:new int[]{x,x+w-7})for(int ry:new int[]{y,y+h-7}) {
            g.fill(rx,ry,rx+7,ry+7,INK);g.fill(rx+1,ry+1,rx+6,ry+6,0xFF718082);g.fill(rx+2,ry+2,rx+4,ry+4,0xFFD5D4AE);
        }
        if(leaves)for(int i=0;i<5;i++){int lx=x+w-12-i*5,ly=y+4+(i%2)*3;g.fill(lx,ly,lx+6,ly+4,0xFF244A32);g.fill(lx,ly,lx+4,ly+2,0xFF79AD53);}
    }
    public static void inset(GuiGraphicsExtractor g,int x,int y,int w,int h) {g.fill(x,y,x+w,y+h,0xFF1E2029);g.fill(x+1,y+1,x+w-1,y+h-1,0xFF292831);g.fill(x+1,y+1,x+w-1,y+2,0xFF121620);}
    public static void text(GuiGraphicsExtractor g,String s,int x,int y,int color,int width) {
        var font=Minecraft.getInstance().font;
        if(font.width(s)>width)s=font.plainSubstrByWidth(s,Math.max(0,width-9))+"...";
        g.text(font,s,x,y,color,false);
    }
    public static void bar(GuiGraphicsExtractor g,int x,int y,int w,String name,long value,long max,int color) {
        text(g,name+"  "+ClientRuntime.number(value)+" / "+ClientRuntime.number(max),x,y,CREAM,w);
        g.fill(x,y+11,x+w,y+18,INK);g.fill(x+1,y+12,x+w-1,y+17,0xFF544443);
        int fill=(int)((w-2)*Math.max(0,Math.min(1D,(double)value/Math.max(1,max))));
        g.fill(x+1,y+12,x+1+fill,y+17,color);g.fill(x+1,y+12,x+1+fill,y+13,0x90FFFFFF);
        for(int i=1;i<4;i++)g.fill(x+w*i/4,y+13,x+w*i/4+1,y+17,0x40302432);
    }
    public static void item(GuiGraphicsExtractor g,String id,int model,int x,int y,float scale) {
        if(id.startsWith("pet:")){String[] parts=id.split(":");item(g,"prisonrankup:pet_charm",br.com.prisonrankup.collection.PetCatalog.model(parts[1],Integer.parseInt(parts[2])),x,y,scale);return;}
        if(id.startsWith("spawner:")){item(g,"minecraft:spawner",-1,x,y,scale);item(g,"minecraft:"+id.substring(8)+"_spawn_egg",-1,x+(int)(8*scale),y+(int)(8*scale),scale*.55F);return;}
        try{var stack=new ItemStack(BuiltInRegistries.ITEM.getValue(br.com.prisonrankup.compat.Ids.of(id)));if(model>=0)br.com.prisonrankup.compat.ItemData.mutable(stack).putInt("CustomModelData",model);
            g.pose().pushMatrix();g.pose().translate(x,y);g.pose().scale(scale,scale);g.item(stack,0,0);g.pose().popMatrix();
        }catch(IllegalArgumentException ignored){}
    }
    public static void icon(GuiGraphicsExtractor g,String id,int x,int y) {
        g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED,br.com.prisonrankup.compat.Ids.of("prisonrankup","textures/gui/"+id+".png"),x,y,0,0,12,12,12,12);
    }
    public static int rarity(String name) {return switch(name.toLowerCase(java.util.Locale.ROOT)){case "rare"->0xFF75BCED;case "epic"->0xFFCE8AE5;case "legendary"->GOLD;case "mythic"->0xFFF282A0;case "divine","prestige"->0xFF7AEDD1;default->0xFFD2C8B1;};}
}
