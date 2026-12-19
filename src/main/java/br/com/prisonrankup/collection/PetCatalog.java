package br.com.prisonrankup.collection;

import java.util.*;
import br.com.prisonrankup.core.*;

public final class PetCatalog {
    public record Kind(String id,String name,String benefit,int baseBonus,long price,int rank,String icon) {}
    public static final List<Kind> ALL=List.of(
        new Kind("xp","Apprentice Owl","Pickaxe XP",15,3000,0,"experience_bottle"),
        new Kind("farms","Grove Spirit","farm production",18,20000,1,"wheat"),
        new Kind("backpack","Miner's Mule","Backpack capacity",25,100000,3,"chest"),
        new Kind("mining","Burrowing Mole","mining speed",12,180000,4,"iron_pickaxe"),
        new Kind("money","Golden Golem","sale value",18,300000,5,"gold_ingot"),
        new Kind("tokens","Token Fairy","mining Tokens",15,550000,6,"lapis_lazuli"),
        new Kind("combat","Guardian Wolf","Sword XP",20,900000,7,"iron_sword"),
        new Kind("fortune","Prospector Fox","mined resources",10,1500000,9,"raw_gold"),
        new Kind("luck","Lucky Cat","rare reward chance",12,3000000,12,"rabbit_foot"),
        new Kind("gems","Living Crystal","Gem frequency",8,8000000,16,"amethyst_shard"),
        new Kind("grove_wisp","Grove Wisp","farm production",22,0,4,"flowering_azalea"),
        new Kind("astral_drake","Astral Drake","mining resources",15,0,12,"dragon_breath"),
        new Kind("battle_raven","Battle Raven","Sword XP",25,0,3,"feather"));
    public static String specialty(String id){return switch(id){case "grove_wisp"->"farms";case "astral_drake"->"fortune";case "battle_raven"->"combat";default->id;};}
    public static Kind get(String id){return ALL.stream().filter(k->k.id.equals(id)).findFirst().orElseThrow(()->new IllegalArgumentException("Unknown pet."));}
    public static int model(String id,int rarity){if(rarity<0||rarity>5)throw new IllegalArgumentException("Invalid pet rarity.");return ALL.indexOf(get(id))*6+rarity;}
    public static String icon(String id,int rarity){return "pet:"+id+":"+rarity;}
    public static int bonus(PetData pet){return Math.min(60,get(pet.kind).baseBonus*new int[]{1,2,3,4,6,8}[pet.rarity]+(pet.level()-1)/10);}
    public static long price(String id,int rarity){if(rarity<0||rarity>5)throw new IllegalArgumentException("Invalid rarity.");return get(id).price*new long[]{1,5,20,80,300,1000}[rarity];}
    public static int rank(String id,int rarity){return Math.min(Ranks.LAST,get(id).rank+rarity*4);}
    public static int prestige(int rarity){return Math.max(0,rarity-3);}
    public static boolean unlocked(PlayerProfile p,String id,int rarity){return get(id).price>0&&p.rank>=rank(id,rarity)&&p.prestige>=prestige(rarity);}
    public static String description(PetData p){int current=bonus(p);var next=new PetData(p.kind,p.rarity);next.xp=Math.min(49500,(p.level()/10+1)*5000);return get(p.kind).benefit+": +"+current+"% | next milestone Lv"+next.level()+": +"+bonus(next)+"%";}
}
