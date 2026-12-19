package br.com.prisonrankup.collection;

import br.com.prisonrankup.core.Balance;

public final class CrateConfig {
    public long[] keyPrices={1000,10_000,100_000,1_000_000,10_000_000,50_000_000};
    public int[] ranks={0,3,7,12,16,17};
    public int[] weights={45,30,10,10,4,1};
    public String[] rewards={"money","tokens","gems","pet","ticket","cosmetic"};
    public void validate() {
        if(keyPrices==null||keyPrices.length!=6||ranks==null||ranks.length!=6||weights==null||weights.length!=6||rewards==null||rewards.length!=6)
            throw new IllegalArgumentException("Crates: all legacy tables require 6 entries.");
        int total=0;
        for(int i=0;i<6;i++) {
            Balance.requireAmount(keyPrices[i],"Key price"); if(keyPrices[i]<100) throw new IllegalArgumentException("Crates: minimum price is 100.");
            Balance.requireRank(ranks[i]);
            if(weights[i]<1||weights[i]>10000) throw new IllegalArgumentException("Crates: weights must be between 1 and 10000."); total+=weights[i];
            if(!java.util.List.of("money","tokens","gems","pet","ticket","cosmetic").contains(rewards[i])) throw new IllegalArgumentException("Invalid crate reward type.");
        }
        if(total<=0) throw new IllegalArgumentException("Crates have no rewards.");
    }
}
