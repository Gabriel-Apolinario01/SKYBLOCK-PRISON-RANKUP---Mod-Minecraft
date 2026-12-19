package br.com.prisonrankup.equipment;

import br.com.prisonrankup.core.*;
import java.util.*;

public final class EquipmentRules {
    public record Tier(String id,String name,int rank,int prestige,long money,long tokens,long gems,long xp,int essence,float speed) {}
    public static final List<Tier> PICKAXES;
    static {
        var tiers=new ArrayList<Tier>();long[] xp={0,50,150,300,600,1000,1500,2200,3000,4500,6500,9000,12000,16000,21000,28000,37000,50000};var costs=new Balance.Config().rankCosts;
        for(int i=0;i<18;i++)tiers.add(new Tier(ToolProgression.THEMES[i].toLowerCase(java.util.Locale.ROOT).replace(' ','_'),ToolProgression.THEMES[i]+" Pickaxe",i,0,i==0?0:costs[i-1]/20,50L*i*i,Math.max(0,i-5),xp[i],Math.max(0,i-4),2+13F*i/17));
        PICKAXES=List.copyOf(tiers);
    }
    public static final String[] SWORDS={"rusty_sword","iron_sword","steel_sword","goblin_slayer","orc_slayer","demon_slayer","dragon_slayer","nether_slayer","void_slayer","god_slayer","netherite_sword","ice_sword","end_sword","chaos_sword","abyss_sword","dragon_sword","rainbow_sword","void_sword"};
    public static String swordName(int tier){return ToolProgression.THEMES[tier]+" Sword";}
    public static int slots(PlayerProfile p){return Math.min(Balance.ENCHANTS.size(),3+p.pickaxeTier+p.pickaxePrestige);}
    public static int swordLevel(SwordData sword){return EquipmentExperience.level(sword.xp,true);}
    public static void upgradePickaxe(PlayerProfile p) {
        if(p.pickaxeTier>=17)throw new IllegalArgumentException("Maximum tier reached.");
        var tier=PICKAXES.get(p.pickaxeTier+1);
        if(p.rank<tier.rank||p.prestige<tier.prestige||p.pickaxeXp<tier.xp||p.money<tier.money||p.tokens<tier.tokens||p.gems<tier.gems||p.bossEssence<tier.essence)
            throw new IllegalArgumentException("Requires "+requirements(tier));
        p.money-=tier.money;p.tokens-=tier.tokens;p.gems-=tier.gems;p.bossEssence-=tier.essence;p.pickaxeTier++;
    }
    public static String requirements(Tier t){return "Rank "+Balance.rankName(t.rank)+" / P"+t.prestige+", XP "+t.xp+", $"+t.money+", T"+t.tokens+", G"+t.gems+", essence "+t.essence;}
    public static void buyPickaxeLevel(PlayerProfile p) {
        int level=Balance.pickaxeLevel(p);if(level>=100)throw new IllegalArgumentException("Level training is capped at 100.");
        long price=100L*level*level,xp=EquipmentExperience.threshold(level+1,false);
        if(p.money<price||p.tokens<level*10L)throw new IllegalArgumentException("Requires $"+price+" and "+level*10L+" Tokens.");
        p.money-=price;p.tokens-=level*10L;p.pickaxeXp=xp;
    }
    public static void prestigePickaxe(PlayerProfile p) {
        if(p.pickaxeTier<10||Balance.pickaxeLevel(p)<30||p.gems<25||p.pickaxePrestige>=20)throw new IllegalArgumentException("Requires Netherite+, Lv30 and 25 Gems. Maximum P20.");
        QuestChains.rememberLevels(p);p.gems-=25;p.pickaxeXp=0;p.pickaxePrestige++;
    }
    public static long swordCost(int next){return new Balance.Config().rankCosts[next-1]/25;}
    public static void upgradeSword(PlayerProfile p,SwordData s) {
        if(s.tier>=17)throw new IllegalArgumentException("Maximum tier reached.");
        int n=s.tier+1;long money=swordCost(n),tokens=25L*n*n;int essence=Math.max(0,n-4);
        if(p.rank<n||p.money<money||p.tokens<tokens||s.xp<50L*n*n||p.bossEssence<essence||p.bossKills<Math.max(0,(n-2)/2))throw new IllegalArgumentException("Requires "+swordRequirements(n));
        p.money-=money;p.tokens-=tokens;p.bossEssence-=essence;s.tier=n;
    }
    public static String swordRequirements(int n){
        if(n<1||n>17)return "Maximum tier";
        return "Rank "+Balance.rankName(n)+" • XP "+50L*n*n+" • $"+swordCost(n)+" • T"+25L*n*n+" • Boss kills "+Math.max(0,(n-2)/2)+" • essence "+Math.max(0,n-4);
    }
    public static void trainSword(PlayerProfile p,SwordData s) {
        int lv=swordLevel(s);long money=100L*lv*lv;
        if(lv>=100||p.money<money||p.tokens<lv*10L)throw new IllegalArgumentException("Requires $"+money+" and T"+lv*10L+"; maximum Lv100.");
        p.money-=money;p.tokens-=lv*10L;s.xp=EquipmentExperience.threshold(lv+1,true);
    }
    public static void prestigeSword(PlayerProfile p,SwordData s) {
        if(s.tier<10||swordLevel(s)<20||p.gems<25||s.prestige>=20)throw new IllegalArgumentException("Requires Netherite+, Lv20 and 25 Gems. Maximum P20.");
        p.gems-=25;s.xp=0;s.prestige++;
    }
    public static int swordDamage(SwordData s){return 2+(s.tier*18+16)/17+swordLevel(s)/5+s.prestige;}
    public static String rarity(int tier){return tier<3?"Common":tier<6?"Rare":tier<9?"Epic":tier<12?"Legendary":tier<16?"Mythic":"Divine";}
    public static void gainSwordXp(PlayerProfile p,SwordData s,int amount){int fraction=s.xpFraction+amount*SwordEnchants.xpBonus(p,s);long next=Balance.add(s.xp,amount+fraction/100,"Sword XP");s.xp=next;s.xpFraction=fraction%100;}

}
