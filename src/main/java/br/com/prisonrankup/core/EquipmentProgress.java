package br.com.prisonrankup.core;

import java.util.*;
import br.com.prisonrankup.equipment.SwordData;

/** Authoritative consolidation independent of inventory and renderer APIs. */
public final class EquipmentProgress {
    private static final Comparator<SwordData> BEST=Comparator.comparingInt((SwordData s)->s.prestige).thenComparingInt(s->s.tier).thenComparingLong(s->s.xp).thenComparingLong(s->s.kills);
    public static SwordData consolidate(PlayerProfile p){
        if(p.mainSwordId.isEmpty()){
            var best=p.swords.values().stream().max(BEST).orElseGet(SwordData::new);
            p.swords.put(best.id,best);p.mainSwordId=best.id;
        }
        var main=p.swords.get(p.mainSwordId);
        if(main==null)throw new IllegalArgumentException("Main sword progress is missing. Restore the backup.");
        var best=p.swords.values().stream().max(BEST).orElse(main);
        if(best!=main&&BEST.compare(best,main)>0){
            main.tier=best.tier;main.prestige=best.prestige;main.xp=best.xp;main.xpFraction=best.xpFraction;
            main.kills=best.kills;main.skill=best.skill;main.enchants=new LinkedHashMap<>(best.enchants);
        }
        p.selectedSword=main.id;p.equipmentRevision=1;return main;
    }
}
