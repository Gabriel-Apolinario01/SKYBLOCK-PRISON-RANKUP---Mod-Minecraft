package br.com.prisonrankup.boss;

import br.com.prisonrankup.core.*;
import br.com.prisonrankup.equipment.*;

/** Optional harder encounters; ordinary bosses retain their catalogue health and damage. */
public final class BossTrials {
    private BossTrials() {}
    public static int unlocked(PlayerProfile p){return p.bossKills<3?0:Math.min(5,1+p.prestige+(int)Math.min(4,p.bossKills/10));}
    public static float health(BossCatalog.Kind kind,int tier,SwordData sword){
        if(tier<0||tier>5)throw new IllegalArgumentException("Invalid Trial tier.");
        if(tier==0)return kind.health();
        float damage=sword==null?10:SwordEnchants.damage(sword);
        return Math.max(kind.health()*(1+tier*.5F),damage*(20+tier*8));
    }
    public static float hit(SwordData sword,float remaining){return Math.min(remaining,SwordEnchants.damage(sword));}
    public static long ticketPrice(BossCatalog.Kind kind){return Math.max(kind.money()*5,Balance.mineValue(kind.rank())*20);}
    public static int ticketTokens(BossCatalog.Kind kind){return 25+kind.rank()*25;}
    public static String extraKey(BossLedger.Encounter e){return e.trialTier>=4?"legendary":e.trialTier>0||BossCatalog.index(e.kind)>=6?"epic":"";}
}
