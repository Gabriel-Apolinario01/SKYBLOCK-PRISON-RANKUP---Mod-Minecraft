package br.com.prisonrankup.core;

/** Validate first, commit second. Call only on the authoritative server thread. */
public final class Economy {
    private Economy() {}

    /** A successful reservation authorizes removal of exactly one natural mine block. */
    public static boolean mine(PlayerProfile p, int mineRank, String blockId, long baseValue) {
        p.validate();
        Balance.requireRank(mineRank);
        if (blockId == null || !blockId.matches("[a-z0-9_.-]+:[a-z0-9_/.-]+")) throw new IllegalArgumentException("Invalid block ID.");
        long value = Balance.collectedValue(p, baseValue);
        if (mineRank > p.rank || Balance.usedCapacity(p) >= Balance.capacity(p)) return false;
        String key = mineRank + ":" + blockId + "/" + value;
        int resource=p.resourceFraction+2*p.enchants.getOrDefault("fortune",0)+br.com.prisonrankup.collection.CollectionRules.bonus(p,"fortune");
        long units=Math.min(1+resource/100,Balance.capacity(p)-Balance.usedCapacity(p));
        long quantity = Balance.add(p.backpack.getOrDefault(key, 0L), units, "Ore quantity");
        long blocks = Balance.add(p.blocksMined, 1, "Blocks mined");
        int fraction=p.pickaxeXpFraction+p.enchants.getOrDefault("miner_wisdom",0)+br.com.prisonrankup.collection.CollectionRules.bonus(p,"xp");
        int study=p.enchants.getOrDefault("vein_study",0);
        long hash=(blocks*0x9E3779B97F4A7C15L);hash=(hash^(hash>>>30))*0xBF58476D1CE4E5B9L;
        boolean extra=study>0&&Long.remainderUnsigned(hash^(hash>>>27),10000)<50+5*(study-1);
        long xp = Balance.add(p.pickaxeXp, 1+fraction/100+(extra?3:0), "Pickaxe XP");
        // Deterministic pity schedules survive reloads and guarantee the tutorial path.
        int petTokens=br.com.prisonrankup.collection.CollectionRules.bonus(p,"tokens");
        int tokenFraction=p.tokenFraction+petTokens+10*p.enchants.getOrDefault("token_finder",0)+10*p.enchants.getOrDefault("tokenator",0);
        long tokens = Balance.add(p.tokens,1+tokenFraction/100,"Tokens");
        int gemInterval = Math.max(100, 500 - p.enchants.getOrDefault("gem_finder", 0) * 20 - br.com.prisonrankup.collection.CollectionRules.bonus(p,"gems"));
        long gemReward = blocks % gemInterval == 0 ? 1 : 0;
        long gems = Balance.add(p.gems, gemReward, "Gems");
        long totalGems = Balance.add(p.totalGemsEarned, gemReward, "Lifetime Gems earned");
        int keyLevel = p.enchants.getOrDefault("key_finder", 0);
        boolean keyReward = blocks==100 || blocks % Math.max(100, 1_000 - keyLevel * 40-p.enchants.getOrDefault("key_greed",0)*10) == 0;
        int newKeyCount = p.keys.getOrDefault("common", 0);
        if (keyReward) {
            if (newKeyCount == Integer.MAX_VALUE) throw new IllegalArgumentException("Key limit reached.");
            newKeyCount++;
        }
        // Also reject a bag whose eventual exact total cannot be represented.
        Balance.add(saleValue(p), Balance.multiply(value,units,"Resources"), "Backpack sale value");
        p.backpack.put(key, quantity);
        p.blocksMined = blocks;
        p.pickaxeXp = xp;
        p.pickaxeXpFraction=fraction%100;p.resourceFraction=resource%100;p.tokenFraction=tokenFraction%100;
        p.tokens = tokens;
        p.gems = gems;
        p.totalGemsEarned = totalGems;
        if (keyReward) p.keys.put("common", newKeyCount);
        br.com.prisonrankup.collection.CollectionRules.earnedBlock(p);
        ActiveContracts.record(p,"mining",Balance.rankName(mineRank));
        return true;
    }

    public static long saleValue(PlayerProfile p) {
        long total = 0;
        for (var entry : p.backpack.entrySet()) {
            if (entry.getValue() == null || entry.getValue() <= 0) throw new IllegalArgumentException("Invalid Backpack quantity.");
            long line = Balance.multiply(Balance.storedUnitValue(entry.getKey()), entry.getValue(), "Ore value");
            total = Balance.add(total, line, "Backpack value");
        }
        return total;
    }

    public static long sell(PlayerProfile p) {
        p.validate();
        long sold = saleValue(p);
        long balance = Balance.add(p.money, sold, "Money");
        long lifetime = Balance.add(p.totalMoneyEarned, sold, "Lifetime Money earned");
        p.money = balance;
        p.totalMoneyEarned = lifetime;
        p.backpack.clear();
        return sold;
    }

    public static boolean rankUp(PlayerProfile p) {
        p.validate();
        if (p.rank==br.com.prisonrankup.core.Ranks.LAST) return false;
        long cost = Balance.rankCost(p.rank, p.prestige);
        if (p.money < cost||!RankRequirements.missing(p,p.rank+1).isEmpty()) return false;
        p.money -= cost;
        p.rank++;
        p.highestRank = Math.max(p.highestRank, p.rank);
        return true;
    }

    public static int rankUpMax(PlayerProfile p) {
        p.validate();
        int newRank = p.rank;
        long remaining = p.money;
        while (newRank<br.com.prisonrankup.core.Ranks.LAST) {
            long cost = Balance.rankCost(newRank, p.prestige);
            if (remaining < cost||!RankRequirements.missing(p,newRank+1).isEmpty()) break;
            remaining -= cost;
            newRank++;
        }
        int gained = newRank - p.rank;
        p.money = remaining;
        p.rank = newRank;
        p.highestRank = Math.max(p.highestRank, newRank);
        return gained;
    }

    public static boolean upgradeBackpack(PlayerProfile p) {
        p.validate();
        if (p.backpackTier == Balance.CAPACITIES.length - 1) return false;
        long cost = Balance.backpackUpgradeCost(p);
        if (p.money < cost) return false;
        p.money -= cost;
        p.backpackTier++;
        return true;
    }

    /** Caller must present the documented reset table and obtain player confirmation. */
    public static boolean prestige(PlayerProfile p) {
        p.validate();
        if (p.rank!=br.com.prisonrankup.core.Ranks.LAST || p.prestige >= Balance.MAX_PRESTIGE) return false;
        long gems = Balance.add(p.gems, 10, "Gems");
        long totalGems = Balance.add(p.totalGemsEarned, 10, "Lifetime Gems earned");
        p.highestRank = Math.max(p.highestRank, p.rank);
        p.prestige++;
        p.rank = 0;
        p.money = 0;
        p.backpack.clear();
        p.gems = gems;
        p.totalGemsEarned = totalGems;
        return true;
    }

    public static boolean upgradeEnchant(PlayerProfile p, String id) {
        p.validate();
        var enchant = Balance.ENCHANTS.get(id);
        if (enchant == null) throw new IllegalArgumentException("Unknown enchantment: " + id);
        int level = p.enchants.getOrDefault(id, 0);
        if(!EnchantRequirements.missing(p,id).isEmpty())return false;
        if(level==0&&p.enchants.values().stream().filter(n->n>0).count()>=br.com.prisonrankup.equipment.EquipmentRules.slots(p))return false;
        if (level >= enchant.maxLevel() || p.rank < enchant.requiredRank() || p.prestige < enchant.requiredPrestige()) return false;
        long cost = Balance.enchantCost(id, level);
        if (p.tokens < cost) return false;
        p.tokens -= cost;
        p.enchants.put(id, level + 1);
        return true;
    }

    public static boolean upgradePermanent(PlayerProfile p, String id) {
        p.validate();
        if (!id.equals("money") && !id.equals("backpack")) throw new IllegalArgumentException("Unknown permanent upgrade.");
        int level = p.upgrades.getOrDefault(id, 0);
        if (level >= 20) return false;
        long cost = 10L * (level + 1);
        if (p.gems < cost) return false;
        p.gems -= cost;
        p.upgrades.put(id, level + 1);
        return true;
    }

    /** Positive grants only. All balances and lifetime counters validate before any mutation. */
    public static void earnedReward(PlayerProfile p,long money,long tokens,long gems){
        int extra=Rebirth.bonus(p,"money")+br.com.prisonrankup.collection.CollectionRules.traitBonus(p,"money");
        reward(p,Balance.earningsValue(p,money),Balance.scaled(tokens,100L+extra,100),gems);
    }
    public static void reward(PlayerProfile p, long money, long tokens, long gems) {
        p.validate();
        long newMoney = Balance.add(p.money, money, "Money");
        long newTokens = Balance.add(p.tokens, tokens, "Tokens");
        long newGems = Balance.add(p.gems, gems, "Gems");
        long totalMoney = Balance.add(p.totalMoneyEarned, money, "Lifetime Money earned");
        long totalGems = Balance.add(p.totalGemsEarned, gems, "Lifetime Gems earned");
        p.money = newMoney; p.tokens = newTokens; p.gems = newGems;
        p.totalMoneyEarned = totalMoney; p.totalGemsEarned = totalGems;
    }

    public static boolean claimQuest(PlayerProfile p, String id) {
        p.validate();
        Quests.Quest quest = Quests.get(id);
        if (p.claimedQuests.contains(id) || Quests.progress(p, id) < quest.target()) return false;
        if(id.equals("first_miner")&&p.keys.getOrDefault("boss",0)==Integer.MAX_VALUE)throw new IllegalArgumentException("Boss Key limit reached.");
        earnedReward(p, quest.money(), quest.tokens(), quest.gems());
        if(id.equals("first_miner"))p.keys.put("boss",p.keys.getOrDefault("boss",0)+1);
        p.claimedQuests.add(id);
        return true;
    }
}
