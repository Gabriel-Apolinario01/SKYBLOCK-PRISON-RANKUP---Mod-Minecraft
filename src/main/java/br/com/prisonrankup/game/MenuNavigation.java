package br.com.prisonrankup.game;

import java.util.*;

/** Server-authoritative Back targets, including the tab that opened a tool detail page. */
public final class MenuNavigation {
    private static final Map<UUID,String> ROOTS=new HashMap<>();
    private static final Map<UUID,String> PAGES=new HashMap<>();
    private static final Map<UUID,String> ENCHANT_PARENTS=new HashMap<>();
    private static final Map<UUID,String> HELP_PARENTS=new HashMap<>();
    public static void npc(UUID player,String page){clear(player);ROOTS.put(player,page);}
    public static void clear(UUID player){ROOTS.remove(player);PAGES.remove(player);ENCHANT_PARENTS.remove(player);HELP_PARENTS.remove(player);}
    public static void opened(UUID player,String page){
        String previous=PAGES.put(player,page);
        if(isTool(page))ROOTS.remove(player);
        if(page.startsWith("enchant_")){
            if("enchants".equals(previous)||"pickaxe_skills".equals(previous))ENCHANT_PARENTS.put(player,previous);
            else if(previous==null||!previous.startsWith("enchant_"))ENCHANT_PARENTS.put(player,"enchants");
        }
        if(page.equals("help")&&isTool(previous))HELP_PARENTS.put(player,previous);
        else if(!page.equals("help"))HELP_PARENTS.remove(player);
    }
    private static boolean isTool(String page){
        return page!=null&&(page.equals("enchants")||page.startsWith("enchant_")||page.equals("pickaxe")||page.startsWith("pickaxe_")||page.equals("sword")||page.startsWith("sword_")||page.equals("hoe")||page.startsWith("hoe_"));
    }
    public static String back(UUID player,String page){
        if(page.startsWith("enchant_"))return ENCHANT_PARENTS.getOrDefault(player,"enchants");
        if(page.equals("enchants")||page.startsWith("pickaxe_"))return "pickaxe";
        if(page.startsWith("sword_"))return "sword";
        if(page.startsWith("hoe_"))return "hoe";
        if(page.equals("pickaxe")||page.equals("sword")||page.equals("hoe"))return "home";
        if(page.equals("help")&&HELP_PARENTS.containsKey(player))return HELP_PARENTS.get(player);
        if(page.startsWith("quest_")||page.equals("achievements"))return "quests";
        if(page.equals("contracts"))return "quests";
        if(page.startsWith("stored_drop_"))return "drop_storage";
        if(page.equals("drop_storage"))return "sell";
        if(page.startsWith("generator_"))return page;
        if(page.startsWith("spawner_"))return "spawners";
        if(page.startsWith("crop_")||page.startsWith("farm_")||page.startsWith("machine_"))return "farms";
        if(page.startsWith("shop_"))return "shop";
        if(page.startsWith("adopt_"))return "pet_shop";
        if(page.startsWith("pet_release_"))return "pet_"+page.substring(12);
        if(page.startsWith("pet_")&&!page.equals("pet_shop"))return "pets";
        if(page.startsWith("crate_")||page.startsWith("odds_")||page.equals("boss_odds"))return "crates";
        if(page.startsWith("boss_"))return "bosses";
        if(page.startsWith("plot_delete")||page.equals("plot_deletions"))return "plots";
        if(page.equals("plot_warps"))return "warps";
        return ROOTS.getOrDefault(player,"home");
    }
}
