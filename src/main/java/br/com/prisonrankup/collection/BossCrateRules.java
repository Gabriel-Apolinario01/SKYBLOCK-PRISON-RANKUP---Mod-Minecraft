package br.com.prisonrankup.collection;

import br.com.prisonrankup.core.*;
import java.util.*;

public final class BossCrateRules {
    public static final String[] REWARDS={"ticket","spawner","sword","pet","gems","tokens","money","essence"};
    public static final class Config {
        public int[] weights={40,20,5,5,10,10,5,5};
        public void validate(){if(weights==null||weights.length!=8)throw new IllegalArgumentException("Boss Crate requires eight weights.");for(int w:weights)if(w<1||w>10000)throw new IllegalArgumentException("Boss Crate weight must be 1..10000.");}
    }
    private static Config config=new Config();
    public static void install(Config c){if(c==null)throw new IllegalArgumentException("Missing Boss Crate configuration.");c.validate();var copy=new Config();copy.weights=c.weights.clone();config=copy;}
    public static String chances(){int sum=Arrays.stream(config.weights).sum();var lines=new ArrayList<String>();for(int i=0;i<8;i++)lines.add(REWARDS[i]+": "+String.format(Locale.ROOT,"%.1f%%",100.0*config.weights[i]/sum));return String.join(" | ",lines);}
    public static String open(PlayerProfile p,Random random) {
        p.validate();int keys=p.keys.getOrDefault("boss",0);if(keys<1)throw new IllegalArgumentException("Requires a Boss Key. Earn one from Bosses or First Miner.");
        if(p.pets.size()>=256)throw new IllegalArgumentException("Your pet collection is full.");
        long opened=Balance.add(p.cratesOpened,1,"Crates");int roll=random.nextInt(Arrays.stream(config.weights).sum()),index=0;while(roll>=config.weights[index])roll-=config.weights[index++];
        var available=br.com.prisonrankup.boss.BossCatalog.ALL.stream().filter(k->br.com.prisonrankup.boss.BossCatalog.unlocked(p,k)).toList();
        var kind=available.isEmpty()?br.com.prisonrankup.boss.BossCatalog.get("goblin"):available.get(random.nextInt(available.size()));
        String reward=REWARDS[index],item=reward.equals("ticket")?br.com.prisonrankup.boss.BossCatalog.ticketId(kind):"prisonrankup:"+br.com.prisonrankup.equipment.EquipmentRules.SWORDS[kind.swordTier()];
        int pending=p.pendingItems.getOrDefault(item,0),spawners=p.spawnerItems.getOrDefault(kind.spawner(),0);
        if((reward.equals("ticket")||reward.equals("sword"))&&pending==Integer.MAX_VALUE||reward.equals("spawner")&&spawners==Integer.MAX_VALUE)throw new IllegalArgumentException("Pending delivery limit reached.");
        long essence=reward.equals("essence")?Balance.add(p.bossEssence,5,"Essence"):p.bossEssence;
        long pets=reward.equals("pet")?Balance.add(p.petsObtained,1,"Pets"):p.petsObtained;
        Economy.earnedReward(p,reward.equals("money")?1000:0,reward.equals("tokens")?500:0,reward.equals("gems")?3:0);
        if(reward.equals("ticket")||reward.equals("sword"))p.pendingItems.put(item,pending+1);
        if(reward.equals("spawner"))p.spawnerItems.put(kind.spawner(),spawners+1);
        if(reward.equals("pet")){p.pets.add(new PetData("tokens",1));p.petsObtained=pets;}
        p.bossEssence=essence;p.cratesOpened=opened;p.keys.put("boss",keys-1);p.lastLoot="Boss Crate: "+reward+(reward.equals("ticket")||reward.equals("sword")||reward.equals("spawner")?" • "+kind.name():"");return p.lastLoot;
    }
}
