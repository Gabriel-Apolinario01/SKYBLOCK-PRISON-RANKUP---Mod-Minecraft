package br.com.prisonrankup.core;

/** Rebirth only resets the spendable Money balance and current Rank. */
public final class Rebirth {
    public static final int MAX=1000;
    public static long cost(int completed){
        if(completed<0||completed>=MAX)throw new IllegalArgumentException("Rebirth limit reached.");
        if(completed==0)return 5000;if(completed==1)return 12000;
        long value=30000;
        for(int i=2;i<completed;i++){if(value>Balance.MAX_AMOUNT/5*2)return Balance.MAX_AMOUNT;value=(value/2)*5+(value%2)*5/2;}
        return value;
    }
    public static void apply(PlayerProfile p){p.validate();long price=cost(p.rebirths);if(p.money<price)throw new IllegalArgumentException("Rebirth requires $"+price+". Missing $"+(price-p.money)+".");p.rebirths++;p.rank=0;p.money=0;}
    public static int bonus(PlayerProfile p,String kind){return p.rebirths*(kind.equals("xp")?5:7);}
}
