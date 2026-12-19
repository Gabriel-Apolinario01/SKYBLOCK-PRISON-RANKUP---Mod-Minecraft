package br.com.prisonrankup.game;

public final class EnchantDescriptions {
    public static String effect(String id){return switch(id){
        case "miner_wisdom"->"+1% Pickaxe XP per level. Fractions carry over.";
        case "vein_study"->"Chance to earn +3 XP from a mined block. Cannot trigger itself.";
        case "efficiency"->"+0.35 mining speed per level. No durability loss.";
        case "fortune"->"+2% resources per level, limited by Backpack space.";
        case "money_finder"->"+5% sale value per level.";
        case "token_finder"->"+10% Tokens per level. Fractional gains carry over.";
        case "tokenator"->"+10% Tokens per level, added to Token Finder.";
        case "key_finder"->"Reduces the guaranteed Basic Key interval by 40 blocks/level.";
        case "key_greed"->"Reduces the guaranteed Basic Key interval by 10 blocks/level.";
        case "gem_finder"->"Reduces the guaranteed Gem interval by 20 blocks/level.";
        case "explosive"->"Breaks a radius-2 sphere inside the mine without damaging players.";
        case "jackhammer"->"Breaks one full vertical mine column.";
        case "layer_breaker"->"Breaks one full horizontal mine layer.";
        case "slicer"->"Cuts a vertical mine slice along the Z axis.";
        case "meteor"->"Breaks a radius-3 sphere centered two blocks above.";
        case "laser"->"Cuts a two-block-high line along the X axis.";
        case "zeus"->"Breaks three parallel vertical columns.";
        case "nuke"->"Breaks the mine, limited by Backpack capacity and processing budget.";
        case "dragon_burst"->"Mines a widening cone in front of you.";
        case "coin_storm"->"Chance to earn bonus Money: 10 times the base block value.";
        case "lucky_miner"->"Chance to find 1 extra Gem during manual mining.";
        case "ore_magnet"->"Pulls a cross of nearby mine blocks into your Backpack.";
        case "auto_sell"->"Automatically sells when the Backpack is full.";
        default->"Unknown effect.";};}
    public static boolean passive(String id){return java.util.Set.of("miner_wisdom","efficiency","fortune","money_finder","token_finder","tokenator","key_finder","key_greed","gem_finder","auto_sell").contains(id);}
    public static int chance(String id,int level){return level==0?0:id.equals("vein_study")?50+5*(level-1):50+10*(level-1);}
    public static String activation(String id,int level){
        return switch(id){
            case "miner_wisdom"->"XP bonus: +"+level+"%";
            case "efficiency"->String.format(java.util.Locale.US,"Speed: +%.2f",level*.35);
            case "fortune"->"Resources: +"+level*2+"%";
            case "money_finder"->"Sale value: +"+level*5+"%";
            case "token_finder"->"Tokens: +"+level*10+"%";
            case "tokenator"->"Tokens: +"+level*10+"%";
            case "key_finder"->"Guaranteed Key every "+Math.max(100,1000-level*40)+" blocks (before other bonuses)";
            case "key_greed"->"Key interval: -"+level*10+" blocks";
            case "gem_finder"->"Guaranteed Gem every "+Math.max(100,500-level*20)+" blocks (before pets)";
            case "auto_sell"->level>0?"Auto Sell enabled":"Auto Sell disabled";
            default->String.format(java.util.Locale.US,"Chance %.2f%% | %s",chance(id,level)/100D,id.equals("vein_study")?"+3 XP; no cooldown":("cooldown "+(id.equals("nuke")?60:5)+"s"));
        };
    }
}
