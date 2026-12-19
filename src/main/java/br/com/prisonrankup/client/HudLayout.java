package br.com.prisonrankup.client;

/** Integer physical pixel scaling keeps the compact HUD independent of the menu GUI scale. */
public final class HudLayout {
    public static final int WIDTH=188,HEIGHT=96;
    public static int pixelScale(int framebufferWidth,int framebufferHeight,int preference){
        int fitting=Math.max(1,Math.min((framebufferWidth-12)/WIDTH,(framebufferHeight-12)/HEIGHT));
        int automatic=Math.max(1,Math.min(2,(int)Math.floor(Math.min(framebufferWidth*.30/WIDTH,framebufferHeight*.24/HEIGHT))));
        return Math.min(fitting,preference==0?automatic:Math.max(1,Math.min(3,preference)));
    }
}
