package br.com.prisonrankup.core;

import java.math.BigInteger;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** Exact integer formulas, shared by gameplay and the offline balance report. */
public final class Balance {
    public static final long MAX_AMOUNT = 9_000_000_000_000_000_000L;
    public static final int MAX_PRESTIGE = 1_000;
    public static final long[] CAPACITIES = {50, 100, 250, 500, 1_000, 5_000, 10_000, 50_000, 100_000, 1_000_000};
    private static final BigInteger MAX = BigInteger.valueOf(MAX_AMOUNT);
    private static volatile Config config = new Config();
    public record Enchant(String id, String name, int maxLevel, long baseCost, int requiredRank, int requiredPrestige) {}
    public static final Map<String, Enchant> ENCHANTS;
    static {
        Map<String, Enchant> enchants = new LinkedHashMap<>();
        register(enchants,"miner_wisdom","Miner's Wisdom",20,35,0,0);
        register(enchants,"vein_study","Vein Study",20,120,1,0);
        register(enchants, "efficiency", "Efficiency", 20, 20, 0, 0);
        register(enchants, "fortune", "Fortune", 100, 50, 0, 0);
        register(enchants, "token_finder", "Token Finder", 100, 100, 1, 0);
        register(enchants, "money_finder", "Money Finder", 100, 100, 1, 0);
        register(enchants, "gem_finder", "Gem Finder", 20, 1_000, 5, 0);
        register(enchants, "key_finder", "Key Finder", 20, 500, 3, 0);
        register(enchants, "explosive", "Explosive", 10, 250, 1, 0);
        register(enchants, "jackhammer", "Jackhammer", 10, 1_000, 4, 0);
        register(enchants, "meteor", "Meteor", 10, 3_000, 7, 0);
        register(enchants, "laser", "Laser", 10, 5_000, 10, 0);
        register(enchants, "zeus", "Zeus", 10, 10_000, 13, 0);
        register(enchants, "slicer", "Slicer", 10, 15_000, 16, 0);
        register(enchants, "nuke", "Nuclear", 10, 25_000, 16, 1);
        register(enchants,"layer_breaker","Layer Breaker",10,1500,3,0);
        register(enchants,"key_greed","Key Greed",20,750,5,0);
        register(enchants,"tokenator","Tokenator",20,1000,7,0);
        register(enchants,"lucky_miner","Lucky Miner",20,500,4,0);
        register(enchants,"dragon_burst","Dragon Burst",10,20000,14,0);
        register(enchants,"coin_storm","Coin Storm",20,2000,8,0);
        register(enchants,"ore_magnet","Ore Magnet",10,500,2,0);
        register(enchants,"auto_sell","Auto Sell",1,1000,3,0);
        ENCHANTS = Collections.unmodifiableMap(enchants);
    }
    private Balance() {}

    private static void register(Map<String, Enchant> map, String id, String name, int max, long cost, int rank, int prestige) {
        map.put(id, new Enchant(id, name, max, cost, rank, prestige));
    }

    /** Gson-friendly editable tables. install() validates and defensively copies them. */
    public static final class Config {
        public long[] rankCosts = new long[Ranks.LAST];
        public long[] mineValues = new long[Ranks.COUNT];
        public int economyRevision=9;
        public int spawnerPaybackSeconds=7200,spawnerPaybackStepSeconds=900,spawnerStackExponentPercent=65;
        public long[] backpackCosts = {500, 2_000, 8_000, 25_000, 100_000, 400_000, 1_500_000, 6_000_000, 25_000_000};
        public int prestigeCostPercent = 25;
        public int prestigeMoneyBonusPercent = 10;
        public int moneyUpgradeBonusPercent = 5;
        public long xpPerLevel = 100;
        public Config() {
            long[] weighted={20,65,125,246,427,686,1360,2850,4405,5275,6135,9000,12325,13600,16793,21550,28400,36300};
            long[] targets={250,500,800,1200,1800,2600,3600,5000,7000,9500,12500,16000,20000,25000,30000,36000,43000};
            for(int i=0;i<Ranks.COUNT;i++)mineValues[i]=weighted[i];
            for(int i=0;i<Ranks.LAST;i++)rankCosts[i]=((weighted[i]*targets[i]+50)/100)*100;

        }
        private Config(Config source) {
            economyRevision=source.economyRevision;
            spawnerPaybackSeconds=source.spawnerPaybackSeconds;spawnerPaybackStepSeconds=source.spawnerPaybackStepSeconds;spawnerStackExponentPercent=source.spawnerStackExponentPercent;
            rankCosts = source.rankCosts.clone();
            mineValues = source.mineValues.clone();
            backpackCosts = source.backpackCosts.clone();
            prestigeCostPercent = source.prestigeCostPercent;
            prestigeMoneyBonusPercent = source.prestigeMoneyBonusPercent;
            moneyUpgradeBonusPercent = source.moneyUpgradeBonusPercent;
            xpPerLevel = source.xpPerLevel;
        }
        public void validate() {
            if(spawnerPaybackSeconds<60||spawnerPaybackSeconds>86400||spawnerPaybackStepSeconds<0||spawnerPaybackStepSeconds>86400||spawnerStackExponentPercent<25||spawnerStackExponentPercent>100)throw new IllegalArgumentException("Invalid spawner production settings.");
            table(rankCosts, Ranks.LAST, "Rank prices");
            table(mineValues, Ranks.COUNT, "Mine values");
            table(backpackCosts, 9, "Backpack prices");
            if (prestigeCostPercent < 0 || prestigeCostPercent > 100 || prestigeMoneyBonusPercent < 0 || prestigeMoneyBonusPercent > 100 || moneyUpgradeBonusPercent < 0 || moneyUpgradeBonusPercent > 100)
                throw new IllegalArgumentException("Percentage bonuses must be between 0 and 100.");
            if (xpPerLevel < 1 || xpPerLevel > 1_000_000) throw new IllegalArgumentException("XP per level must be between 1 and 1,000,000.");
            for (long cost : rankCosts) scaled(cost, 100L + (long) MAX_PRESTIGE * prestigeCostPercent, 100);
            for (long value : mineValues) scaled(value, 10_000, 100);
        }
        private static void table(long[] values, int count, String label) {
            if (values == null || values.length != count) throw new IllegalArgumentException(label + " requires " + count + " values.");
            long previous = 0;
            for (long value : values) {
                requireAmount(value, label);
                if (value <= 0 || value < previous) throw new IllegalArgumentException(label + " must contain increasing positive values.");
                previous = value;
            }
        }
    }

    public static synchronized void install(Config candidate) {
        if (candidate == null) throw new IllegalArgumentException("Balance configuration missing.");
        candidate.validate();
        config = new Config(candidate);
    }
    public static Config configuration() { return new Config(config); }
    public static long spawnerPaybackSeconds(int index) { return config.spawnerPaybackSeconds+(long)index*config.spawnerPaybackStepSeconds; }
    public static double spawnerStackExponent() { return config.spawnerStackExponentPercent/100D; }
    public static String rankName(int rank) { requireRank(rank); return Character.toString((char) ('A' + rank)); }
    public static long rankCost(int currentRank, int prestige) {
        requireRank(currentRank);
        if (prestige < 0 || prestige > MAX_PRESTIGE) throw new IllegalArgumentException("Prestige is outside the allowed range.");
        if (currentRank == Ranks.LAST) return 0;
        Config settings = config;
        return scaled(settings.rankCosts[currentRank], 100L + Math.min(prestige,3)*Math.min(10,settings.prestigeCostPercent) + (long)Math.max(0,prestige-3)*settings.prestigeCostPercent, 100);
    }
    public static long mineValue(int rank) { requireRank(rank); return config.mineValues[rank]; }
    public static long capacity(PlayerProfile p) {
        if (p.backpackTier < 0 || p.backpackTier >= CAPACITIES.length) throw new IllegalArgumentException("Invalid Backpack Level.");
        int bonus = p.upgrades.getOrDefault("backpack", 0);
        if (bonus < 0 || bonus > 20) throw new IllegalArgumentException("Invalid permanent Backpack upgrade.");
        return scaled(CAPACITIES[p.backpackTier], 100L + bonus * 5L + br.com.prisonrankup.collection.CollectionRules.bonus(p,"backpack"), 100);
    }
    public static long usedCapacity(PlayerProfile p) {
        if (p.backpack == null) throw new IllegalArgumentException("Backpack missing.");
        long count = 0;
        for (var entry : p.backpack.entrySet()) {
            storedUnitValue(entry.getKey());
            Long value = entry.getValue();
            if (value == null || value <= 0) throw new IllegalArgumentException("Invalid Backpack quantity.");
            count = add(count, value, "Backpack contents");
        }
        return count;
    }
    public static long storedUnitValue(String key) {
        if (key == null) throw new IllegalArgumentException("Invalid Backpack resource.");
        int separator = key.lastIndexOf('/');
        if (separator < 1 || separator == key.length() - 1) throw new IllegalArgumentException("Missing Backpack price: " + key);
        try {
            long price = Long.parseLong(key.substring(separator + 1));
            requireAmount(price, "Backpack price");
            if (price == 0) throw new IllegalArgumentException("Backpack price must be positive.");
            return price;
        } catch (NumberFormatException e) { throw new IllegalArgumentException("Invalid Backpack price: " + key, e); }
    }
    public static int pickaxeLevel(PlayerProfile p) {
        requireAmount(p.pickaxeXp, "Pickaxe XP");
        return br.com.prisonrankup.equipment.EquipmentExperience.level(p.pickaxeXp,false);
    }
    public static long backpackUpgradeCost(PlayerProfile p) {
        if (p.backpackTier < 0 || p.backpackTier >= CAPACITIES.length) throw new IllegalArgumentException("Invalid Backpack Level.");
        return p.backpackTier == CAPACITIES.length - 1 ? 0 : config.backpackCosts[p.backpackTier];
    }
    public static long enchantCost(String id, int currentLevel) {
        Enchant enchant = ENCHANTS.get(id);
        if (enchant == null) throw new IllegalArgumentException("Unknown enchantment: " + id);
        if (currentLevel < 0 || currentLevel >= enchant.maxLevel()) throw new IllegalArgumentException("Enchantment at maximum or invalid level.");
        return multiply(enchant.baseCost(), (long) (currentLevel + 1) * (currentLevel + 1), "Enchantment cost");
    }
    /** All money bonuses add before applying one multiplier; total capped at 100x. */
    public static long moneyBonusPercent(PlayerProfile p) {
        return Math.min(9900,br.com.prisonrankup.collection.CollectionRules.bonus(p,"money")+(long)p.prestige*config.prestigeMoneyBonusPercent+(long)p.upgrades.getOrDefault("money",0)*config.moneyUpgradeBonusPercent);
    }
    public static long earningsValue(PlayerProfile p,long baseValue){return scaled(baseValue,100+moneyBonusPercent(p),100);}
    public static long collectedValue(PlayerProfile p, long baseValue) {
        requireAmount(baseValue, "Block value");
        if (baseValue == 0) throw new IllegalArgumentException("Block value must be positive.");
        int moneyUpgrade = p.upgrades.getOrDefault("money", 0);
        if (moneyUpgrade < 0 || moneyUpgrade > 20) throw new IllegalArgumentException("Invalid permanent Money upgrade.");
        Config settings = config;
        long percent = 100L + br.com.prisonrankup.collection.CollectionRules.bonus(p,"money") + (long) p.prestige * settings.prestigeMoneyBonusPercent + (long) moneyUpgrade * settings.moneyUpgradeBonusPercent
                + p.enchants.getOrDefault("money_finder", 0) * 5L+p.pickaxePrestige*10L;
        return scaled(baseValue, Math.min(10_000, percent), 100);
    }
    public static long add(long a, long b, String label) {
        requireAmount(a, label); requireAmount(b, label);
        if (a > MAX_AMOUNT - b) throw new IllegalArgumentException(label + " would exceed the numeric limit.");
        return a + b;
    }
    public static long multiply(long a, long b, String label) {
        requireAmount(a, label); requireAmount(b, label);
        if (b != 0 && a > MAX_AMOUNT / b) throw new IllegalArgumentException(label + " would exceed the numeric limit.");
        return a * b;
    }
    public static long scaled(long value, long numerator, long denominator) {
        requireAmount(value, "Valor");
        if (numerator < 0 || denominator <= 0) throw new IllegalArgumentException("Invalid multiplier.");
        BigInteger result = BigInteger.valueOf(value).multiply(BigInteger.valueOf(numerator)).divide(BigInteger.valueOf(denominator));
        if (result.compareTo(MAX) > 0) throw new IllegalArgumentException("The result would exceed the numeric limit.");
        return result.longValueExact();
    }
    public static void requireAmount(long amount, String label) {
        if (amount < 0 || amount > MAX_AMOUNT) throw new IllegalArgumentException(label + " is outside the allowed range.");
    }
    public static void requireRank(int rank) {
        if (rank < 0 || rank > Ranks.LAST) throw new IllegalArgumentException("Rank must be between A and R.");
    }
    private static long[] progression(int count, long first, int numerator, int denominator) {
        long[] values = new long[count]; values[0] = first;
        for (int i = 1; i < count; i++) values[i] = scaled(values[i - 1], numerator, denominator);
        return values;
    }
}
