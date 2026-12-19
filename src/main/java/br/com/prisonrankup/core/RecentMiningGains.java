package br.com.prisonrankup.core;

import java.util.*;

/** A bounded view of recent server-confirmed resources, not lifetime mining totals. */
public final class RecentMiningGains {
    public record Entry(String item, long amount, long started, long updated) {}
    public static final long BURST_MS=1500, VISIBLE_MS=2500;
    private final LinkedHashMap<String,Entry> entries=new LinkedHashMap<>();
    public void add(String item,long amount,long now) {
        if(amount<=0)return;
        entries.values().removeIf(e->now-e.updated()>=VISIBLE_MS);
        var old=entries.remove(item);
        boolean merge=old!=null&&now-old.started()<BURST_MS;
        long count=merge?Math.min(Long.MAX_VALUE-amount,old.amount())+amount:amount;
        entries.put(item,new Entry(item,count,merge?old.started():now,now));
        while(entries.size()>3)entries.remove(entries.keySet().iterator().next());
    }
    public List<Entry> visible(long now) {
        entries.values().removeIf(e->now-e.updated()>=VISIBLE_MS);
        return List.copyOf(entries.values());
    }
    public void clear(){entries.clear();}
}
