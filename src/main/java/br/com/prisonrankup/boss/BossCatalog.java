package br.com.prisonrankup.boss;

import java.util.List;

/** Progression and rewards shared by ticket, combat, menus and persistence. */
public final class BossCatalog {
    public record Kind(String id,String name,String rarity,int rank,int prestige,int swordTier,int swordLevel,
                       int health,int damage,long money,long tokens,int gems,String spawner,int essence,int color,float scale) {}
    public static final List<Kind> ALL=List.of(
        new Kind("goblin","Goblin","Common",2,0,3,1,40,2,400,25,1,"goblin",1,0x69aa48,.85F),
        new Kind("goblin_king","Goblin King","Rare",2,0,4,1,100,3,750,40,1,"goblin",2,0x43964b,1F),
        new Kind("goblin_overlord","Goblin Overlord","Epic",4,0,4,5,180,4,2000,100,2,"goblin",3,0x257057,1.15F),
        new Kind("orc_king","Orc King","Epic",6,0,6,5,300,5,5000,200,2,"goblin",4,0x839037,1.2F),
        new Kind("orc_warlord","Orc Warlord","Legendary",8,0,6,10,500,6,12000,400,3,"goblin",5,0x72763c,1.25F),
        new Kind("bone_king","Bone King","Legendary",10,0,8,10,750,7,25000,700,4,"bone",6,0xd7d0b2,1.15F),
        new Kind("demon_king","Demon King","Mythic",13,0,8,15,1100,8,60000,1200,5,"nether",8,0xbe4742,1.3F),
        new Kind("ancient_dragon","Ancient Dragon","Mythic",14,0,10,15,1600,9,150000,2000,6,"nether",10,0x429891,1.4F),
        new Kind("nether_boss","Nether Boss","Mythic",15,0,13,20,2200,10,350000,3500,8,"nether",12,0xdc7038,1.35F),
        new Kind("void_boss","Void Boss","Prestige",16,1,16,20,3200,12,900000,6000,12,"void",16,0x8550c9,1.4F),
        new Kind("void_king","THE VOID KING","Divine",17,3,17,30,5000,14,2500000,10000,20,"void",24,0xbe74f4,1.5F));
    public static Kind get(String id){return ALL.stream().filter(k->k.id.equals(id)).findFirst().orElseThrow(()->new IllegalArgumentException("Unknown Boss: "+id));}
    public static int index(String id){return ALL.indexOf(get(id));}
    public static Kind next(Kind kind){return ALL.get(Math.min(ALL.size()-1,ALL.indexOf(kind)+1));}
    public static boolean unlocked(br.com.prisonrankup.core.PlayerProfile p,Kind k){return p.highestRank>=k.rank&&p.prestige>=k.prestige;}
    public static String ticketId(Kind k){return "prisonrankup:"+k.id+"_ticket";}
    private BossCatalog(){}
}
