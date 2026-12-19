package br.com.prisonrankup.core;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class EconomyTest {
    @AfterEach void resetBalance() { Balance.install(new Balance.Config()); }

    @Test void fullBackpackDoesNotConsumeBlockOrAwardXpTokens() {
        PlayerProfile p = new PlayerProfile();
        for (int i = 0; i < 50; i++) assertTrue(Economy.mine(p, 0, "minecraft:stone", 5));
        assertFalse(Economy.mine(p, 0, "minecraft:stone", 5));
        assertEquals(50, Balance.usedCapacity(p));
        assertEquals(50, p.blocksMined);
        assertEquals(50, p.pickaxeXp);
        assertEquals(50, p.tokens);
    }

    @Test void lockedMineCannotAwardAnything() {
        PlayerProfile p = new PlayerProfile();
        assertFalse(Economy.mine(p, 1, "minecraft:stone", 10));
        assertTrue(p.backpack.isEmpty());
        assertEquals(0, p.blocksMined);
        assertEquals(0, p.tokens);
    }

    @Test void pricesStayFixedAcrossMineRankAndMultiplierChanges() {
        PlayerProfile p = new PlayerProfile();
        assertTrue(Economy.mine(p, 0, "minecraft:stone", 5));
        p.rank = 1; p.highestRank = 1;
        p.enchants.put("money_finder", 20);
        assertTrue(Economy.mine(p, 1, "minecraft:stone", 10));
        p.prestige = 2;
        assertEquals(25, Economy.sell(p));
        assertEquals(25, p.money);
        assertEquals(25, p.totalMoneyEarned);
        assertEquals(0, Economy.sell(p));
        assertEquals(25, p.money);
    }

    @Test void sellOverflowPreservesEveryResource() {
        PlayerProfile p = new PlayerProfile();
        Economy.mine(p, 0, "minecraft:stone", 5);
        p.money = Balance.MAX_AMOUNT - 4;
        Map<String, Long> before = new LinkedHashMap<>(p.backpack);
        assertThrows(IllegalArgumentException.class, () -> Economy.sell(p));
        assertEquals(before, p.backpack);
        assertEquals(Balance.MAX_AMOUNT - 4, p.money);
        assertEquals(0, p.totalMoneyEarned);
    }

    @Test void lifetimeOverflowAlsoLeavesSaleUnchanged() {
        PlayerProfile p = new PlayerProfile();
        Economy.mine(p, 0, "minecraft:stone", 5);
        p.totalMoneyEarned = Balance.MAX_AMOUNT;
        assertThrows(IllegalArgumentException.class, () -> Economy.sell(p));
        assertEquals(0, p.money);
        assertEquals(1, Balance.usedCapacity(p));
    }

    @Test void mineOverflowDoesNotMutateBackpackOrOtherRewards() {
        PlayerProfile p = new PlayerProfile();
        p.tokens = Balance.MAX_AMOUNT;
        assertThrows(IllegalArgumentException.class, () -> Economy.mine(p, 0, "minecraft:stone", 5));
        assertTrue(p.backpack.isEmpty());
        assertEquals(0, p.blocksMined);
        assertEquals(0, p.pickaxeXp);
    }

    @Test void backpackValueOverflowRejectsAdditionalBlock() {
        PlayerProfile p = new PlayerProfile();
        p.backpack.put("0:minecraft:stone/" + Balance.MAX_AMOUNT, 1L);
        assertThrows(IllegalArgumentException.class, () -> Economy.mine(p, 0, "minecraft:stone", 5));
        assertEquals(1, Balance.usedCapacity(p));
        assertEquals(0, p.tokens);
    }

    @Test void exactRankBoundaryAndNoDoubleCharge() {
        PlayerProfile p = new PlayerProfile();
        p.money = Balance.rankCost(0, 0) - 1;
        assertFalse(Economy.rankUp(p));
        assertEquals(0, p.rank);
        p.money++;
        assertTrue(Economy.rankUp(p));
        assertEquals(1, p.rank);
        assertEquals(0, p.money);
        assertFalse(Economy.rankUp(p));
        assertEquals(1, p.highestRank);
    }

    @Test void rankUpMaxChargesExactlyAffordableRanksAndCapsAtR() {
        PlayerProfile p = new PlayerProfile();
        long total = 0;
        for (int i = 0; i < 17; i++) total += Balance.rankCost(i, 0);
        p.money = total + 17;
        p.farmHarvested=10000;p.cratesOpened=100;p.bossKills=100;p.petsObtained=100;p.swordKills=100;p.spawnerProduced=10000;p.pickaxeTier=7;p.claimedQuests.addAll(java.util.List.of("first_block","first_miner","millionaire","ranker","boss_hunter","gem_hunter"));
        assertEquals(17, Economy.rankUpMax(p));
        assertEquals(17, p.rank);
        assertEquals(17, p.money);
        assertEquals(0, Economy.rankUpMax(p));
        assertFalse(Economy.rankUp(p));
    }

    @Test void rankUpMaxStopsBeforeUnaffordableNextRank() {
        PlayerProfile p = new PlayerProfile();
        p.money = Balance.rankCost(0, 0) + Balance.rankCost(1, 0) - 1;
        assertEquals(1, Economy.rankUpMax(p));
        assertEquals(Balance.rankCost(1, 0) - 1, p.money);
    }

    @Test void prestigeResetsOnlyDocumentedFieldsAndCannotRepeat() {
        PlayerProfile p = new PlayerProfile();
        Economy.mine(p, 0, "minecraft:stone", 5);
        p.rank = 17; p.highestRank = 17; p.money = 1234; p.tokens = 50; p.gems = 7; p.backpackTier = 4;
        p.initialized = true; p.plotId = 3; p.bossKills = 2;
        p.enchants.put("fortune", 3); p.keys.put("common", 2);
        p.upgrades.put("money", 1); p.claimedQuests.add("first_block");
        String pickaxeId = p.pickaxeId;
        assertTrue(Economy.prestige(p));
        assertEquals(0, p.rank); assertEquals(0, p.money); assertTrue(p.backpack.isEmpty());
        assertEquals(1, p.prestige); assertEquals(17, p.gems); assertEquals(50, p.tokens);
        assertEquals(4, p.backpackTier); assertEquals(pickaxeId, p.pickaxeId); assertEquals(1, p.pickaxeXp);
        assertEquals(3, p.plotId); assertEquals(2, p.bossKills); assertTrue(p.initialized);
        assertEquals(3, p.enchants.get("fortune")); assertEquals(2, p.keys.get("common"));
        assertEquals(1, p.upgrades.get("money")); assertTrue(p.claimedQuests.contains("first_block"));
        assertFalse(Economy.prestige(p));
    }

    @Test void prestigeGemOverflowDoesNotResetAnything() {
        PlayerProfile p = new PlayerProfile();
        p.rank = 17; p.highestRank = 17; p.money = 999; p.gems = Balance.MAX_AMOUNT;
        assertThrows(IllegalArgumentException.class, () -> Economy.prestige(p));
        assertEquals(17, p.rank); assertEquals(999, p.money); assertEquals(0, p.prestige);
    }

    @Test void questRewardIsClaimedOnceAndKeepsHistoricalProgress() {
        PlayerProfile p = new PlayerProfile();
        assertFalse(Economy.claimQuest(p, "first_block"));
        Economy.mine(p, 0, "minecraft:stone", 5);
        assertTrue(Economy.claimQuest(p, "first_block"));
        assertEquals(100, p.money); assertEquals(21, p.tokens);
        assertFalse(Economy.claimQuest(p, "first_block"));
        assertEquals(100, p.money);
        p.highestRank = 5; p.rank = 0;
        assertTrue(Economy.claimQuest(p, "ranker"));
    }

    @Test void rewardOverflowDoesNotPartiallyClaimQuest() {
        PlayerProfile p = new PlayerProfile();
        p.blocksMined = 1; p.gems = Balance.MAX_AMOUNT; p.tokens = Balance.MAX_AMOUNT;
        assertThrows(IllegalArgumentException.class, () -> Economy.claimQuest(p, "first_block"));
        assertEquals(0, p.money);
        assertFalse(p.claimedQuests.contains("first_block"));
    }

    @Test void deterministicFinderRewardsUsePersistedCounter() {
        PlayerProfile p = new PlayerProfile();
        p.blocksMined = 499;
        p.enchants.put("key_finder", 20);
        p.blocksMined = 999;
        assertTrue(Economy.mine(p, 0, "minecraft:stone", 5));
        assertEquals(1, p.gems); assertEquals(1, p.totalGemsEarned); assertEquals(1, p.keys.get("common"));
        assertTrue(Economy.mine(p, 0, "minecraft:stone", 5));
        assertEquals(1, p.gems); assertEquals(1, p.keys.get("common"));
    }

    @Test void invalidStoredQuantityCannotCreateNegativeMoney() {
        PlayerProfile p = new PlayerProfile();
        p.backpack.put("0:minecraft:stone/5", -4L);
        assertThrows(IllegalArgumentException.class, () -> Economy.sell(p));
        assertEquals(0, p.money);
    }

    @Test void enchantRejectsUnknownUnavailableAndUnaffordablePurchases() {
        PlayerProfile p = new PlayerProfile();
        assertThrows(IllegalArgumentException.class, () -> Economy.upgradeEnchant(p, "unknown"));
        assertFalse(Economy.upgradeEnchant(p, "fortune"));
        p.tokens = 1_000;
        assertFalse(Economy.upgradeEnchant(p, "explosive"));
        assertEquals(1_000, p.tokens);
        assertTrue(Economy.upgradeEnchant(p, "fortune"));
        assertEquals(950, p.tokens);
        assertEquals(1, p.enchants.get("fortune"));
    }

    @Test void backpackUpgradePreservesContentsAndReachesDefinedMaximum() {
        PlayerProfile p = new PlayerProfile();
        Economy.mine(p, 0, "minecraft:stone", 5);
        p.money = Balance.MAX_AMOUNT;
        for (int i = 1; i < Balance.CAPACITIES.length; i++) {
            assertTrue(Economy.upgradeBackpack(p));
            assertEquals(Balance.CAPACITIES[i], Balance.capacity(p));
        }
        assertFalse(Economy.upgradeBackpack(p));
        assertEquals(1, Balance.usedCapacity(p));
    }

    @Test void pickaxeLevelHandlesExactThresholdsAndExtremeXp() {
        PlayerProfile p = new PlayerProfile();
        assertEquals(1, Balance.pickaxeLevel(p));
        p.pickaxeXp = 79; assertEquals(1, Balance.pickaxeLevel(p));
        p.pickaxeXp = 80; assertEquals(2, Balance.pickaxeLevel(p));
        p.pickaxeXp = 239; assertEquals(2, Balance.pickaxeLevel(p));
        p.pickaxeXp = 240; assertEquals(3, Balance.pickaxeLevel(p));
        var config = new Balance.Config(); config.xpPerLevel = 1; Balance.install(config);
        p.pickaxeXp = Balance.MAX_AMOUNT;
        assertEquals(10_000, Balance.pickaxeLevel(p));
    }

    @Test void configRejectsMissingOrOverflowingTablesAndDefensivelyCopies() {
        var broken = new Balance.Config(); broken.rankCosts = new long[24];
        assertThrows(IllegalArgumentException.class, () -> Balance.install(broken));
        assertEquals(5000, Balance.rankCost(0, 0));
        var huge = new Balance.Config(); huge.mineValues[17] = Balance.MAX_AMOUNT;
        assertThrows(IllegalArgumentException.class, () -> Balance.install(huge));
        var valid = new Balance.Config(); valid.rankCosts[0] = 1_001; Balance.install(valid);
        valid.rankCosts[0] = 2;
        assertEquals(1_001, Balance.rankCost(0, 0));
        Balance.configuration().rankCosts[0] = 3;
        assertEquals(1_001, Balance.rankCost(0, 0));
    }

    @Test void integerScalingAvoidsIntermediateOverflowAndFloorsOnce() {
        assertEquals(Balance.MAX_AMOUNT, Balance.scaled(Balance.MAX_AMOUNT, 100, 100));
        assertEquals(5, Balance.scaled(5, 110, 100));
        assertThrows(IllegalArgumentException.class, () -> Balance.scaled(Balance.MAX_AMOUNT, 101, 100));
    }

    @Test void allRanksHaveMonotonicCostsAndValues() {
        assertEquals("A", Balance.rankName(0)); assertEquals("R", Balance.rankName(17));
        for (int rank = 1; rank < 17; rank++) {
            assertTrue(Balance.rankCost(rank, 0) > Balance.rankCost(rank - 1, 0));
            assertTrue(Balance.mineValue(rank) > Balance.mineValue(rank - 1));
        }
        assertEquals(0, Balance.rankCost(17, 0));
    }
}
