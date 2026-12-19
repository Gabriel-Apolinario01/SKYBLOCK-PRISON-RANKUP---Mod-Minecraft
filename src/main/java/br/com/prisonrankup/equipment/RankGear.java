package br.com.prisonrankup.equipment;

import br.com.prisonrankup.core.*;
import java.util.*;

/** Paid, independently unlocked armor sets and bows for each of the eighteen ranks. */
public final class RankGear {
    public record Offer(int rank,long armorPrice,long bowPrice,int protection,int power,String material) {}
    public static final List<Offer> OFFERS;
    static {
        var offers=new ArrayList<Offer>();long armor=750,bow=400;
        for(int rank=0;rank<Ranks.COUNT;rank++){
            if(rank>0){armor=(armor*175/100+49)/50*50;bow=(bow*175/100+49)/50*50;}
            String material=rank<3?"leather":rank<6?"chainmail":rank<10?"iron":rank<15?"diamond":"netherite";
            int protection=rank<3?rank+1:rank<6?rank-2:rank<10?rank-5:rank<15?Math.min(4,rank-9):rank-13;
            offers.add(new Offer(rank,armor,bow,Math.min(4,protection),Math.min(5,1+rank/4),material));
        }
        OFFERS=List.copyOf(offers);
    }
    public static Offer get(int rank){Balance.requireRank(rank);return OFFERS.get(rank);}
    public static long price(int rank,boolean armor){var offer=get(rank);return armor?offer.armorPrice:offer.bowPrice;}
    public static boolean canBuy(PlayerProfile p,int rank,boolean armor){return p.rank>=rank&&p.money>=price(rank,armor);}
}
