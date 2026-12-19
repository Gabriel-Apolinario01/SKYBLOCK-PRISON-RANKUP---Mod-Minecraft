package br.com.prisonrankup.game;

import br.com.prisonrankup.core.*;

import br.com.prisonrankup.data.PrisonData;

import br.com.prisonrankup.network.PrisonNetwork.*;

import br.com.prisonrankup.collection.CollectionRules;

import net.minecraft.server.level.ServerPlayer;

import java.util.*;

public final class MenuViews {

    private static Choice button(String label,String action,String arg){

        String id=action.equals("page")||action.equals("visit")?arg:action;

        String icon=switch(id){case "rebirth"->"totem_of_undying";case "traits"->"heart_of_the_sea";case "mines","mine"->"iron_pickaxe";case "pickaxe","picktier"->"wooden_pickaxe";case "sell","backpack"->"chest";case "rankup","rankupmax"->"gold_ingot";case "island"->"ender_eye";case "plot","plots","plot_warps"->"oak_fence";case "archer"->"bow";case "blacksmith"->"anvil";case "farms","farm"->"wheat";case "spawners"->"spawner";case "bosses","boss","arena"->"dragon_head";case "pets"->"name_tag";case "crates","crate"->"ender_chest";case "shop","supplies"->"emerald";case "prestige","pickaxe_prestige","sword_prestige"->"nether_star";case "swords","sword","swordmenu"->"iron_sword";case "enchants","visit"->"enchanting_table";case "generatorcollect"->"chest";case "generatortoggle"->"lever";case "generatorremove"->"spawner";case "quests","quest"->"writable_book";case "spawn","home","warps"->"compass";default->"book";};

        return new Choice(label,action,arg,"","minecraft:"+icon,true);

    }

    public static String objective(PlayerProfile p){

        if(p.rank<br.com.prisonrankup.core.Ranks.LAST&&RankRequirements.missing(p,p.rank+1).isEmpty()&&p.money>=Balance.rankCost(p.rank,p.prestige))return "Rank up ready! → Rank "+Balance.rankName(p.rank+1);
        if(p.activeContracts.values().stream().anyMatch(j->j.progress==j.goal))return "Contract reward ready! Open Contracts";
        if(p.blocksMined==0)return "Mine wood in Mine A";

        if(p.rank==br.com.prisonrankup.core.Ranks.LAST)return "Check the Prestige requirements";

        var missing=RankRequirements.missing(p,p.rank+1);return missing.isEmpty()?"Sell resources to reach Rank "+Balance.rankName(p.rank+1):missing.get(0);

    }

    private static Choice page(String label, String page) { return button(label, "page", page); }

    public static View create(ServerPlayer player, String requested) {

        PlayerProfile p = PrisonData.get(player.level()).profile(player);

        List<String> lines = new ArrayList<>(); List<Choice> choices = new ArrayList<>();

        String title = "SKY PRISON";

        String tab = p.initialized ? requested : "welcome";

        int offset=0;

        if(tab.matches("(?:pets|sell)_[0-9]+")) {String[] part=tab.split("_");offset=Integer.parseInt(part[1]);if(offset<0||offset>100000)throw new IllegalArgumentException("Invalid page.");tab=part[0];}

        if(tab.equals("sword")||tab.startsWith("sword_")) {

            var held=br.com.prisonrankup.equipment.EquipmentItems.held(player);

            if(held!=null)p.selectedSword=held.id;

        }

        switch (tab) {

            case "welcome" -> {

                lines.add("Welcome to your own medieval mining realm.");

                lines.add("Mine, sell, rank up and build your Island and Plot.");

                choices.add(button("Start Sky Prison", "start", ""));

            }

            case "home" -> {

                lines.add("Rank " + Balance.rankName(p.rank) + " • Prestige " + p.prestige);

                lines.add(objective(p));

                for (String[] entry : new String[][] {

                    {"Sell","sell"},{"Warps","warps"},{"Mines","mines"},{"Rank Up","rankup"},

                    {"Prestige","prestige"},{"Rebirth","rebirth"},{"Quests","quests"},{"Traits","traits"},

                    {"Pets","pets"},{"Contracts","contracts"},{"Statistics","statistics"},{"Settings","settings"}

                }) choices.add(page(entry[0],entry[1]));

            }

            case "blacksmith", "archer" -> {

                boolean armor=tab.equals("blacksmith");title=armor?"BLACKSMITH":"ARCHER";

                if(!armor)choices.add(new Choice("Arrows ×64 • $64","arrows","","For normal enemies; Bosses require your sword","minecraft:arrow",p.money>=64));

                lines.add(armor?"Complete armor sets. Four pieces per purchase.":"A new bow for every Rank.");

                for(var offer:br.com.prisonrankup.equipment.RankGear.OFFERS) {

                    long cost=br.com.prisonrankup.equipment.RankGear.price(offer.rank(),armor);

                    choices.add(new Choice("Rank "+Balance.rankName(offer.rank())+(armor?" Armor Set":" Bow")+" • $"+cost,"rankgear",(armor?"armor:":"bow:")+offer.rank(),

                        "Requires Rank "+Balance.rankName(offer.rank())+" • "+(armor?"Protection "+offer.protection():"Power "+offer.power())+" • durability +"+offer.rank()*15+"%",

                        "minecraft:"+(armor?offer.material()+"_chestplate":"bow"),br.com.prisonrankup.equipment.RankGear.canBuy(p,offer.rank(),armor)));

                }

            }

            case "mining_guide", "enchantment_guide", "storage_guide" -> {

                title="GUILD GUIDE";

                lines.add(tab.equals("storage_guide")?"Buy building storage from the Shop Merchant.":"Hold your pickaxe or sword and right-click to open its equipment menu.");

                lines.add("Equipment keeps its own XP, enchantments and Prestige.");

                if(tab.equals("storage_guide"))choices.add(button("Visit Shop Merchant","visit","shop"));

                else choices.add(page("Recover missing pickaxe","pickaxe_recover"));

            }

            case "prestige_benefits" -> {

                title="PERMANENT BENEFITS";lines.add("+5% Money per level. Maximum 20. Kept after Prestige.");

                choices.add(button("Money bonus Lv"+p.upgrades.getOrDefault("money",0)+" • "+10L*(p.upgrades.getOrDefault("money",0)+1)+" Gems","permanent","money"));

            }

            case "settings" -> {

                title="SETTINGS";lines.add("H: toggle HUD • Ctrl+H: change HUD size.");

                lines.add("Configure the optional menu shortcut in Minecraft Controls.");

                choices.add(page("Cosmetics","cosmetics"));choices.add(page("Automation","automation"));

                choices.add(page("Guide and commands","help"));

            }

            case "statistics" -> {

                title="STATISTICS";lines.add("Blocks mined: "+p.blocksMined);

                lines.add("Lifetime earnings: $"+p.totalMoneyEarned);lines.add("Boss kills: "+p.bossKills);

                lines.add("Harvested crops: "+p.farmHarvested);lines.add("Crates opened: "+p.cratesOpened);

                lines.add("Spawner production: "+p.spawnerProduced);lines.add("Pickaxe XP earned: "+p.pickaxeXp);

            }

            case "warps" -> {

                title="WARPS";lines.add("Travel to a service and meet its keeper.");

                choices.add(button("Your Island","island",""));choices.add(button("Lobby","spawn",""));choices.add(page("Your Plots","plot_warps"));choices.add(button("Boss Arena","arena",""));

                for(var service:br.com.prisonrankup.npc.NpcServices.ALL)choices.add(button(service.name(),"visit",service.id()));

            }

            case "plot_warps" -> {title="YOUR PLOTS";lines.add("Choose the Plot you want to visit.");for(int id:PlotPurchases.owned(p))choices.add(new Choice("Plot #"+id,"plot",Integer.toString(id),"Teleport to this Plot","minecraft:grass_block",true));if(PlotPurchases.owned(p).isEmpty())lines.add("No Plots owned. Visit the Plot Manager to purchase one.");choices.add(page("Back to Warps","warps"));}
            case "plot_deletions" -> {title="DELETE A PLOT";lines.add("Choose a Plot to review before deleting it.");for(int id:PlotPurchases.owned(p))choices.add(new Choice("Delete Plot #"+id,"page","plot_delete_"+id,"Review deletion of this Plot","minecraft:barrier",true));choices.add(page("Back to Plot Manager","plots"));}
            case "backpack" -> {

                title="BACKPACK KEEPER";lines.add("Capacity "+Balance.usedCapacity(p)+" / "+Balance.capacity(p));

                if(p.backpackTier<9)choices.add(button("Expand • $"+Balance.backpackUpgradeCost(p),"backpack",""));

                choices.add(button("Permanent capacity • "+10L*(p.upgrades.getOrDefault("backpack",0)+1)+" Gems","permanent","backpack"));

                choices.add(page("Review sale","sell"));

            }

            case "mines" -> {

                title = "MINES • A–R"; lines.add("Access through Rank " + Balance.rankName(p.rank) + ". Mines reset after moving players to safety.");

                for (int i = 0; i<br.com.prisonrankup.core.Ranks.COUNT; i++) choices.add(new Choice("Mine "+Balance.rankName(i)+" • "+br.com.prisonrankup.world.PrisonWorld.MINES.get(i).name(),"mine",Balance.rankName(i),"View available mine • Requires Rank "+Balance.rankName(i),"minecraft:"+ResourcePrices.MINE_ICONS[i],i<=p.rank));

                if (p.rank<br.com.prisonrankup.core.Ranks.LAST) lines.add("Next locked mine: " + Balance.rankName(p.rank + 1));

            }

            case "sell" -> {

                title = "SELL"; lines.add("Contents: " + Balance.usedCapacity(p) + "/" + Balance.capacity(p) + " | Sale: $ " + Economy.saleValue(p));

                lines.add("Sell resources to free space and progress.");

                choices.add(button("Sell All • $ " + Economy.saleValue(p), "sell", ""));

                choices.add(button("Sell Items","sellitems",""));
                choices.add(new Choice("Drop Storage","page","drop_storage","Drops from picked-up spawners. Withdraw or sell when you choose.","minecraft:barrel",true));

                for (var entry : p.backpack.entrySet().stream().skip(offset).limit(50).toList()) lines.add(entry.getValue() + " × " + entry.getKey());

                if(p.backpack.size()>50){

                    int last=(p.backpack.size()-1)/50*50;

                    lines.add("Batch "+(offset/50+1)+" / "+(last/50+1));

                    choices.add(new Choice("First Page","page","sell_0","First Backpack batch","minecraft:arrow",offset>0));

                    choices.add(new Choice("Previous Page","page","sell_"+Math.max(0,offset-50),"Previous Backpack batch","minecraft:arrow",offset>0));

                    choices.add(new Choice("Next Page","page","sell_"+Math.min(last,offset+50),"Next Backpack batch","minecraft:arrow",offset<last));

                    choices.add(new Choice("Last Page","page","sell_"+last,"Last Backpack batch","minecraft:arrow",offset<last));

                }

            }

            case "drop_storage" -> {
                title="DROP STORAGE";lines.add("Drops from picked-up spawners stay here until you withdraw or sell them.");lines.add("No automatic inventory delivery. Stored drops survive logout and Rebirth.");
                for(var type:br.com.prisonrankup.spawner.SpawnerCatalog.ALL){long count=br.com.prisonrankup.spawner.SpawnerStorage.amount(p,type.drop());if(count>0)choices.add(new Choice(type.name()+" drops ×"+count,"page","stored_drop_"+type.id(),"Withdraw a stack, fill available space, or sell stored drops",type.drop(),true));}
                if(p.storedSpawnerDrops.values().stream().allMatch(n->n==0))lines.add("Your Drop Storage is empty.");
                choices.add(page("Back to Sell","sell"));
            }
            case "contracts" -> {
                title="ACTIVE CONTRACTS";lines.add("Optional repeatable work. Accept first; only new matching actions count.");
                lines.add("Money, Tokens and Gems for every completion. Keys by completion: every 3rd Basic, every 5th Epic, every 10th Legendary (higher tier takes priority).");
                for(String kind:ActiveContracts.KINDS){
                    var job=p.activeContracts.get(kind);
                    if(job==null){
                        if(kind.equals("boss")&&p.rank<2){choices.add(new Choice("Boss Hunt • Requires Rank C","contractaccept",kind,"Unlock Rank C to take a Boss Hunt.","minecraft:iron_sword",false));continue;}
                        var offer=ActiveContracts.offer(p,kind);choices.add(new Choice("Accept • "+ActiveContracts.name(kind),"contractaccept",kind,ActiveContracts.objective(offer)+" • "+ActiveContracts.reward(offer),"minecraft:writable_book",true));
                    }else{
                        lines.add(ActiveContracts.objective(job)+" • "+job.progress+"/"+job.goal);
                        choices.add(new Choice("Claim • "+ActiveContracts.name(kind),"contractclaim",job.receipt,ActiveContracts.reward(job),"minecraft:emerald",job.progress==job.goal));
                        choices.add(new Choice("Abandon • "+ActiveContracts.name(kind),"contractabandon",job.receipt,"Discard this contract's progress without a reward.","minecraft:barrier",true));
                    }
                }
                choices.add(page("Back to Quests","quests"));
            }
            case "rankup" -> {

                title = "RANKUP"; lines.add("Rank " + Balance.rankName(p.rank) + " | Money " + p.money);

                if(p.rank<br.com.prisonrankup.core.Ranks.LAST)lines.addAll(RankRequirements.missing(p,p.rank+1));

                if (p.rank<br.com.prisonrankup.core.Ranks.LAST) { lines.add("Next: " + Balance.rankName(p.rank + 1) + " for $ " + Balance.rankCost(p.rank,p.prestige)); choices.add(button("Buy Next Rank", "rankup", "")); choices.add(button("Rank Up Max", "rankupmax", "")); }

                else choices.add(page("Rank R reached • View Prestige", "prestige"));

            }

            case "pickaxe" -> {

                title="PICKAXE • "+br.com.prisonrankup.equipment.EquipmentRules.PICKAXES.get(p.pickaxeTier).name();

                lines.add("Level "+Balance.pickaxeLevel(p)+" • XP "+p.pickaxeXp+" • Prestige "+p.pickaxePrestige);

                lines.add("Rarity "+br.com.prisonrankup.equipment.EquipmentRules.rarity(p.pickaxeTier)+" • slots "+p.enchants.size()+"/"+br.com.prisonrankup.equipment.EquipmentRules.slots(p));

                lines.add("Unbreakable • total blocks: "+p.blocksMined);

                if(p.pickaxeTier<17){var next=br.com.prisonrankup.equipment.EquipmentRules.PICKAXES.get(p.pickaxeTier+1);choices.add(new Choice("Evolve: "+next.name(),"picktier","",br.com.prisonrankup.equipment.EquipmentRules.requirements(next),"prisonrankup:prison_pickaxe",true));}

                int lv=Balance.pickaxeLevel(p);

                if(p.pickaxeTier<17)lines.add("Next appearance: "+br.com.prisonrankup.equipment.EquipmentRules.PICKAXES.get(p.pickaxeTier+1).name());

                choices.add(new Choice("Train +1 Level","picklevel","","$"+100L*lv*lv+" + T"+lv*10L,"minecraft:experience_bottle",lv<100));

                choices.add(page("View Enchantments","enchants"));

                choices.add(page("Recover Pickaxe","pickaxe_recover"));

            }

            case "enchants" -> {

                title="PICKAXE • ENCHANTMENTS";lines.add("Tokens "+p.tokens+" • slots "+p.enchants.size()+"/"+br.com.prisonrankup.equipment.EquipmentRules.slots(p));

                lines.add("Choose an enchantment to view its effect, chance and requirements.");

                for(var e:Balance.ENCHANTS.values()){int lv=p.enchants.getOrDefault(e.id(),0);choices.add(new Choice(e.name()+" "+lv+"/"+e.maxLevel(),"page","enchant_"+e.id(),EnchantRequirements.description(p,e.id()),"minecraft:enchanted_book",true));}

            }

            case "swords" -> {

                title="SWORDSMITH";lines.add("Your main sword grows with you. Earn XP in combat.");

                lines.add("Hold your sword and right-click to manage its evolution.");

                choices.add(button("Open held sword","swordmenu",""));

            }

            case "sword" -> {

                var sword=br.com.prisonrankup.equipment.EquipmentItems.held(player);

                title="SWORD • RPG";

                if(sword==null){lines.add("Hold your main sword.");choices.add(page("Equipment help","help"));break;}

                title="SWORD • "+br.com.prisonrankup.equipment.EquipmentRules.swordName(sword.tier);

                lines.add(String.format(Locale.US,"Damage %.2f • Critical %d%% • Kills %d",br.com.prisonrankup.equipment.SwordEnchants.damage(sword),sword.skill*3,sword.kills));

                lines.add("Lv "+br.com.prisonrankup.equipment.EquipmentRules.swordLevel(sword)+" • XP "+sword.xp+" • P"+sword.prestige);

                lines.add("Damage "+br.com.prisonrankup.equipment.EquipmentRules.swordDamage(sword)+" • Kills "+sword.kills);

                lines.add("Critical "+sword.skill+"/10: "+sword.skill*3+"% chance to deal +50% damage.");

                if(sword.tier<17){int next=sword.tier+1;choices.add(new Choice("Evolve: "+br.com.prisonrankup.equipment.EquipmentRules.swordName(next),"swordtier","",br.com.prisonrankup.equipment.EquipmentRules.swordRequirements(next),"prisonrankup:"+br.com.prisonrankup.equipment.EquipmentRules.SWORDS[next],true));}

                int lv=br.com.prisonrankup.equipment.EquipmentRules.swordLevel(sword);

                choices.add(new Choice("Train +1 Level","swordlevel","","$"+100L*lv*lv+" + T"+lv*10L,"minecraft:experience_bottle",lv<100));choices.add(page("View Enchantments","sword_enchants"));

            }

            case "pickaxe_prestige", "sword_prestige" -> {

                boolean pick=tab.startsWith("pickaxe");title="CONFIRM • EQUIPMENT PRESTIGE";

                lines.add("Resets this equipment's XP and Level. Keeps its tier and upgrades.");

                lines.add("Costs 25 Gems. Maximum 20 Prestiges per equipment.");

                lines.add(pick?"Requires Netherite+, Lv30. Permanently adds +10% Money per Prestige.":"Requires Netherite+, Lv20. Permanently adds +1 damage per Prestige.");

                lines.add("New look: golden energy, glow and special particles.");

                choices.add(button("Confirm this reset",pick?"pickprestige":"swordprestige",""));

            }

            case "pickaxe_recover" -> {

                title="RECOVER PICKAXE";lines.add("Receive your pickaxe with all its progress.");

                lines.add("The previous copy will stop working, including copies stored in chests.");

                lines.add("Levels, tier, enchantments and Prestige are kept.");

                choices.add(button("Confirm Recovery","recover",""));

            }

            case "pickaxe_skills" -> {

                title="PICKAXE • ABILITIES";lines.add("Area abilities trigger during manual mining.");

                lines.add("Mine paths and decorations are protected.");

                for(var e:Balance.ENCHANTS.values())if(!EnchantDescriptions.passive(e.id()))choices.add(new Choice(e.name()+" Lv"+p.enchants.getOrDefault(e.id(),0),"page","enchant_"+e.id(),EnchantDescriptions.activation(e.id(),p.enchants.getOrDefault(e.id(),0)),"minecraft:enchanted_book",true));

            }

            case "sword_enchants" -> {

                title="SWORD • ENCHANTMENTS";var sword=br.com.prisonrankup.equipment.EquipmentItems.held(player);

                if(sword==null){lines.add("Hold your sword to enchant it.");choices.add(page("Equipment help","help"));break;}

                lines.add("Sword enchantments • Tokens "+p.tokens);

                lines.add("Bonuses belong to this sword and survive Prestige.");

                for(var e:br.com.prisonrankup.equipment.SwordEnchants.ALL){

                    int lv=sword.enchants.getOrDefault(e.id(),0);long cost=lv==e.max()?0:br.com.prisonrankup.equipment.SwordEnchants.cost(e.id(),lv);

                    String detail=br.com.prisonrankup.equipment.SwordEnchants.effect(e.id(),lv)+" → "+br.com.prisonrankup.equipment.SwordEnchants.effect(e.id(),Math.min(e.max(),lv+1));

                    choices.add(new Choice(e.name()+" "+lv+"/"+e.max(),"swordenchant",e.id(),detail+" | Tokens "+cost+" | Tier "+br.com.prisonrankup.equipment.EquipmentRules.swordName(e.tier()),"minecraft:enchanted_book",lv<e.max()&&sword.tier>=e.tier()&&p.tokens>=cost));

                }

            }

            case "sword_skills" -> {

                title="SWORD • ABILITIES";var sword=br.com.prisonrankup.equipment.EquipmentItems.held(player);

                if(sword!=null){lines.add("Critical: "+sword.skill*3+"% → "+Math.min(30,(sword.skill+1)*3)+"%");lines.add("Deals +50% damage on activation. Earn XP through combat.");choices.add(new Choice("Upgrade Critical","swordskill","","Tokens: "+100L*(sword.skill+1)*(sword.skill+1),"minecraft:iron_sword",sword.skill<10));}

            }

            case "pet_shop" -> {

                title="PET TAMER • COMPANIONS";lines.add("Each species has a specialty. Only equipped pets grant bonuses.");

                for(var kind:br.com.prisonrankup.collection.PetCatalog.ALL.stream().filter(k->k.price()>0).toList())choices.add(new Choice(kind.name(),"page","adopt_"+kind.id(),"+"+kind.baseBonus()+"% "+kind.benefit()+" • from $"+kind.price()+(p.pets.stream().anyMatch(pet->pet.kind.equals(kind.id()))?" • Owned":""),br.com.prisonrankup.collection.PetCatalog.icon(kind.id(),0),p.pets.stream().noneMatch(pet->pet.kind.equals(kind.id()))));

            }

            case "plots" -> {
                choices.add(page("Delete a Plot","plot_deletions"));

                title="PLOT MANAGER";lines.add("Independent building areas. Your existing Plots and builds stay in place.");

                lines.add("Owned: "+PlotPurchases.owned(p).size()+" / "+PlotPurchases.MAX_PLOTS);

                choices.add(new Choice("Buy another Plot • $"+PlotPurchases.price(p),"buyplot","","Requires Rank "+Balance.rankName(PlotPurchases.requiredRank(p)),"minecraft:grass_block",PlotPurchases.owned(p).size()<PlotPurchases.MAX_PLOTS&&p.rank>=PlotPurchases.requiredRank(p)&&p.money>=PlotPurchases.price(p)));

            }

            case "quests", "achievements", "quest_history", "quest_extra" -> {
                title="QUESTS";lines.add("Gray: incomplete. Claim ready objectives to unlock the next stage. Green: claimed.");
                if(tab.equals("quest_history")){
                    for(var q:QuestChains.ALL)if(p.claimedQuests.contains(q.id()))choices.add(new Choice("Completed • "+q.title(),"page","quest_history","Claimed: "+QuestChains.reward(q),"minecraft:lime_dye",false));
                    choices.add(page("Back to Quest Chains","quests"));
                }else if(tab.equals("quest_extra")){
                    for(var q:Quests.ALL){boolean done=p.claimedQuests.contains(q.id()),ready=Quests.progress(p,q.id())>=q.target();choices.add(new Choice((done?"Completed • ":"")+q.name(),"quest",q.id(),(done?"Claimed: ":ready?"Ready: ":"Locked: ")+q.description()+" • $"+q.money()+" / T"+q.tokens()+" / G"+q.gems(),"minecraft:writable_book",ready&&!done));}
                    choices.add(page("Back to Quest Chains","quests"));
                }else{
                    for(String chain:QuestChains.CHAINS){var q=QuestChains.next(p,chain);if(q==null){choices.add(new Choice("Completed • "+chain,"page","quest_history","Claimed: all stages","minecraft:lime_dye",false));continue;}
                        long progress=QuestChains.progress(p,chain);boolean ready=progress>=q.target();
                        choices.add(new Choice(q.title()+" • "+Math.min(progress,q.target())+"/"+q.target(),"quest",q.id(),(ready?"Ready: ":"Locked: ")+QuestChains.reward(q),"minecraft:writable_book",ready));
                    }
                    choices.add(page("Completed Quests • "+p.claimedQuests.stream().filter(id->id.startsWith("chain_")).count(),"quest_history"));
                    choices.add(page("Additional Quests","quest_extra"));
                    choices.add(page("Repeatable Contracts","contracts"));
                }
            }

            case "prestige" -> {

                title = "PRESTIGE • CONFIRMATION";

                lines.add("Requires R. Rank becomes A; Money becomes 0; Backpack contents reset.");

                lines.add("Keeps Tokens, Gems, items, pickaxe and Backpack capacity.");

                lines.add("Keeps your Plot, builds, upgrades and achievements.");

                lines.add("Keeps pets, Keys, cosmetics, farms and machines.");

                lines.add("Keeps automation, Bosses and pending loot.");

                lines.add("Gain 10 Gems and +10% Money. Rank costs: +10% each for P1–P3, then +25% each.");

                choices.add(page("View permanent benefits","prestige_benefits"));choices.add(button("Confirm this reset", "prestige", ""));

            }

            case "bosses" -> {

                title="BOSSES • 11 ENCOUNTERS";lines.add("First Boss Ticket: reach Rank C and open a crate.");

                lines.add("Avoid marked attack circles. One active encounter per Plot.");

                lines.add("First clears unlock the next ticket once. Buy more here or exchange spare tickets for Tokens.");

                lines.add("Right-click a Boss Ticket inside your arena to begin. Claim rewards from the loot chest.");

                choices.add(page("Boss Trials • "+(p.bossTrialTier==0?"Normal":p.bossTrialTier),"boss_trials"));
                for(var kind:br.com.prisonrankup.boss.BossCatalog.ALL)choices.add(new Choice(kind.name()+" • "+kind.rarity(),"page","boss_"+kind.id(),"Rank "+Balance.rankName(kind.rank())+" / P"+kind.prestige(),br.com.prisonrankup.boss.BossCatalog.ticketId(kind),true));

            }

            case "shop", "supplies" -> {

                title="SHOP • BLOCKS & SUPPLIES";lines.add("Build your own base. Choose a category.");

                for(String category:List.of("Ores and Resources","Stone","Wood","Decoration","Storage","Lighting","Food","Farming Supplies","Utility","Combat"))

                    choices.add(new Choice(category,"page","shop_"+category,"Blocks, quantities and prices",switch(category){case "Ores and Resources"->"minecraft:diamond_ore";case "Combat"->"minecraft:arrow";case "Stone"->"minecraft:stone_bricks";case "Wood"->"minecraft:spruce_log";case "Decoration"->"minecraft:purple_stained_glass";case "Storage"->"minecraft:barrel";case "Lighting"->"minecraft:lantern";case "Food"->"minecraft:bread";case "Farming Supplies"->"minecraft:water_bucket";default->"minecraft:crafting_table";},true));

            }

            case "crates" -> {

                title="TREASURES • CRATES";lines.add("Use a Key to open a crate. Choose your chest below.");

                lines.add(p.lastLoot.isEmpty()?"Your next discovery starts here.":"Last reward: "+p.lastLoot);

                for(String id:br.com.prisonrankup.collection.DeepCrates.IDS)choices.add(new Choice(br.com.prisonrankup.collection.DeepCrates.name(id)+" Crate","page","crate_"+id,"Keys: "+br.com.prisonrankup.collection.PhysicalKeys.available(player,id)+" • view crate and rewards",br.com.prisonrankup.collection.DeepCrates.icon(id),true));

            }

            case "odds" -> {

                title="REWARD CHANCES"; lines.add("Each crate has its own reward pool.");

                lines.add("These chances use this world's settings.");

                lines.add("Choose a crate to inspect its rewards:");

                for(String id:br.com.prisonrankup.collection.DeepCrates.IDS) choices.add(page(br.com.prisonrankup.collection.DeepCrates.name(id)+": view chances", "odds_"+id));

            }

            case "pets" -> {

                title="PET COLLECTION"; lines.add("Slots "+p.pets.stream().filter(x->x.equipped).count()+"/"+CollectionRules.slots(p)+" • collection "+p.pets.size()+"/256");

                lines.add("Only equipped companions apply bonuses. Pet Shards: "+p.petShards+" • upgrade or release pets from their details.");
                lines.add("Slots: 1 at A, 2 at D, 3 at M or Prestige 1. Duplicate crate pets become Shards.");

                for(var pet:p.pets)choices.add(new Choice(pet.name(),"page","pet_"+pet.id,(pet.equipped?"Equipped • ":"Unequipped • ")+br.com.prisonrankup.collection.PetCatalog.description(pet),br.com.prisonrankup.collection.PetCatalog.icon(pet.kind,pet.rarity),true));

            }

            case "farms", "farm_supplies" -> {

                title="FARMER";lines.add("Plant in your Plot or Island. Crops grow while you are online elsewhere.");

                for(var c:br.com.prisonrankup.farm.CropEconomy.catalog())choices.add(new Choice(c.name()+" • Growth Lv"+br.com.prisonrankup.farm.CropUpgrades.level(p,c.id()),"page","crop_"+c.id(),(p.rank<c.rank()?"Locked: ":"")+"Requires Rank "+Balance.rankName(c.rank())+" • $"+c.buy()+" / planting item",c.seed(),true));

            }

            case "hoe", "hoe_enchants", "hoe_prestige" -> {

                title="HARVEST HOE";lines.add("Level "+br.com.prisonrankup.equipment.HarvestHoe.level(p)+" • XP "+p.hoeXp+" • Evolution "+(p.hoeTier+1)+"/18 • Prestige "+p.hoePrestige);

                lines.add("Right-click: menu. Sneak + right-click: till soil.");

                if(tab.equals("hoe")){

                    choices.add(page("Enchantments","hoe_enchants"));choices.add(page("Prestige","hoe_prestige"));

                    choices.add(new Choice("Evolve Hoe","hoechange","evolve","Requires Rank "+Balance.rankName(Math.min(17,p.hoeTier+1))+" and Hoe Level "+((p.hoeTier+1)*5+1),"prisonrankup:harvest_hoe",p.hoeTier<17&&br.com.prisonrankup.equipment.HarvestHoe.level(p)>=(p.hoeTier+1)*5+1&&p.rank>p.hoeTier));

                    choices.add(button("Recover Hoe","hoerecover",""));

                }else if(tab.equals("hoe_enchants")){

                    lines.add("Permanent enchantments. Replant reserves one planting item from the harvest.");

                    choices.add(new Choice(p.autoReplant?"Auto Replant • Owned":"Auto Replant • $100,000","hoechange","replant",p.autoReplant?"Permanent":"Requires $100,000","minecraft:wheat_seeds",!p.autoReplant&&p.money>=100000));

                    choices.add(new Choice(p.hoeAutoSell?"Auto Sell • Owned":"Auto Sell • $100,000","hoechange","autosell",p.hoeAutoSell?"Permanent":"Requires $100,000","minecraft:gold_ingot",!p.hoeAutoSell&&p.money>=100000));

                    for(var enchant:br.com.prisonrankup.farm.HoeEnchants.ALL){String missing=br.com.prisonrankup.farm.HoeEnchants.missing(p,enchant.id());choices.add(new Choice(enchant.name()+" Lv"+br.com.prisonrankup.farm.HoeEnchants.level(p,enchant.id())+"/"+enchant.max()+" • "+br.com.prisonrankup.farm.HoeEnchants.cost(p,enchant.id())+" Tokens","hoeenchant",enchant.id(),(missing.isEmpty()?"":missing+" • ")+enchant.effect(),"minecraft:"+enchant.icon(),missing.isEmpty()));}
                    if(p.hoeAutoSell)choices.add(button(p.hoeAutoSellEnabled?"Disable Auto Sell":"Enable Auto Sell","hoechange","toggle"));choices.add(page("Back to Hoe","hoe"));

                }else{

                    lines.add("Requires Level 100 and final evolution. Reset Hoe XP and evolution; keep every Hoe enchantment.");lines.add("Each Hoe Prestige adds +5% Hoe XP.");

                    choices.add(new Choice("Confirm Hoe Prestige","hoeprestige",Integer.toString(p.hoePrestige),"Keeps Auto Replant and Auto Sell","minecraft:nether_star",p.hoeTier==17&&br.com.prisonrankup.equipment.HarvestHoe.level(p)>=100&&p.hoePrestige<1000));choices.add(page("Back to Hoe","hoe"));

                }

            }

            case "farm_sale" -> {

                title="REVIEW SALE • FARMS";lines.add("Total $"+br.com.prisonrankup.farm.FarmRules.saleValue(p)+" • planting reserve is protected");

                p.farmStock.forEach((id,n)->lines.add(br.com.prisonrankup.farm.CropEconomy.get(id).name()+" ×"+n+" • $"+br.com.prisonrankup.farm.CropEconomy.get(id).sell()+"/item = $"+Balance.multiply(n,br.com.prisonrankup.farm.CropEconomy.get(id).sell(),"Sale")));

                SaleConfirmation.prepare(player,"farm");choices.add(button("Confirm product sale","confirmfarmsell",""));choices.add(page("Back without selling","farms"));

            }

            case "inventory_sale" -> {

                title="SELL ITEMS";lines.add("Choose items in the sale chest, review their total and confirm.");choices.add(button("Open Sell Items","sellitems",""));

            }

            case "automation" -> {

                title="AUTOMATION";lines.add("Auto Pickup is included. Auto Mine: 1 block/s for 2 Tokens.");

                lines.add("Auto Smelt: +20% on stored iron, gold and copper.");lines.add("Your pickaxe is unbreakable and needs no repairs.");

                for(var upgrade:AutomationService.UPGRADES)choices.add(button((p.automations.contains(upgrade.id())?(p.enabledAutomation.contains(upgrade.id())?"Pause ":"Enable "):"Buy ")+upgrade.name()+" • $ "+(p.automations.contains(upgrade.id())?0:upgrade.cost()),p.automations.contains(upgrade.id())?"autotoggle":"autobuy",upgrade.id()));

                choices.add(button("Warp • Farmer","visit","farms"));

            }

            case "spawners" -> {

                title="SPAWNERS • 20 TYPES";lines.add("Buy a physical bundle. Place on your Plot or Island; sneak + right-click to merge matching types.");
                lines.add("Up to 9,999 units per block. Production continues while you are online, in any area.");
                for(var t:br.com.prisonrankup.spawner.SpawnerCatalog.ALL)choices.add(new Choice(t.name()+" Spawner • $"+t.cost(),"page","spawner_"+t.id(),"Rank "+Balance.rankName(t.rank()),t.icon(),true));

            }

            case "boss_trials" -> {
                title="BOSS TRIALS";lines.add("Optional harder battles: more health, alternating shockwaves and stronger loot.");
                lines.add("Unlock Trial 1 after 3 Boss kills, then one tier per 10 kills or Prestige, up to 5.");
                lines.add("Trials 1–3 grant an extra Epic Key; Trials 4–5 grant a Legendary Key. Health is fixed when summoned.");
                lines.add("Selected: "+(p.bossTrialTier==0?"Normal encounters":"Trial "+p.bossTrialTier)+". Applies to your next summon using a normal ticket.");
                choices.add(button("Normal encounters","trial","0"));
                for(int tier=1;tier<=5;tier++)choices.add(new Choice("Trial "+tier+" • "+(tier+1)+"× currency loot","trial",""+tier,"Minimum "+(20+tier*8)+" hits at your sword's starting damage; +"+tier*15+"% boss damage.","minecraft:netherite_sword",tier<=br.com.prisonrankup.boss.BossTrials.unlocked(p)));
            }
            case "boss_odds" -> {title="BOSS CRATE • CHANCES";lines.addAll(br.com.prisonrankup.collection.DeepCrates.odds(p,"boss"));choices.add(page("Back to Crates","crates"));}

            case "traits", "cosmetics" -> {

                title="TRAITS";lines.add("Equip one collected trait. Its appearance and bonuses stay active together.");

                lines.add("Active bonus: +"+CollectionRules.traitBonus(p,"money")+"% Money / Tokens, +"+CollectionRules.traitBonus(p,"xp")+"% XP.");

                lines.add("Equipped cosmetic: "+(p.activeCosmetic.isEmpty()?"none":br.com.prisonrankup.collection.Cosmetics.get(p.activeCosmetic).name()));

                choices.add(button("Unequip cosmetic","cosmetic",""));

                int completed=br.com.prisonrankup.collection.TraitMilestones.completed(p);
                lines.add("Complete Contracts to earn traits: "+completed+" completed. Rare styles can also drop from crates.");
                for(int tier=0;tier<6;tier++)if(!p.cosmetics.contains("aura_"+tier)){int target=br.com.prisonrankup.collection.TraitMilestones.TARGETS[tier];choices.add(new Choice("Unlock "+br.com.prisonrankup.collection.Cosmetics.get("aura_"+tier).name(),"traitclaim",""+tier,completed+" / "+target+" Contracts • +"+(tier+1)*2+"% Money / Tokens, +"+(tier+1)+"% XP","minecraft:heart_of_the_sea",completed>=target));}
                choices.add(page("View Contracts","contracts"));
                for(String id:p.cosmetics)choices.add(button("Equip "+br.com.prisonrankup.collection.Cosmetics.get(id).name(),"cosmetic",id));

            }

            case "rebirth" -> {

                title="REBIRTH";lines.add("Rebirths: "+p.rebirths+" • Money / Tokens +"+7*p.rebirths+"% • XP +"+5*p.rebirths+"%");

                lines.add("Reset: Rank to A and ALL Money to $0. Everything else is kept.");

                lines.add("Each Rebirth adds +7% Money, +7% Tokens and +5% XP.");

                if(p.rebirths<Rebirth.MAX){long cost=Rebirth.cost(p.rebirths);lines.add("Required balance: $"+cost);choices.add(new Choice("Confirm Rebirth • $"+cost,"rebirth",Integer.toString(p.rebirths),"All Money and current Rank will be reset", "minecraft:totem_of_undying",p.money>=cost));}

            }

            case "mapstatus" -> {title="MAP UPDATE";lines.addAll(br.com.prisonrankup.world.PrisonWorld.mapUpdateStatus(player.level().getServer()));}

            case "help" -> {

                title = "GUIDE"; lines.add("Right-click your Nether Star for the menu. H toggles the HUD.");

                lines.add("/sell sells resources; /rankup advances; /plot returns to your base.");

                lines.add("Use /boss summon in the arena and /boss loot near your chest.");

                lines.add("No cheats required. Back up your world before updating.");

                choices.add(button("Current Mine", "mine", "")); choices.add(button("Spawn", "spawn", ""));

            }

            default -> {

                if(tab.startsWith("plot_delete_")){int id=Integer.parseInt(tab.substring(12));if(!PlotPurchases.owns(p,id))throw new IllegalArgumentException("You do not own this Plot.");title="DELETE PLOT #"+id;lines.add("Permanently remove this Plot and ALL blocks and stored items inside it.");lines.add("No refund. Your Island, other Plots and equipment are kept.");choices.add(new Choice("Confirm permanent deletion","deleteplot",Integer.toString(id),"This cannot be undone","minecraft:barrier",true));choices.add(page("Cancel","plots"));}
                else if(tab.startsWith("crop_")){

                    String id=tab.substring(5);var c=br.com.prisonrankup.farm.CropEconomy.get(id);int lv=br.com.prisonrankup.farm.CropUpgrades.level(p,id);long cost=br.com.prisonrankup.farm.CropUpgrades.cost(p,id);title="FARMER • "+c.name();

                    lines.add("Requires Rank "+Balance.rankName(c.rank())+" • Buy $"+c.buy()+" • Sell produce $"+c.sell()+" each");lines.add("Growth Level "+lv+"/50 • +"+(br.com.prisonrankup.farm.CropUpgrades.speed(p,id)-100)+"% speed • +7% per upgrade");

                    if(p.rank<c.rank())lines.add("Locked: Requires Rank "+Balance.rankName(c.rank()));

                    choices.add(new Choice("Buy Planting Item • $"+c.buy(),"cropbuy",id,"One planting item",c.seed(),p.rank>=c.rank()&&p.money>=c.buy()));
                    choices.add(new Choice("Buy 64 • $"+c.buy()*64,"cropbuy64",c.id(),"64 planting items • $"+c.buy()+" each",c.seed(),p.rank>=c.rank()&&p.money>=c.buy()*64));

                    choices.add(new Choice("Upgrade Growth • $"+cost,"cropupgrade",id,lv==50?"Maximum level":"Next: +"+(7*lv)+"% growth speed","minecraft:bone_meal",lv<50&&p.rank>=c.rank()&&p.money>=cost));

                }else if(tab.startsWith("shop_")){

                    choices.add(page("Back to Categories","shop"));

                    String category=tab.substring(5);title="SHOP • "+category.toUpperCase(Locale.ROOT);lines.add("Choose an item. Quantities and total prices are shown below.");

                    for(var offer:ShopService.shopOffers(category))choices.add(new Choice(offer.name()+" • $"+offer.price(),"offer",offer.id(),ShopService.details(offer),net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(offer.item().get()).toString(),ShopService.allowed(p,offer.id())));

                }else if(tab.startsWith("farm_")){

                    String id=tab.substring(5);var c=br.com.prisonrankup.farm.CropEconomy.get(id);int lv=p.farmLevels.getOrDefault(id,0);title="FARM • "+c.name();

                    lines.add(br.com.prisonrankup.farm.FarmRules.farmState(p,id)+" • "+br.com.prisonrankup.farm.CropEconomy.requirement(id));

                    lines.add("Cycle: "+c.seconds()+"s • progress "+p.farmProgress.getOrDefault(id,0)*100/1200+"%");

                    lines.add("Net production: "+br.com.prisonrankup.farm.CropEconomy.netYield(p,id)+" • replanting reserve kept before sales");

                    lines.add("Upgrade: +10% base production/level • sell $"+c.sell()+"/item");

                    lines.add("Stock "+p.farmStock.getOrDefault(id,0L)+"/"+br.com.prisonrankup.farm.FarmRules.capacity(p)+" • seeds "+p.farmSeeds.getOrDefault(id,0));

                    choices.add(button("Visit your Plot","plot",""));

                    choices.add(new Choice(lv==0?"Install crop bed + seeds":"Upgrade Farm Lv"+(lv+1),"farm",id,"$"+br.com.prisonrankup.farm.FarmRules.upgradeCost(p,id)+" • "+br.com.prisonrankup.farm.CropEconomy.requirement(id),c.product(),br.com.prisonrankup.farm.CropEconomy.unlocked(p,id)));

                    if(lv>0){choices.add(button("Plant from reserve","farmplant",id));choices.add(button("Harvest mature beds","harvest",""));int n=br.com.prisonrankup.farm.CropEconomy.seedCount(id);choices.add(new Choice("Buy planting reserve ×"+n,"farmseed",id,n+" × $"+c.buy()+" = $"+n*c.buy(),c.seed(),true));choices.add(button("Open storage","farmstorage",id));}

                    choices.add(page("Review sale","farm_sale"));choices.add(page("All Farms","farms"));

                }else if(tab.startsWith("machine_")){

                    String id=tab.substring(8);var m=br.com.prisonrankup.farm.MachineCatalog.get(id);int lv=p.machineLevels.getOrDefault(id,0);title="MACHINE • "+m.name();

                    lines.add(m.function());lines.add("Area: your loaded Plot farm modules");

                    lines.add("Speed: "+(id.equals("auto_farmer")?"replant every 1s; +"+5*Math.max(1,lv)+"% growth":id.equals("sell_chest")?64*Math.max(1,lv)+" items/s":Math.max(1,lv)+(id.equals("collector")?" stacks/s":" modules/s")));

                    lines.add("Capacity per crop: "+br.com.prisonrankup.farm.FarmRules.capacity(p)+" • separate seed reserve");lines.add(p.machineStates.getOrDefault(id,"Not installed"));

                    lines.add(br.com.prisonrankup.farm.MachineCatalog.requirements(id)+" • Plot 2");

                    choices.add(new Choice(lv==0?"Craft Machine":"Upgrade to Lv"+(lv+1),"machine",id,"$"+br.com.prisonrankup.farm.MachineCatalog.cost(p,id)+" • iron "+m.iron()*(lv+1)+" • essence "+m.essence()*(lv+1),"minecraft:hopper",lv<5&&br.com.prisonrankup.farm.MachineCatalog.progression(p,id)));

                    if(lv>0)choices.add(button(p.machineEnabled.contains(id)?"Pause Machine":"Enable Machine","machinetoggle",id));choices.add(page("Back to Farms","farms"));

                }else if(tab.startsWith("crate_")) {

                    String id=tab.substring(6);int keys=br.com.prisonrankup.collection.PhysicalKeys.available(player,id);title=br.com.prisonrankup.collection.DeepCrates.name(id)+" Crate";

                    lines.add("Available Keys: "+keys);lines.add("Money, Tokens and XP rewards scale with your highest Rank. Duplicate pets become Shards.");
                    lines.add("Guaranteed Keys: Contracts (5th Epic / 10th Legendary), Boss Trials, or combine 5 lower Keys.");

                    if(!p.lastLoot.isEmpty())lines.add("Last reward: "+p.lastLoot);

                    choices.add(new Choice("Open Crate","crate",id,"Consumes 1 "+br.com.prisonrankup.collection.DeepCrates.name(id)+" Key",br.com.prisonrankup.collection.PhysicalKeys.icon(id),keys>0));

                    choices.add(page("View Rewards & Chances","odds_"+id));

                    if(!id.equals("boss"))choices.add(new Choice("Buy Key • $"+br.com.prisonrankup.collection.DeepCrates.keyPrice(p,id),"buykey",id,"Price scales with rewards and Money bonuses. Requires Rank "+Balance.rankName(CollectionRules.configuration().ranks[CollectionRules.tier(id)]),"minecraft:gold_ingot",p.money>=br.com.prisonrankup.collection.DeepCrates.keyPrice(p,id)&&p.rank>=CollectionRules.configuration().ranks[CollectionRules.tier(id)]));

                    else choices.add(page("Earn from Quests and Bosses","quests"));
                    if(id.equals("common")||id.equals("epic"))choices.add(new Choice("Combine 5 → 1 "+(id.equals("common")?"Epic":"Legendary")+" Key","keyexchange",id,"Consumes 5 matching Keys; no random roll.","minecraft:anvil",keys>=5));

                }

                else if(tab.startsWith("adopt_")) {

                    String id=tab.substring(6);var k=br.com.prisonrankup.collection.PetCatalog.get(id);title=k.name();lines.add("Specialty: "+k.benefit());

                    for(int r=0;r<6;r++){var sample=new br.com.prisonrankup.collection.PetData(id,r);long price=br.com.prisonrankup.collection.PetCatalog.price(id,r);choices.add(new Choice(CollectionRules.RARITIES[r]+" • +"+br.com.prisonrankup.collection.PetCatalog.bonus(sample)+"%","buypet",id+":"+r,"$"+price+" • Rank "+Balance.rankName(br.com.prisonrankup.collection.PetCatalog.rank(id,r))+" / P"+br.com.prisonrankup.collection.PetCatalog.prestige(r),br.com.prisonrankup.collection.PetCatalog.icon(k.id(),r),p.pets.stream().noneMatch(pet->pet.kind.equals(id))&&p.money>=price&&br.com.prisonrankup.collection.PetCatalog.unlocked(p,id,r)));}

                }

                else if(tab.startsWith("pet_release_")) {
                    var pet=br.com.prisonrankup.collection.PetCare.get(p,tab.substring(12));title="RELEASE COMPANION?";
                    lines.add(pet.name());lines.add("This permanently removes this companion and returns "+br.com.prisonrankup.collection.PetCare.releaseValue(pet)+" Pet Shards.");
                    lines.add("Existing duplicates are kept until you choose to release or fuse them.");
                    choices.add(new Choice("Confirm release","petrelease",pet.id,"This cannot be undone.","minecraft:barrier",!pet.equipped));choices.add(page("Keep companion","pet_"+pet.id));
                }
                else if(tab.startsWith("pet_")) {

                    String petId=tab.substring(4);var pet=p.pets.stream().filter(v->v.id.equals(petId)).findFirst().orElseThrow(()->new IllegalArgumentException("Pet not found."));title=pet.name();

                    lines.add(br.com.prisonrankup.collection.PetCatalog.description(pet));lines.add("XP: "+pet.xp+" • +1 per block mined while equipped");

                    lines.add("Slots: "+p.pets.stream().filter(v->v.equipped).count()+" / "+CollectionRules.slots(p));

                    choices.add(button((pet.equipped?"Unequip":"Equip")+" companion","pet",pet.id));
                    long cost=br.com.prisonrankup.collection.PetCare.upgradeCost(pet);lines.add("Pet Shards: "+p.petShards+" • earn from duplicate crate pets or release unused pets.");
                    choices.add(new Choice(pet.rarity==5?"Divine • maximum rarity":"Upgrade rarity • "+cost+" Shards","petupgrade",pet.id,"Keeps identity, XP and equipped status. No Prestige requirement.","minecraft:amethyst_shard",pet.rarity<5&&p.petShards>=cost));
                    choices.add(new Choice("Fuse 3 matching companions","fusion",pet.id,"Requires 3 unequipped companions of this species/rarity and "+500L*(pet.rarity+1)*(pet.rarity+1)+" Tokens.","minecraft:anvil",!pet.equipped&&pet.rarity<5&&p.pets.stream().filter(v->!v.equipped&&v.kind.equals(pet.kind)&&v.rarity==pet.rarity).count()>=3));
                    choices.add(new Choice("Release companion…","page","pet_release_"+pet.id,"Review before removing; returns Pet Shards.","minecraft:oak_door",!pet.equipped));

                }

                else if(tab.startsWith("boss_")){

                    var kind=br.com.prisonrankup.boss.BossCatalog.get(tab.substring(5));title=kind.name()+" • "+kind.rarity();

                    lines.add("Requires Rank "+Balance.rankName(kind.rank())+" / Prestige "+kind.prestige()+" • Health "+kind.health());

                    lines.add("Recommended sword: "+br.com.prisonrankup.equipment.EquipmentRules.SWORDS[kind.swordTier()]+" Lv"+kind.swordLevel()+". Damage comes from your actual sword stats.");

                    lines.add("Normal Boss attack: "+kind.damage()+" / 4s.");

                    lines.add("Loot: $"+kind.money()+" / T"+kind.tokens()+" / G"+kind.gems()+" / essence "+kind.essence());

                    lines.add("+1 "+kind.spawner()+" Spawner and Boss Key. The next Ticket is a one-time first-clear reward.");
                    lines.add("Later bosses and Trials also grant Epic or Legendary Keys. Boss Crates no longer roll tickets by default.");

                    lines.add("Use this Boss Ticket inside your arena. Selected difficulty: "+(p.bossTrialTier==0?"Normal":"Trial "+p.bossTrialTier));
                    long price=br.com.prisonrankup.boss.BossTrials.ticketPrice(kind);
                    choices.add(new Choice("Buy Ticket • $"+price,"buyticket",kind.id(),"Requires this Boss's Rank and Prestige.",br.com.prisonrankup.boss.BossCatalog.ticketId(kind),br.com.prisonrankup.boss.BossCatalog.unlocked(p,kind)&&p.money>=price));
                    choices.add(new Choice("Exchange up to 64 spare Tickets","recycletickets",kind.id(),"Receive "+br.com.prisonrankup.boss.BossTrials.ticketTokens(kind)+" Tokens per matching ticket, plus bonuses. Consumes tickets from your inventory.","minecraft:lapis_lazuli",player.getInventory().getNonEquipmentItems().stream().anyMatch(v->v.is(br.com.prisonrankup.boss.BossManager.ticket(kind.id())))));
                    choices.add(page("Choose Trial difficulty","boss_trials"));

                }

                else if(tab.startsWith("generator_")) {
                    String id=tab.substring(10);var stack=br.com.prisonrankup.spawner.PlacedSpawners.require(player,id);var t=br.com.prisonrankup.spawner.SpawnerCatalog.get(stack.type);
                    title=t.name().toUpperCase()+" SPAWNER ×"+stack.count;
                    lines.add((stack.enabled?"ON":"OFF")+" • "+String.format(java.util.Locale.ROOT,"%.3f",br.com.prisonrankup.spawner.SpawnerCatalog.effectiveRate(p,stack)/1000D)+" drops / second • stock "+stack.stock+" / 2,000,000");
                    lines.add("Drop: "+t.drop().replace("minecraft:","")+" • sale $"+t.dropPrice()+" each. Matching active spawners share diminishing returns. All spawner sales: +"+Balance.moneyBonusPercent(p)+"% Money, including newly collected drops.");
                    choices.add(button("Collect drops • "+stack.stock,"generatorcollect",id));
                    choices.add(new Choice("Sell stored drops • $"+Balance.earningsValue(p,Balance.multiply(stack.stock,t.dropPrice(),"Spawner sale")),"generatorsell",id,"One manual sale; Auto Sell remains a separate permanent upgrade.","minecraft:gold_ingot",stack.stock>0));
                    choices.add(button(stack.enabled?"Pause production":"Start production","generatortoggle",id));
                    choices.add(new Choice(p.spawnerAutoSell.contains(stack.type)?(stack.autoSell?"Disable Auto Sell":"Enable Auto Sell"):"Buy Auto Sell • $"+t.autoSellCost(),"generatorautosell",id,"Permanent for all your "+t.name()+" spawners","minecraft:emerald",p.spawnerAutoSell.contains(stack.type)||p.money>=t.autoSellCost()));
                    choices.add(button("Pick up this Spawner bundle","generatorremove",id));
                    choices.add(new Choice("Open Drop Storage","page","drop_storage","Picking up a spawner keeps its drops here, never in an automatic delivery queue.","minecraft:barrel",true));
                }
                else if(tab.startsWith("stored_drop_")){
                    var type=br.com.prisonrankup.spawner.SpawnerCatalog.get(tab.substring(12));long count=br.com.prisonrankup.spawner.SpawnerStorage.amount(p,type.drop());
                    title=type.name().toUpperCase()+" • STORED DROPS";lines.add("Stored: "+count+" • base $"+type.dropPrice()+" each");lines.add("Sell here: +"+Balance.moneyBonusPercent(p)+"% Money; newly withdrawn drops keep this bonus in Sell Items.");
                    choices.add(new Choice("Withdraw up to 64","withdrawdropstack",type.id(),"Only available inventory space is used; nothing is queued.",type.drop(),count>0));
                    choices.add(new Choice("Fill available inventory space","withdrawdrops",type.id(),"Remaining drops stay in Drop Storage.","minecraft:chest",count>0));
                    choices.add(new Choice("Sell stored drops • $"+br.com.prisonrankup.spawner.SpawnerStorage.saleValue(p,type.drop()),"sellstoreddrops",type.id(),"Sell this stored drop type directly.","minecraft:gold_ingot",count>0));
                    choices.add(page("Back to Drop Storage","drop_storage"));
                }
                else if(tab.startsWith("spawner_")) {
                    var t=br.com.prisonrankup.spawner.SpawnerCatalog.get(tab.substring(8));title=t.name().toUpperCase()+" SPAWNER";
                    lines.add("Rank "+Balance.rankName(t.rank())+" • $"+t.cost()+" • produces "+String.format(java.util.Locale.ROOT,"%.3f",t.milliRate()/1000D)+" drops / second per single unit.");
                    lines.add("Drop: "+t.drop().replace("minecraft:","")+" • sells for $"+t.dropPrice()+" each. Collect drops or buy Auto Sell at the placed block.");
                    lines.add("Bundles hold up to 9,999 matching units. Right-click the placed block to manage it.");
                    lines.add("Passive support income. Splitting matching spawners into more blocks does not increase total production.");
                    choices.add(new Choice("Buy "+t.name()+" Spawner • $"+t.cost(),"buyspawner",t.id(),"Requires Rank "+Balance.rankName(t.rank()),t.icon(),p.rank>=t.rank()&&p.money>=t.cost()));
                    choices.add(new Choice("Buy 1 Pack • 64 Spawners • $"+t.cost()*64,"buyspawnerpack",t.id(),"Requires Rank "+Balance.rankName(t.rank())+" • contains 64 matching units",t.icon(),p.rank>=t.rank()&&p.money>=t.cost()*64));
                    choices.add(page("Back to Spawner Types","spawners"));
                }

                else if(tab.startsWith("enchant_")) {

                    String id=tab.substring(8);var e=Balance.ENCHANTS.get(id);if(e==null)throw new IllegalArgumentException("Invalid enchantment.");

                    int lv=p.enchants.getOrDefault(id,0);title=e.name()+" • "+lv+"/"+e.maxLevel();lines.add(EnchantDescriptions.effect(id));

                    lines.add("Current: "+EnchantDescriptions.activation(id,lv));

                    if(lv<e.maxLevel())lines.add("Next: "+EnchantDescriptions.activation(id,lv+1));lines.add("Requires Rank "+Balance.rankName(e.requiredRank())+" / P"+e.requiredPrestige());

                    lines.addAll(EnchantRequirements.missing(p,id));

                    if(lv<e.maxLevel())choices.add(new Choice("Buy Level "+(lv+1)+" • T"+Balance.enchantCost(id,lv),"enchant",id,EnchantRequirements.description(p,id),"minecraft:enchanted_book",EnchantRequirements.missing(p,id).isEmpty()));

                    String parent=MenuNavigation.back(player.getUUID(),tab);
                    choices.add(page(parent.equals("pickaxe_skills")?"Back to Abilities":"Back to Enchantments",parent));

                }

                else if(tab.startsWith("odds_")) { title="CHANCES • "+br.com.prisonrankup.collection.DeepCrates.name(tab.substring(5)); for(String line:String.join(" | ",br.com.prisonrankup.collection.DeepCrates.odds(p,tab.substring(5))).split(" \\| "))lines.add(line); }

                else { title="IN DEVELOPMENT"; lines.add("This system is not available in this alpha yet."); }

            }

        }

        return new View(tab, title, lines, choices, Balance.rankName(p.rank), p.prestige,p.money,p.tokens,p.gems,

            Balance.pickaxeLevel(p), Balance.usedCapacity(p), Balance.capacity(p), Balance.rankCost(p.rank,p.prestige),p.pickaxeXp,

            br.com.prisonrankup.equipment.EquipmentExperience.threshold(Balance.pickaxeLevel(p),false),br.com.prisonrankup.equipment.EquipmentExperience.threshold(Balance.pickaxeLevel(p)+1,false),objective(p),presentation(player,p,tab),p.lastLoot,p.cratesOpened);

    }

    private static Display presentation(ServerPlayer player,PlayerProfile p,String tab) {
        if(tab.startsWith("hoe")){int lv=br.com.prisonrankup.equipment.HarvestHoe.level(p);return new Display("prisonrankup:harvest_hoe",p.hoeTier+(p.hoePrestige>0?18:0),br.com.prisonrankup.equipment.EquipmentRules.rarity(p.hoeTier),lv,p.hoePrestige,p.hoeXp,20L*(lv-1)*(lv-1),20L*lv*lv,"XP: harvest mature crops with your hoe");}

        if(tab.startsWith("sword")&&!tab.equals("swords")) {

            var sword=br.com.prisonrankup.equipment.EquipmentItems.held(player);

            if(sword!=null){int lv=br.com.prisonrankup.equipment.EquipmentRules.swordLevel(sword);return new Display("prisonrankup:"+br.com.prisonrankup.equipment.EquipmentRules.SWORDS[sword.tier],sword.tier+(sword.prestige>0?18:0),br.com.prisonrankup.equipment.EquipmentRules.rarity(sword.tier),lv,sword.prestige,sword.xp,br.com.prisonrankup.equipment.EquipmentExperience.threshold(lv,true),br.com.prisonrankup.equipment.EquipmentExperience.threshold(lv+1,true),"XP: fight mobs and Bosses");}

        }

        if(tab.startsWith("pickaxe")||tab.startsWith("enchant")) {

            int lv=Balance.pickaxeLevel(p);return new Display("prisonrankup:prison_pickaxe",p.pickaxeTier+(p.pickaxePrestige>0?18:0),br.com.prisonrankup.equipment.EquipmentRules.rarity(p.pickaxeTier),lv,p.pickaxePrestige,p.pickaxeXp,br.com.prisonrankup.equipment.EquipmentExperience.threshold(lv,false),br.com.prisonrankup.equipment.EquipmentExperience.threshold(lv+1,false),"XP: mine blocks in mines");

        }

        if(tab.startsWith("crate_"))return new Display("minecraft:ender_chest",0,tab.substring(6),0,0,0,0,0,"Use a Key to open");

        return null;

    }

}
