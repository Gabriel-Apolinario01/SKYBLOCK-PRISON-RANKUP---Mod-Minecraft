package br.com.prisonrankup.game;

import br.com.prisonrankup.boss.BossManager;
import br.com.prisonrankup.core.*;
import br.com.prisonrankup.data.PrisonData;
import br.com.prisonrankup.network.PrisonNetwork;
import br.com.prisonrankup.world.PrisonWorld;
import br.com.prisonrankup.collection.CollectionRules;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import java.util.*;

public final class GameActions {
    private static final Map<UUID,String> PET_RELEASES=new HashMap<>();
    private static final Map<UUID,Long> PET_RELEASE_EXPIRY=new HashMap<>();
    private static final Map<UUID, Long> LAST_ACTION = new HashMap<>();
    private static final Map<UUID,Long> RECOVERY_CONFIRMATIONS=new HashMap<>();
    private static final Map<UUID,PrestigeConfirmation> CONFIRMATIONS=new HashMap<>();
    public static void logout(ServerPlayer player) { PET_RELEASES.remove(player.getUUID());PET_RELEASE_EXPIRY.remove(player.getUUID()); MenuNavigation.clear(player.getUUID());EnchanterService.logout(player); LAST_ACTION.remove(player.getUUID()); CONFIRMATIONS.remove(player.getUUID()); RECOVERY_CONFIRMATIONS.remove(player.getUUID()); }
    public static void tell(ServerPlayer player, String message) { player.sendSystemMessage(Component.literal("[SKY PRISON] ").withStyle(net.minecraft.ChatFormatting.DARK_BLUE).append(Component.literal(message).withStyle(net.minecraft.ChatFormatting.GRAY))); }
    public static void execute(ServerPlayer player, String action, String argument) {
        if (!player.isAlive() || player.isSpectator()) return;
        long tick = player.level().getServer().overworld().getGameTime();
        if (tick - LAST_ACTION.getOrDefault(player.getUUID(), -100L) < 4) return;
        LAST_ACTION.put(player.getUUID(), tick);
        PrisonData data = PrisonData.get(player.level());
        PlayerProfile p = data.profile(player);
        String page = "home";
        try {
            if(action.equals("back")){open(player,MenuNavigation.back(player.getUUID(),argument));return;}
            if (action.equals("page")) {
                if(argument.startsWith("pet_release_")){var pet=br.com.prisonrankup.collection.PetCare.get(p,argument.substring(12));require(!pet.equipped,"Unequip this companion first.");PET_RELEASES.put(player.getUUID(),pet.id);PET_RELEASE_EXPIRY.put(player.getUUID(),tick+600);}
                if(argument.equals("pickaxe_recover"))RECOVERY_CONFIRMATIONS.put(player.getUUID(),tick+600);
                if(argument.equals("hoe_prestige"))CONFIRMATIONS.put(player.getUUID(),new PrestigeConfirmation("hoe",Integer.toString(p.hoePrestige),tick+600));
                if(argument.startsWith("plot_delete_")){requireService(player,"plot");int id=Integer.parseInt(argument.substring(12));if(!PlotPurchases.owns(p,id))throw new IllegalArgumentException("You do not own this Plot.");CONFIRMATIONS.put(player.getUUID(),new PrestigeConfirmation("deleteplot",Integer.toString(id),tick+600));}
                if(argument.equals("rebirth"))CONFIRMATIONS.put(player.getUUID(),new PrestigeConfirmation("rebirth",Integer.toString(p.rebirths),tick+600));
                if(argument.equals("prestige"))CONFIRMATIONS.put(player.getUUID(),new PrestigeConfirmation("rank","",tick+600));
                if(argument.equals("pickaxe_prestige")||argument.equals("sword_prestige")){
                    String identity=p.pickaxeId,operation="pickaxe";
                    if(argument.equals("sword_prestige")){
                        var held=br.com.prisonrankup.equipment.EquipmentItems.held(player);
                        if(held==null||!held.id.equals(p.selectedSword))throw new IllegalArgumentException("Hold the displayed sword to confirm its Prestige.");
                        identity=held.id;operation="sword";
                    }
                    CONFIRMATIONS.put(player.getUUID(),new PrestigeConfirmation(operation,identity,tick+600));
                }
                open(player, argument); return;
            }
            if (action.equals("start")) {
                if (!p.initialized) {
                    if (!PrisonItems.recover(player)) return;
                    p.initialized = true; MenuStar.reconcile(player);
                    br.com.prisonrankup.world.IslandRespawn.setDefault(player);
                    data.setDirty();
                    tell(player, "Welcome! Mine wood in Mine A and use /sell. Right-click your Nether Star for the menu.");
                }
                BossManager.giveStarter(player);
                PrisonWorld.goIsland(player);
                open(player,"home");
                return;
            }
            if (!p.initialized) { tell(player, "Use /prison start to begin in your protected realm."); return; }
            switch (action) {
                case "rebirth" -> {
                    var c=CONFIRMATIONS.get(player.getUUID());
                    if(c==null||!c.matches("rebirth",Integer.toString(p.rebirths),tick)||!argument.equals(Integer.toString(p.rebirths)))throw new IllegalArgumentException("Review Rebirth before confirming.");
                    Rebirth.apply(p);CONFIRMATIONS.remove(player.getUUID());data.setDirty();PrisonWorld.enter(player);page="rebirth";
                }
                case "spawn" -> { PrisonWorld.enter(player); return; }
                case "mine" -> {
                    int rank = argument.isEmpty() ? p.rank : parseRank(argument);
                    if (rank > p.rank) throw new IllegalArgumentException("Mine locked: requires Rank " + Balance.rankName(rank) + ".");
                    PrisonWorld.goMine(player, rank); return;
                }
                case "island" -> {PrisonWorld.goIsland(player);return;}
                case "plot" -> { if(argument.isEmpty()){open(player,"plot_warps");return;}PrisonWorld.goPlot(player,Integer.parseInt(argument));return; }
                case "buyplot" -> {requireService(player,"plot");int id=data.buyPlot(player);tell(player,"Plot #"+id+" purchased. Find it in Warps.");page="plots";}
                case "arena" -> { PrisonWorld.goArena(player,p.plotId); return; }
                case "sell" -> { tell(player, "Sale: $ " + Economy.sell(p) + "."); page = "sell"; }
                case "sellitems" -> {SellItemsMenu.open(player);return;}
                case "rankup" -> {page="rankup";require(Economy.rankUp(p), "Not enough Money or Rank objectives incomplete. Check the requirements."); tell(player, "Rank " + Balance.rankName(p.rank) + " unlocked!"); }
                case "rankupmax" -> { int n = Economy.rankUpMax(p); tell(player, n + " Rank(s) purchased. Current Rank: " + Balance.rankName(p.rank)); page = "rankup"; }
                case "backpack" -> { requireService(player,"backpack"); require(Economy.upgradeBackpack(p), "Not enough Money or Backpack already at maximum capacity."); page = "backpack"; }
                case "recover" -> {if(RECOVERY_CONFIRMATIONS.getOrDefault(player.getUUID(),-1L)<tick)throw new IllegalArgumentException("Open the Pickaxe Recovery confirmation first.");if(PrisonItems.recover(player))RECOVERY_CONFIRMATIONS.remove(player.getUUID());page="pickaxe";}
                case "visit" -> {br.com.prisonrankup.npc.NpcServices.visit(player,argument);return;}
                case "vanillaenchant" -> throw new IllegalArgumentException("Right-click your pickaxe or sword to manage enchantments.");
                case "cropbuy", "cropbuy64" -> {br.com.prisonrankup.farm.CropPurchases.buy(player,argument,action.equals("cropbuy64")?64:1);page="crop_"+argument;}
                case "cropupgrade" -> {requireService(player,"farms");br.com.prisonrankup.farm.CropUpgrades.upgrade(p,argument);page="crop_"+argument;}
                case "hoeenchant" -> {if(!br.com.prisonrankup.equipment.HarvestHoe.valid(player,player.getMainHandItem()))throw new IllegalArgumentException("Hold your hoe.");br.com.prisonrankup.farm.HoeEnchants.upgrade(p,argument);page="hoe_enchants";}
                case "deleteplot" -> {requireService(player,"plot");var c=CONFIRMATIONS.get(player.getUUID());if(c==null||!c.matches("deleteplot",argument,tick))throw new IllegalArgumentException("Review the Plot deletion first.");br.com.prisonrankup.world.PlotDeletion.delete(player,Integer.parseInt(argument));CONFIRMATIONS.remove(player.getUUID());page="plots";}
                case "hoerecover" -> {br.com.prisonrankup.equipment.HarvestHoe.recover(player);p.hoeReceived=true;page="hoe";}
                case "hoechange", "hoeprestige" -> {
                    if(!br.com.prisonrankup.equipment.HarvestHoe.valid(player,player.getMainHandItem()))throw new IllegalArgumentException("Hold your hoe.");
                    String operation=argument;
                    if(action.equals("hoeprestige")){var c=CONFIRMATIONS.get(player.getUUID());if(c==null||!c.matches("hoe",Integer.toString(p.hoePrestige),tick)||!argument.equals(Integer.toString(p.hoePrestige)))throw new IllegalArgumentException("Review Hoe Prestige first.");operation="prestige";}
                    else if(argument.equals("prestige"))throw new IllegalArgumentException("Review Hoe Prestige first.");
                    br.com.prisonrankup.equipment.HarvestHoe.change(p,operation);if(operation.equals("prestige"))CONFIRMATIONS.remove(player.getUUID());br.com.prisonrankup.equipment.HarvestHoe.update(player.getMainHandItem(),p);page=operation.equals("evolve")||operation.equals("prestige")?"hoe":"hoe_enchants";
                }
                case "arrows" -> {requireService(player,"archer");if(p.money<64)throw new IllegalArgumentException("Arrows cost $64.");int n=p.pendingItems.getOrDefault("minecraft:arrow",0);if(n>Integer.MAX_VALUE-64)throw new IllegalArgumentException("Pending delivery limit reached.");p.money-=64;p.pendingItems.put("minecraft:arrow",n+64);ShopService.deliver(player);page="archer";}
                case "rankgear" -> {br.com.prisonrankup.equipment.RankGearShop.buy(player,argument);page=argument.startsWith("armor:")?"blacksmith":"archer";}
                case "buyspawner", "buyspawnerpack" -> {requireService(player,"spawners");br.com.prisonrankup.spawner.PlacedSpawners.buy(player,argument,action.equals("buyspawnerpack")?64:1);page="spawner_"+argument;}
                case "generatorcollect", "generatorsell", "generatortoggle", "generatorautosell", "generatorremove" -> {br.com.prisonrankup.spawner.PlacedSpawners.action(player,action.substring(9),argument);page=action.equals("generatorremove")?"drop_storage":"generator_"+argument;}
                case "withdrawdrops", "withdrawdropstack" -> {page="stored_drop_"+argument;br.com.prisonrankup.spawner.SpawnerStorageMenu.withdraw(player,argument,action.equals("withdrawdropstack"));}
                case "sellstoreddrops" -> {page="stored_drop_"+argument;String item=br.com.prisonrankup.spawner.SpawnerCatalog.get(argument).drop();long sold=br.com.prisonrankup.spawner.SpawnerStorage.sell(p,item);tell(player,"Stored drops sold for $"+sold+".");}
                case "contractaccept" -> {page="contracts";ActiveContracts.accept(p,argument);}
                case "contractclaim" -> {page="contracts";ActiveContracts.claim(p,argument);tell(player,"Contract complete! Rewards received. Choose your next contract.");}
                case "contractabandon" -> {page="contracts";ActiveContracts.abandon(p,argument);}
                case "picktier" -> {br.com.prisonrankup.equipment.EquipmentRules.upgradePickaxe(p);page="pickaxe";}
                case "picklevel" -> {br.com.prisonrankup.equipment.EquipmentRules.buyPickaxeLevel(p);page="pickaxe";}
                case "buysword" -> {br.com.prisonrankup.equipment.EquipmentItems.buy(player);page="swords";}
                case "swordmenu" -> {br.com.prisonrankup.equipment.EquipmentItems.menu(player);return;}
                case "swordenchant" -> {page="sword_enchants";br.com.prisonrankup.equipment.EquipmentItems.change(player,"enchant:"+argument);}
                case "swordtier", "swordlevel", "swordskill" -> {page=action.equals("swordskill")?"sword_skills":"sword";br.com.prisonrankup.equipment.EquipmentItems.change(player,action.substring(5));}
                case "pickprestige", "swordprestige" -> {
                    var confirmation=CONFIRMATIONS.get(player.getUUID());boolean pick=action.equals("pickprestige");
                    if(confirmation==null||!confirmation.matches(pick?"pickaxe":"sword",pick?p.pickaxeId:p.selectedSword,tick))throw new IllegalArgumentException("Open this equipment's Prestige confirmation first.");
                    if(action.equals("pickprestige"))br.com.prisonrankup.equipment.EquipmentRules.prestigePickaxe(p);else br.com.prisonrankup.equipment.EquipmentItems.change(player,"prestige");
                    CONFIRMATIONS.remove(player.getUUID());page=action.equals("pickprestige")?"pickaxe":"sword";
                }
                case "autobuy" -> {AutomationService.buy(p,argument);page="automation";}
                case "autotoggle" -> {if(!p.automations.contains(argument))throw new IllegalArgumentException("You do not own this automation.");if(!p.enabledAutomation.remove(argument))p.enabledAutomation.add(argument);page="automation";}
                case "enchant" -> {page="enchant_"+argument;if(!PrisonItems.valid(player,player.getMainHandItem()))throw new IllegalArgumentException("Hold your pickaxe to enchant it.");require(Economy.upgradeEnchant(p,argument),EnchantRequirements.description(p,argument));}
                case "quest" -> { page = argument.startsWith("chain_")?"quests":"quest_extra"; require(argument.startsWith("chain_")?QuestChains.claim(p,argument):Economy.claimQuest(p, argument), "Objective incomplete or reward already claimed."); }
                case "permanent" -> { require(Economy.upgradePermanent(p, argument), "Not enough Gems or upgrade already at maximum level."); page = argument.equals("backpack")?"backpack":"prestige_benefits"; }
                case "buykey" -> {requireService(player,"crates"); require(CollectionRules.buyKey(p,argument),"Not enough Money or Rank too low for this Key."); page="crate_"+argument; }
                case "crate" -> {requireService(player,"crates");tell(player,br.com.prisonrankup.collection.PhysicalKeys.open(player,argument));player.level().sendParticles(net.minecraft.core.particles.ParticleTypes.FIREWORK,player.getX(),player.getY()+1,player.getZ(),30,.6,.6,.6,.08);player.level().playSound(null,player.blockPosition(),net.minecraft.sounds.SoundEvents.PLAYER_LEVELUP,net.minecraft.sounds.SoundSource.PLAYERS,.7F,1.4F);page="crate_"+argument; }
                case "keyexchange" -> {requireService(player,"crates");br.com.prisonrankup.collection.PhysicalKeys.exchange(player,argument);page="crate_"+argument;}
                case "traitclaim" -> {page="traits";br.com.prisonrankup.collection.TraitMilestones.claim(p,Integer.parseInt(argument));tell(player,"Trait unlocked! Equip it here to activate its bonuses.");}
                case "petupgrade" -> {page="pet_"+argument;br.com.prisonrankup.collection.PetCare.upgrade(p,argument);}
                case "petrelease" -> {page="pets";require(argument.equals(PET_RELEASES.get(player.getUUID()))&&tick<=PET_RELEASE_EXPIRY.getOrDefault(player.getUUID(),0L),"Review this companion in Release before confirming.");br.com.prisonrankup.collection.PetCare.release(p,argument);PET_RELEASES.remove(player.getUUID());PET_RELEASE_EXPIRY.remove(player.getUUID());}
                case "buyticket" -> {requireService(player,"bosses");page="boss_"+argument;BossManager.buyTicket(player,argument);}
                case "recycletickets" -> {requireService(player,"bosses");page="boss_"+argument;BossManager.recycleTickets(player,argument);}
                case "trial" -> {requireService(player,"bosses");page="boss_trials";int tier=Integer.parseInt(argument);require(tier>=0&&tier<=br.com.prisonrankup.boss.BossTrials.unlocked(p),"Unlock this Trial by defeating more Bosses or earning Prestige.");p.bossTrialTier=tier;}
                case "buypet" -> {requireService(player,"pets");String[] parts=argument.split(":");require(CollectionRules.buyPet(p,parts[0],parts.length>1?Integer.parseInt(parts[1]):0),"Check Money, Rank, Prestige and pet collection space.");page="pet_shop";}
                case "pet" -> { require(CollectionRules.equip(p,argument),"All pet slots are occupied."); page="pets"; }
                case "fusion" -> { tell(player,"Fusion: "+CollectionRules.fuse(p,argument).name()); page="pets"; }
                case "cosmetic" -> {CollectionRules.cosmetic(p,argument);page="traits";}
                case "offer" -> { ShopService.buy(player,argument); page=ShopService.crop(argument)!=null?"farm_supplies":"shop_"+ShopService.category(ShopService.offers().stream().filter(o->o.id().equals(argument)).findFirst().orElseThrow()); }
                case "farm" -> { br.com.prisonrankup.farm.FarmService.install(player,argument,false);page="farms"; }
                case "machine" -> { br.com.prisonrankup.farm.FarmService.install(player,argument,true);page="farms"; }
                case "harvest" -> { br.com.prisonrankup.farm.FarmService.harvest(player);page="farms"; }
                case "farmsell" -> {page="farm_sale";}
                case "confirmfarmsell" -> {SaleConfirmation.require(player,"farm");br.com.prisonrankup.farm.FarmService.sell(player);page="farms";}
                case "farmplant" -> {br.com.prisonrankup.farm.FarmService.plant(player,argument);page="farm_"+argument;}
                case "farmseed" -> {br.com.prisonrankup.farm.FarmService.reserve(player,argument);page="farm_"+argument;}
                case "farmstorage" -> {br.com.prisonrankup.farm.FarmService.storage(player,argument);return;}
                case "plotupgrade" -> { require(br.com.prisonrankup.farm.FarmRules.upgradePlot(p),"Not enough Money or Plot already at maximum level.");page="farms"; }
                case "machinetoggle" -> { if(!p.machineLevels.containsKey(argument))throw new IllegalArgumentException("You do not own this machine.");if(!p.machineEnabled.remove(argument))p.machineEnabled.add(argument);br.com.prisonrankup.farm.FarmRules.restartPower(p);page="farms"; }
                case "prestige" -> {
                    var confirmation=CONFIRMATIONS.get(player.getUUID());
                    if(confirmation==null||!confirmation.matches("rank","",tick))throw new IllegalArgumentException("Open /prestige and review the reset before confirming.");
                    require(Economy.prestige(p), "Prestige requires Rank R and must be below the maximum.");
                    CONFIRMATIONS.remove(player.getUUID());
                    PrisonWorld.enter(player); tell(player, "Prestige " + p.prestige + "! +10 Gems. Structures and upgrades kept."); page = "prestige";
                }
                case "boss" -> { BossManager.summon(player,argument.isEmpty()?null:argument); page = "bosses"; }
                case "loot" -> { BossManager.claim(player); page = "bosses"; }
                default -> throw new IllegalArgumentException("Unknown action: " + action);
            }
            data.setDirty();
            PrisonItems.update(player.getMainHandItem(),data.profile(player));
            open(player, page);
        } catch (IllegalArgumentException ex) {
            tell(player, ex.getMessage());
            open(player, page);
        }
    }
    private static void require(boolean success, String error) { if (!success) throw new IllegalArgumentException(error); }
    public static int parseRank(String argument) {
        if (!argument.matches("[A-Ra-r]")) throw new IllegalArgumentException("Enter a letter from A to R.");
        return Character.toUpperCase(argument.charAt(0)) - 'A';
    }
    public static void requireService(ServerPlayer player,String id) {
        if(br.com.prisonrankup.npc.NpcServices.find(id)==null)throw new IllegalArgumentException("This service has been retired.");
        if(!br.com.prisonrankup.npc.NpcServices.near(player,id))throw new IllegalArgumentException("Visit the "+br.com.prisonrankup.npc.NpcServices.find(id).name()+" to use this service.");
    }
    public static void openNpc(ServerPlayer player,String page){MenuNavigation.npc(player.getUUID(),page);open(player,page);}
    public static void open(ServerPlayer player, String page) {
        if(page.equals("home"))MenuNavigation.clear(player.getUUID());
        if(page.equals("enchanter")||page.startsWith("vanilla_enchant_"))throw new IllegalArgumentException("Right-click your pickaxe or sword to manage enchantments.");
        String service=switch(page){
            case "blacksmith","archer","backpack","crates","spawners","shop","bosses"->page;
            case "plots","plot_deletions"->"plot";case "farms","farm_supplies"->"farms";case "pet_shop"->"pets";case "enchanter"->"enchants";
            default->page.startsWith("plot_delete_")?"plot":page.startsWith("adopt_")?"pets":page.startsWith("crate_")||page.startsWith("odds_")?"crates":page.startsWith("spawner_")?"spawners":page.startsWith("crop_")?"farms":page.startsWith("shop_")?"shop":page.startsWith("boss_")?"bosses":page.startsWith("farm_")&&!page.equals("farm_sale")||page.startsWith("machine_")?"farms":null;
        };
        if(service!=null)requireService(player,service);
        MenuNavigation.opened(player.getUUID(),page);
        PrisonNetwork.send(player, MenuViews.create(player, page), true);
    }
    public static void sync(ServerPlayer player) { PrisonNetwork.send(player, MenuViews.create(player, "home"), false); }
}
