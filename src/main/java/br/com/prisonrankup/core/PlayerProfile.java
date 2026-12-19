package br.com.prisonrankup.core;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Save-owned player state. Mutate only on the authoritative server thread. */
public final class PlayerProfile {
    public int schemaVersion = 1;
    public long petShards;
    public int bossTrialTier;
    public Set<String> bossFirstClears=new LinkedHashSet<>();
    public int rebirths;
    public int highestPickaxeLevel=1,highestHoeLevel=1;
    public Map<Long,String> plantedCrops=new LinkedHashMap<>();
    public Map<Long,Long> cropNextGrowth=new java.util.HashMap<>();
    public boolean hoeReceived;
    public Map<String,Integer> cropGrowthLevels = new java.util.HashMap<>();
    public Map<String,Integer> hoeEnchants = new LinkedHashMap<>();
    public int hoeFortuneFraction,hoeTokenFraction;
    public boolean primaryPlotDeleted;
    public String hoeId = java.util.UUID.randomUUID().toString();
    public long hoeXp;
    public int hoeTier, hoePrestige, hoeXpFraction;
    public boolean autoReplant, hoeAutoSell, hoeAutoSellEnabled;
    public long money;
    public long tokens;
    public long gems;
    public int rank;
    public int rankRevision,legacyRank,legacyHighestRank;
    public int highestRank;
    public int prestige;
    public int backpackTier;
    public String pickaxeId = UUID.randomUUID().toString();
    public long pickaxeXp;
    public int pickaxeXpFraction,resourceFraction,tokenFraction;
    public long blocksMined;
    public long totalMoneyEarned;
    public long totalGemsEarned;
    public long bossKills;
    public long explosiveActivations;
    public long nukeActivations;
    public boolean initialized;
    public int plotId = -1;
    public Set<Integer> additionalPlots = new LinkedHashSet<>();
    /** rank:minecraft:block/unit-price -> quantity; price is fixed at collection. */
    public Map<String, Long> backpack = new LinkedHashMap<>();
    public Map<String, Integer> enchants = new LinkedHashMap<>();
    public Set<String> claimedQuests = new LinkedHashSet<>();
    public Map<String, Integer> keys = new LinkedHashMap<>();
    public Map<String, Integer> upgrades = new LinkedHashMap<>();
    public Map<String, Long> abilityCooldowns = new LinkedHashMap<>();
    public java.util.List<br.com.prisonrankup.collection.PetData> pets = new java.util.ArrayList<>();
    public Map<String,Integer> pendingItems = new LinkedHashMap<>();
    /** Full item NBT, including names, enchantments and identity; never flattened to a registry ID. */
    public java.util.List<String> pendingStacks = new java.util.ArrayList<>();
    public java.util.List<String> saleEscrow = new java.util.ArrayList<>();
    public Map<String,br.com.prisonrankup.collection.PhysicalKeys.Receipt> keyReceipts = new LinkedHashMap<>();
    public long crateUnlockTick;
    public String lastCrateReceipt="";
    public String mainSwordId="";
    public String mainSwordSerial=UUID.randomUUID().toString();
    public int equipmentRevision;
    public int toolRevision;
    public java.util.List<String> archivedEquipment = new java.util.ArrayList<>();
    public Set<String> cosmetics = new LinkedHashSet<>();
    public String activeCosmetic = "";
    public String lastLoot = "";
    public long cratesOpened;
    public int plotLevel=1;
    public Map<String,Integer> farmLevels=new LinkedHashMap<>();
    public Map<String,Integer> farmProgress=new LinkedHashMap<>();
    public Map<String,Long> farmStock=new LinkedHashMap<>();
    public Map<String,Integer> farmSeeds=new LinkedHashMap<>(),farmGrowthRemainder=new LinkedHashMap<>();
    public Set<String> farmPlanted=new LinkedHashSet<>();
    public Map<String,String> machineStates=new LinkedHashMap<>();
    public long manualFarmHarvests;
    public int farmEconomyRevision=1;
    public Map<String,Integer> machineLevels=new LinkedHashMap<>();
    public Set<String> machineEnabled=new LinkedHashSet<>();
    public boolean machinesPowered;
    public int machineClock=1180;
    public String machineStatus="Production pauses while your Plot is unloaded";
    public long farmHarvested;
    public int pickaxeWear;
    public int autoCursor;
    public Set<String> automations=new LinkedHashSet<>();
    public Set<String> enabledAutomation=new LinkedHashSet<>();
    public long petsObtained;
    public Set<String> explored=new LinkedHashSet<>();
    public int pickaxeTier;
    public int pickaxePrestige;
    public long bossEssence;
    public Map<String,br.com.prisonrankup.equipment.SwordData> swords=new LinkedHashMap<>();
    public String selectedSword="";
    public long swordKills;
    public long refundTokens;
    public long refundMoney;
    public Map<String,Integer> spawnerItems=new LinkedHashMap<>(),spawnerStacks=new LinkedHashMap<>(),spawnerLevels=new LinkedHashMap<>(),spawnerProgress=new LinkedHashMap<>();
    public Map<String,Long> spawnerStock=new LinkedHashMap<>();
    public long spawnerProduced;
    public Map<String,br.com.prisonrankup.spawner.SpawnerCatalog.Bundle> spawnerBundles=new LinkedHashMap<>();
    public Map<String,br.com.prisonrankup.spawner.SpawnerCatalog.Placed> placedSpawners=new LinkedHashMap<>();
    public Set<String> spawnerAutoSell=new LinkedHashSet<>();
    public Map<String,Long> storedSpawnerDrops=new LinkedHashMap<>();
    public int spawnerStorageRevision;
    public Map<String,ActiveContracts.Job> activeContracts=new LinkedHashMap<>();
    public Map<String,Integer> contractsCompleted=new LinkedHashMap<>();

    public PlayerProfile() {}

    /** Reject invalid state rather than turning a malformed save into currency. */
    public void validate() {
        ActiveContracts.validate(this);
        Balance.requireAmount(petShards,"Pet Shards");
        if(bossTrialTier<0||bossTrialTier>5||bossFirstClears==null||bossFirstClears.size()>11)throw new IllegalArgumentException("Invalid Boss progression.");
        bossFirstClears.forEach(br.com.prisonrankup.boss.BossCatalog::get);
        if(storedSpawnerDrops==null||storedSpawnerDrops.size()>20||spawnerStorageRevision<0||spawnerStorageRevision>1)throw new IllegalArgumentException("Invalid stored spawner drops.");
        storedSpawnerDrops.forEach((item,count)->{br.com.prisonrankup.spawner.SpawnerStorage.price(item);if(count==null)throw new IllegalArgumentException("Missing stored drop count.");Balance.requireAmount(count,"Stored spawner drops");});
        if(spawnerBundles==null||placedSpawners==null||spawnerAutoSell==null||spawnerBundles.size()>4096||placedSpawners.size()>128)throw new IllegalArgumentException("Invalid Spawner registry.");
        var spawnerPositions=new java.util.HashSet<Long>();
        spawnerBundles.forEach((id,b)->{UUID.fromString(id);b.validate();});
        placedSpawners.forEach((id,s)->{UUID.fromString(id);s.validate();if(!spawnerPositions.add(s.pos))throw new IllegalArgumentException("Duplicate placed Spawner.");});
        spawnerAutoSell.forEach(br.com.prisonrankup.spawner.SpawnerCatalog::get);
        if(hoeEnchants==null)hoeEnchants=new LinkedHashMap<>();
        for(var enchant:hoeEnchants.entrySet())if(enchant.getValue()<0||enchant.getValue()>br.com.prisonrankup.farm.HoeEnchants.get(enchant.getKey()).max())throw new IllegalArgumentException("Invalid Hoe enchantment.");
        if(hoeFortuneFraction<0||hoeFortuneFraction>=100||hoeTokenFraction<0||hoeTokenFraction>=100||hoeXpFraction<0||hoeXpFraction>=100)throw new IllegalArgumentException("Invalid Hoe reward remainder.");
        if(rebirths<0||rebirths>Rebirth.MAX||hoeTier<0||hoeTier>17||hoePrestige<0||hoePrestige>1000)throw new IllegalArgumentException("Invalid permanent progression.");
        Balance.requireAmount(hoeXp,"Hoe XP");
        if(plantedCrops==null||cropNextGrowth==null||plantedCrops.size()>100000||cropNextGrowth.size()>100000)throw new IllegalArgumentException("Invalid planted crop registry.");
        if(cropGrowthLevels==null)cropGrowthLevels=new java.util.HashMap<>();
        for(int level:cropGrowthLevels.values())if(level<1||level>50)throw new IllegalArgumentException("Invalid crop growth level.");
        if(saleEscrow==null||saleEscrow.size()>45||saleEscrow.stream().anyMatch(s->s==null||s.isBlank()))throw new IllegalArgumentException("Invalid sale escrow.");
        if(additionalPlots==null||additionalPlots.size()>(primaryPlotDeleted?8:7)||additionalPlots.contains(plotId)||additionalPlots.stream().anyMatch(id->id==null||id<0||id>200000))
            throw new IllegalArgumentException("Invalid additional Plot ownership.");
        if(pendingStacks==null||keyReceipts==null||mainSwordId==null||mainSwordSerial==null||archivedEquipment==null||lastCrateReceipt==null)
            throw new IllegalArgumentException("Persistent item data is missing.");
        if(pendingStacks.stream().anyMatch(s->s==null||s.isBlank())||archivedEquipment.stream().anyMatch(s->s==null||s.isBlank()))
            throw new IllegalArgumentException("Pending item or archived equipment is invalid.");
        UUID.fromString(mainSwordSerial);
        if(!mainSwordId.isEmpty()&&!swords.containsKey(mainSwordId))throw new IllegalArgumentException("Main sword progress is missing.");
        for(var e:keyReceipts.entrySet()){
            UUID.fromString(e.getKey());var receipt=e.getValue();
            if(receipt==null||!br.com.prisonrankup.collection.DeepCrates.IDS.contains(receipt.type)||receipt.remaining<1)
                throw new IllegalArgumentException("Invalid Key receipt.");
        }
        Balance.requireAmount(crateUnlockTick,"Crate cooldown");
        Balance.requireAmount(manualFarmHarvests,"Manual harvests");
        if(farmSeeds==null||farmPlanted==null||farmGrowthRemainder==null||machineStates==null)throw new IllegalArgumentException("Planting reserve missing.");
        for(var e:farmSeeds.entrySet()){br.com.prisonrankup.farm.CropEconomy.get(e.getKey());if(e.getValue()<0||e.getValue()>4096)throw new IllegalArgumentException("Invalid planting reserve.");}
        if(pickaxeXpFraction<0||pickaxeXpFraction>=100||resourceFraction<0||resourceFraction>=100||tokenFraction<0||tokenFraction>=100)throw new IllegalArgumentException("Invalid bonus fraction.");
        if(pickaxeTier<0||pickaxeTier>17||pickaxePrestige<0||pickaxePrestige>20||swords==null||swords.size()>128)throw new IllegalArgumentException("Invalid equipment.");
        Balance.requireAmount(bossEssence,"Boss essence");Balance.requireAmount(swordKills,"Battles");
        Balance.requireAmount(refundTokens,"Token refund");Balance.requireAmount(refundMoney,"Money refund");
        if(spawnerItems==null||spawnerStacks==null||spawnerLevels==null||spawnerProgress==null||spawnerStock==null)throw new IllegalArgumentException("Spawner data missing.");
        validateLevels(spawnerItems,"Available spawners");
        for(var e:spawnerStacks.entrySet()){br.com.prisonrankup.spawner.SpawnerRules.type(e.getKey());if(e.getValue()<1||e.getValue()>100)throw new IllegalArgumentException("Invalid spawner stack.");}
        for(var e:spawnerLevels.entrySet())if(e.getValue()<1||e.getValue()>10)throw new IllegalArgumentException("Invalid Spawner Level.");
        for(var e:spawnerProgress.entrySet())if(e.getValue()<0||e.getValue()>=1200)throw new IllegalArgumentException("Invalid spawner cycle.");
        for(var e:spawnerStock.entrySet()){br.com.prisonrankup.spawner.SpawnerRules.type(e.getKey());Balance.requireAmount(e.getValue(),"Spawner drops");}
        Balance.requireAmount(spawnerProduced,"Spawner production");
        for(var e:swords.entrySet()){if(e.getValue()==null||!e.getKey().equals(e.getValue().id))throw new IllegalArgumentException("Invalid sword identity.");e.getValue().validate();}
        if (schemaVersion != 1) throw new IllegalArgumentException("Unsupported profile version: " + schemaVersion);
        Balance.requireAmount(money, "Money");
        Balance.requireAmount(tokens, "Tokens");
        Balance.requireAmount(gems, "Gems");
        Balance.requireAmount(pickaxeXp, "Pickaxe XP");
        Balance.requireAmount(blocksMined, "Blocks mined");
        Balance.requireAmount(totalMoneyEarned, "Lifetime Money earned");
        Balance.requireAmount(totalGemsEarned, "Lifetime Gems earned");
        Balance.requireAmount(bossKills, "Bosses defeated");
        Balance.requireAmount(explosiveActivations, "Explosive");
        Balance.requireAmount(nukeActivations, "Nuke");
        Balance.requireRank(rank);
        Balance.requireRank(highestRank);
        if (prestige < 0 || prestige > Balance.MAX_PRESTIGE) throw new IllegalArgumentException("Prestige is outside the allowed range.");
        if (backpackTier < 0 || backpackTier >= Balance.CAPACITIES.length) throw new IllegalArgumentException("Invalid Backpack Level.");
        if (pickaxeId == null) throw new IllegalArgumentException("Pickaxe identity missing.");
        try { UUID.fromString(pickaxeId); }
        catch (IllegalArgumentException e) { throw new IllegalArgumentException("Invalid pickaxe identity.", e); }
        if (backpack == null || enchants == null || claimedQuests == null || keys == null || upgrades == null)
            throw new IllegalArgumentException("Required profile collections are missing.");
        if(pets==null||pendingItems==null||cosmetics==null||abilityCooldowns==null||farmLevels==null||farmProgress==null||farmStock==null||machineLevels==null||machineEnabled==null||automations==null||enabledAutomation==null||explored==null)
            throw new IllegalArgumentException("Module collections are missing from this profile.");
        if(pets.size()>256||plotLevel<1||plotLevel>6||machineClock<0||machineClock>=1200)throw new IllegalArgumentException("Invalid collection or Plot limit.");
        if(pickaxeWear<0||pickaxeWear>1000||autoCursor<0||autoCursor>=100000||highestRank<rank||plotId< -1)
            throw new IllegalArgumentException("Invalid progression or automation state.");
        var automationIds=br.com.prisonrankup.game.AutomationService.UPGRADES.stream().map(br.com.prisonrankup.game.AutomationService.Upgrade::id).toList();
        if(!automationIds.containsAll(automations)||!automations.containsAll(enabledAutomation))throw new IllegalArgumentException("Unknown or unowned automation.");
        Balance.requireAmount(petsObtained,"Pets obtained");
        if(activeCosmetic==null||!activeCosmetic.isEmpty()&&!cosmetics.contains(activeCosmetic)||cosmetics.stream().anyMatch(id->id==null||!br.com.prisonrankup.collection.Cosmetics.valid(id)))throw new IllegalArgumentException("Invalid cosmetic.");
        if(explored.stream().anyMatch(id->id==null||!id.matches("hub|plot|arena|farm|mine_([0-9]|1[0-9]|2[0-5])")))throw new IllegalArgumentException("Invalid explored area.");
        for(var entry:abilityCooldowns.entrySet()) {if(!Balance.ENCHANTS.containsKey(entry.getKey()))throw new IllegalArgumentException("Unknown cooldown.");Balance.requireAmount(entry.getValue(),"Cooldown");}
        for(var entry:farmProgress.entrySet())if(!farmLevels.containsKey(entry.getKey())||entry.getValue()==null||entry.getValue()<0||entry.getValue()>1200)throw new IllegalArgumentException("Invalid farm progress.");
        if(!farmLevels.keySet().containsAll(farmPlanted)||!farmLevels.keySet().containsAll(farmSeeds.keySet()))throw new IllegalArgumentException("Planting reserve or crop without a farm.");
        for(var entry:farmGrowthRemainder.entrySet())if(!farmLevels.containsKey(entry.getKey())||entry.getValue()==null||entry.getValue()<0||entry.getValue()>=br.com.prisonrankup.farm.CropEconomy.get(entry.getKey()).seconds()*100)throw new IllegalArgumentException("Invalid growth cycle.");
        if(!machineLevels.keySet().containsAll(machineStates.keySet())||machineStates.values().stream().anyMatch(v->v==null||v.length()>256))throw new IllegalArgumentException("Invalid machine state.");
        Set<String> petIds=new LinkedHashSet<>();
        for(var pet:pets) {
            if(pet==null||pet.id==null||!petIds.add(pet.id)||!br.com.prisonrankup.collection.CollectionRules.KINDS.containsKey(pet.kind)||pet.rarity<0||pet.rarity>5||pet.xp<0||pet.xp>49_500)
                throw new IllegalArgumentException("Invalid pet data or duplicate identity.");
        }
        if(pets.stream().filter(p->p.equipped).count()>br.com.prisonrankup.collection.CollectionRules.slots(this))throw new IllegalArgumentException("Equipped pets exceed the available slots.");
        validateLevels(pendingItems,"Pending delivery");
        for(var entry:farmLevels.entrySet()) {br.com.prisonrankup.farm.FarmRules.farm(entry.getKey());if(entry.getValue()<1||entry.getValue()>20)throw new IllegalArgumentException("Invalid Farm Level.");}
        for(var entry:farmStock.entrySet()) {br.com.prisonrankup.farm.FarmRules.farm(entry.getKey());Balance.requireAmount(entry.getValue(),"Farm stock");}
        for(var entry:machineLevels.entrySet())if(!br.com.prisonrankup.farm.FarmRules.MACHINES.contains(entry.getKey())||entry.getValue()<1||entry.getValue()>5)throw new IllegalArgumentException("Invalid machine.");
        if(!machineLevels.keySet().containsAll(machineEnabled))throw new IllegalArgumentException("Active machine is not owned.");
        Balance.requireAmount(cratesOpened,"Crates");Balance.requireAmount(farmHarvested,"Lifetime harvest");
        validateLevels(keys, "Keys");
        validateLevels(upgrades, "Upgrades");
        validateLevels(enchants, "Enchants");
        for (var entry : enchants.entrySet()) {
            var enchant = Balance.ENCHANTS.get(entry.getKey());
            if (enchant == null || entry.getValue() > enchant.maxLevel())
                throw new IllegalArgumentException("Unknown enchantment or level above maximum: " + entry.getKey());
        }
        for (String id : claimedQuests) if (id == null || id.isBlank())
            throw new IllegalArgumentException("Invalid Quest ID.");
        Balance.usedCapacity(this);
    }

    private static void validateLevels(Map<String, Integer> values, String name) {
        for (var entry : values.entrySet()) {
            if (entry.getKey() == null || entry.getKey().isBlank() || entry.getValue() == null || entry.getValue() < 0)
                throw new IllegalArgumentException(name + ": invalid entry.");
        }
    }
}
