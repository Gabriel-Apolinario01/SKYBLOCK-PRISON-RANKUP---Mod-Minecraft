package br.com.prisonrankup.core;

/** Additional plots never resize, reset or move an existing build. */
public final class PlotPurchases {
    public static final int MAX_PLOTS=8;
    public static long price(PlayerProfile p) {
        long value=25000;
        for(int i=0;i<Math.max(0,owned(p).size()-1);i++)value=Balance.multiply(value,4,"Plot price");
        return value;
    }
    public static int requiredRank(PlayerProfile p) { return Math.min(Ranks.LAST,3+Math.max(0,owned(p).size()-1)*2); }
    public static boolean owns(PlayerProfile p,int id) { return p.plotId==id&&!p.primaryPlotDeleted||p.additionalPlots.contains(id); }
    public static java.util.List<Integer> owned(PlayerProfile p) {
        var ids=new java.util.ArrayList<Integer>();if(!p.primaryPlotDeleted)ids.add(p.plotId);ids.addAll(p.additionalPlots);return java.util.List.copyOf(ids);
    }
    public static void validatePurchase(PlayerProfile p) {
        if(owned(p).size()>=MAX_PLOTS||p.rank<requiredRank(p)||p.money<price(p))
            throw new IllegalArgumentException("Requires Rank "+Balance.rankName(requiredRank(p))+" and $"+price(p)+". Maximum "+MAX_PLOTS+" Plots.");
    }
}
