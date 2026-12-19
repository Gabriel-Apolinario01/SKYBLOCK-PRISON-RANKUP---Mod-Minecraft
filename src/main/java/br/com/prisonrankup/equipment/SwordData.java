package br.com.prisonrankup.equipment;

public final class SwordData {
    public String id=java.util.UUID.randomUUID().toString();
    public int tier;
    public long xp;
    public int xpFraction;
    public int prestige;
    public long kills;
    public int skill;
    public java.util.Map<String,Integer> enchants=new java.util.LinkedHashMap<>();
    public void validate(){if(enchants==null)throw new IllegalArgumentException("Sword enchantments missing.");for(var e:enchants.entrySet()){var rule=SwordEnchants.get(e.getKey());if(e.getValue()==null||e.getValue()<1||e.getValue()>rule.max())throw new IllegalArgumentException("Invalid enchantment level.");}java.util.UUID.fromString(id);if(xpFraction<0||xpFraction>=100||tier<0||tier>17||prestige<0||prestige>20||skill<0||skill>10)throw new IllegalArgumentException("Invalid sword.");br.com.prisonrankup.core.Balance.requireAmount(xp,"Sword XP");br.com.prisonrankup.core.Balance.requireAmount(kills,"Sword kills");}
}
