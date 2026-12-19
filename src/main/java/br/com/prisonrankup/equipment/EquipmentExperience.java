package br.com.prisonrankup.equipment;

import br.com.prisonrankup.core.Balance;

/** Cumulative XP, never a spendable currency. A tier purchase does not consume XP. */
public final class EquipmentExperience {
    public static int hoeLevel(long xp){return Math.min(100,1+(int)Math.sqrt(xp/20.0));}
    private static long cumulative(int n,boolean sword,long base) {
        return sword?base*n*n:base*n*(n+1L)/2;
    }
    public static long threshold(int level,boolean sword) {
        int n=Math.max(0,Math.min(10000,level)-1);
        long base=sword?50:Balance.configuration().xpPerLevel;
        long early=cumulative(Math.min(n,9),sword,base);
        long middle=cumulative(Math.min(n,19),sword,base)-early;
        long late=cumulative(n,sword,base)-early-middle;
        return (early*80+middle*90)/100+late;
    }
    public static int level(long xp,boolean sword) {
        Balance.requireAmount(xp,"Equipment XP");
        int lo=1,hi=sword?100:10000;
        while(lo<hi){int mid=(lo+hi+1)/2;if(threshold(mid,sword)<=xp)lo=mid;else hi=mid-1;}
        return lo;
    }
}
