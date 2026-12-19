package br.com.prisonrankup.collection;

import java.util.*;
import net.minecraft.core.particles.*;

/** Visual styles equipped through Traits; CollectionRules defines their progression bonuses. */
public final class Cosmetics {
    public record Style(String id,String name,String use,SimpleParticleType particle){}
    public static final List<Style> ALL=List.of(
        new Style("aura_0","Miner's Glow","Aura",ParticleTypes.HAPPY_VILLAGER),new Style("aura_1","Azure Glow","Aura",ParticleTypes.ENCHANT),
        new Style("aura_2","Arcane Glow","Aura",ParticleTypes.END_ROD),new Style("aura_3","Golden Glow","Aura",ParticleTypes.FIREWORK),
        new Style("aura_4","Void Glow","Aura",ParticleTypes.PORTAL),new Style("aura_5","Divine Glow","Aura",ParticleTypes.END_ROD),
        new Style("trail_spring","Spring Trail","Trail while moving",ParticleTypes.CHERRY_LEAVES),
        new Style("skin_starlight","Starlight Equipment","Equipment sparkle",ParticleTypes.END_ROD),
        new Style("aura_royal","Royal Aura","Aura",ParticleTypes.FIREWORK),
        new Style("kill_void","Void Finisher","Boss defeat effect",ParticleTypes.REVERSE_PORTAL));
    public static Style get(String id){return ALL.stream().filter(s->s.id.equals(id)).findFirst().orElseThrow(()->new IllegalArgumentException("Unknown cosmetic."));}
    public static boolean valid(String id){return ALL.stream().anyMatch(s->s.id.equals(id));}
}
