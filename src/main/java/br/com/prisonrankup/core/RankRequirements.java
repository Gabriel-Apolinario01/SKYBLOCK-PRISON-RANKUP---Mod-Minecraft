package br.com.prisonrankup.core;
import java.util.*;
/** Non-consuming lifetime milestones prevent a mining-only route to Z. */
public final class RankRequirements {
    public static List<String> missing(PlayerProfile p,int next) {
        var r=new ArrayList<String>();
        if(next>=3&&p.farmHarvested<24L*(next-2))r.add("Harvest "+24L*(next-2)+" farm products ("+p.farmHarvested+")");
        if(next>=4&&p.cratesOpened<1+(next-4)/4)r.add("Open "+(1+(next-4)/4)+" crates ("+p.cratesOpened+")");
        if(next>=5&&p.bossKills<1+(next-5)/4)r.add("Defeat "+(1+(next-5)/4)+" bosses ("+p.bossKills+")");
        if(next>=6&&p.petsObtained<1+(next-6)/5)r.add("Obtain "+(1+(next-6)/5)+" pets ("+p.petsObtained+")");
        if(next>=7&&p.swordKills<1+(next-7)/3)r.add("Win "+(1+(next-7)/3)+" sword battles ("+p.swordKills+")");
        if(next>=8&&p.spawnerProduced<4L*(next-7))r.add("Produce "+4L*(next-7)+" spawner drops ("+p.spawnerProduced+")");
        if(next>=4&&p.pickaxeTier<Math.min(7,1+(next-4)/3))r.add("Pickaxe Tier "+Math.min(7,1+(next-4)/3));
        if(next>=3&&p.claimedQuests.size()<Math.min(6,1+(next-3)/4))r.add("Claim "+Math.min(6,1+(next-3)/4)+" quests");
        return r;
    }
}
