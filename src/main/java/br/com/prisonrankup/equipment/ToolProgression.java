package br.com.prisonrankup.equipment;
import br.com.prisonrankup.core.*;

public final class ToolProgression {
    public static final String[] THEMES={"Copper","Iron","Gold","Lapis Lazuli","Redstone","Prismarine","Diamond","Emerald","Obsidian","Quartz","Netherite","Ice","End","Chaos","Abyss","Dragon","Rainbow","Void"};
    public static final int[] LEGACY={0,1,3,4,6,8,10,13,16,17};
    public static void migrate(PlayerProfile p){
        if(p.toolRevision>=8)return;
        if(p.pickaxeTier<0||p.pickaxeTier>9||p.hoeTier<0||p.hoeTier>9||p.swords.values().stream().anyMatch(s->s.tier<0||s.tier>9))throw new IllegalArgumentException("Invalid legacy equipment tier.");
        p.pickaxeTier=LEGACY[p.pickaxeTier];p.hoeTier=LEGACY[p.hoeTier];for(var s:p.swords.values())s.tier=LEGACY[s.tier];
        p.highestPickaxeLevel=Math.max(p.highestPickaxeLevel,Balance.pickaxeLevel(p));p.highestHoeLevel=Math.max(p.highestHoeLevel,EquipmentExperience.hoeLevel(p.hoeXp));
        if(p.hoePrestige>0)p.highestHoeLevel=100;
        if(p.pickaxePrestige>0)p.highestPickaxeLevel=Math.max(p.highestPickaxeLevel,30);
        p.toolRevision=8;
    }
}
