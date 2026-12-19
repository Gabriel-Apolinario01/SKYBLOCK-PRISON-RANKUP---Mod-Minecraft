package br.com.prisonrankup.core;

import java.util.List;

/** Lifetime achievements do not become impossible after spending or Prestige. */
public final class Quests {
    public record Quest(String id, String name, String description, long target, long money, long tokens, long gems) {}
    public static final List<Quest> ALL = List.of(
        new Quest("harvest_1","Green Beginnings","Harvest your first mature farm product.",1,100,25,0),
        new Quest("harvest_50k","Master Farmer","Harvest 50,000 mature farm products.",50000,100000,15000,10),
        new Quest("hoe_10","Field Hand","Reach Hoe Level 10.",10,2000,500,1),
        new Quest("hoe_50","Harvest Champion","Reach Hoe Level 50.",50,10000,2000,3),
        new Quest("hoe_100","Harvest Legend","Reach Hoe Level 100.",100,25000,5000,5),
        new Quest("hoe_prestige","Evergreen","Prestige your Hoe once.",1,5000,2000,3),
        new Quest("growth_10","Growing Strong","Upgrade one crop to Growth Level 10.",10,1000,250,1),
        new Quest("growth_50","Perfect Garden","Upgrade one crop to Growth Level 50.",50,10000,2500,5),
        new Quest("rebirth_10","Ten New Beginnings","Complete ten Rebirths.",10,2500,5000,5),
        new Quest("boss_50","Arena Champion","Defeat fifty Bosses.",50,40000,6000,10),
        new Quest("crates_100","Vault Explorer","Open 100 crates.",100,15000,3000,5),
        new Quest("traits_5","Collector's Spirit","Collect five different Traits.",5,5000,1000,3),
        new Quest("mining_5k","Stoneworker","Mine 5,000 natural mine blocks.",5000,8000,1500,2),
new Quest("mining_25k","Deep Excavator","Mine 25,000 natural mine blocks.",25000,30000,5000,5),
new Quest("mining_100k","Master Excavator","Mine 100,000 natural mine blocks.",100000,100000,15000,10),
new Quest("harvest_100","First Harvest","Harvest 100 mature crops.",100,1000,100,1),
new Quest("harvest_10k","Harvest Master","Harvest 10,000 mature crops.",10000,50000,5000,10),
new Quest("rebirth_1","Fresh Start","Complete one Rebirth.",1,250,500,2),
new Quest("rebirth_5","Born Again","Complete five Rebirths.",5,1000,2000,5),
new Quest("rank_r","Rank R","Reach Rank R.",17,30000,5000,10),
new Quest("boss_10","Arena Veteran","Defeat ten Bosses.",10,20000,3000,5),
new Quest("crates_25","Treasure Seeker","Open 25 crates.",25,5000,1000,5),
        new Quest("first_block", "First Block", "Mine your first natural mine block.", 1, 100, 20, 0),
        new Quest("first_miner", "First Miner", "Mine 500 blocks in total.", 500, 1_000, 100, 1),
        new Quest("millionaire", "Millionaire", "Earn $1,000,000 in total. Spending does not reset progress.", 1_000_000, 10_000, 1_000, 3),
        new Quest("ranker", "Rising Star", "Reach Rank F in any Prestige.", 5, 5_000, 500, 2),
        new Quest("explosive", "Explosive Expert", "Trigger Explosive 100 times.", 100, 10_000, 2_000, 3),
        new Quest("prestige_1", "Prestige I", "Complete your first Prestige.", 1, 1_000, 1_000, 5),
        new Quest("boss_hunter", "Boss Hunter", "Defeat a ticket Boss.", 1, 2_000, 250, 2),
        new Quest("gem_hunter", "Gem Finder", "Earn 25 Gems in total.", 25, 5_000, 500, 5),
        new Quest("nuclear", "Nuclear", "Trigger Nuke 10 times.", 10, 50_000, 10_000, 10),
        new Quest("prison_legend", "Sky Prison Legend", "Complete 10 Prestiges.", 10, 100_000, 10_000, 50),
        new Quest("pet_collector", "Pet Collector", "Obtain 15 pets in total, including Fusion.",15,5_000,1_000,5),
        new Quest("farmer", "Plot Grower", "Harvest 1,000 farm products.",1_000,5_000,500,2),
        new Quest("pickaxe_master", "Pickaxe Master", "Reach Pickaxe Level 10.",10,10_000,1_000,3),
        new Quest("explorer", "Explorer", "Visit the Hub, a Mine, your Plot, a Farm and the Boss Arena.",5,1_000,100,1)
    );
    private Quests() {}
    public static Quest get(String id) {
        return ALL.stream().filter(q -> q.id().equals(id)).findFirst().orElseThrow(() -> new IllegalArgumentException("Unknown Quest: " + id));
    }
    public static long progress(PlayerProfile p, String id) {
        get(id);
        return switch (id) {
            case "mining_5k", "mining_25k", "mining_100k", "first_block", "first_miner" -> p.blocksMined;
            case "millionaire" -> p.totalMoneyEarned;
            case "rank_r", "ranker" -> Math.max(p.highestRank, p.rank);
            case "explosive" -> p.explosiveActivations;
            case "prestige_1", "prison_legend" -> p.prestige;
            case "boss_50", "boss_10", "boss_hunter" -> p.bossKills;
            case "gem_hunter" -> Math.max(p.totalGemsEarned, p.gems);
            case "rebirth_10", "rebirth_1", "rebirth_5" -> p.rebirths;
            case "crates_100", "crates_25" -> p.cratesOpened;
            case "nuclear" -> p.nukeActivations;
            case "pet_collector" -> p.petsObtained;
            case "harvest_1", "harvest_50k", "harvest_100", "harvest_10k", "farmer" -> p.farmHarvested;
            case "hoe_10", "hoe_50", "hoe_100" -> Math.max(p.highestHoeLevel,br.com.prisonrankup.equipment.HarvestHoe.level(p));
            case "hoe_prestige" -> p.hoePrestige;
            case "growth_10", "growth_50" -> p.cropGrowthLevels.values().stream().mapToInt(Integer::intValue).max().orElse(1);
            case "traits_5" -> p.cosmetics.size();
            case "pickaxe_master" -> Math.max(p.highestPickaxeLevel,Balance.pickaxeLevel(p));
            case "explorer" -> p.explored.stream().filter(s->!s.startsWith("mine_")).count()+(p.explored.stream().anyMatch(s->s.startsWith("mine_"))?1:0);
            default -> throw new IllegalArgumentException("Unknown Quest: " + id);
        };
    }
}
