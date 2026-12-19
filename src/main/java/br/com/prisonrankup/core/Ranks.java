package br.com.prisonrankup.core;

/** The 0.6 world ends at R. Archived S–Z progress is retained for recovery. */
public final class Ranks {
    public static final int COUNT=18, LAST=17;
    private Ranks() {}
    public static void migrate(PlayerProfile profile){
        if(profile.rankRevision>=6)return;
        if(profile.rank<0||profile.rank>25||profile.highestRank<profile.rank||profile.highestRank>25)throw new IllegalArgumentException("Invalid legacy rank progress.");
        profile.legacyRank=profile.rank;profile.legacyHighestRank=profile.highestRank;
        profile.rank=Math.min(LAST,profile.rank);profile.highestRank=Math.min(LAST,profile.highestRank);profile.rankRevision=6;
    }
}
