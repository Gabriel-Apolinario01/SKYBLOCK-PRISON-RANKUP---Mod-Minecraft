package br.com.prisonrankup.game;
import br.com.prisonrankup.core.*;
import br.com.prisonrankup.data.PrisonData;
import br.com.prisonrankup.farm.FarmRules;
import net.minecraft.server.level.ServerPlayer;
import java.util.*;

/** Immutable snapshot: a second click or changed stock cannot spend a stale quote. */
public final class SaleConfirmation {
    private record Quote(String kind,String signature,long expires){}
    private static final Map<UUID,Quote> PENDING=new HashMap<>();
    private static String signature(ServerPlayer player,String kind){
        if(kind.equals("farm"))return PrisonData.JSON.toJson(PrisonData.get(player.level()).profile(player).farmStock);
        var list=new ArrayList<String>();for(var s:player.getInventory().getNonEquipmentItems())list.add(br.com.prisonrankup.compat.ItemStacks.save(s));return list.toString();
    }
    public static void prepare(ServerPlayer p,String kind){PENDING.put(p.getUUID(),new Quote(kind,signature(p,kind),p.level().getServer().getTickCount()+600L));}
    public static void require(ServerPlayer p,String kind){var q=PENDING.remove(p.getUUID());if(q==null||!q.kind.equals(kind)||p.level().getServer().getTickCount()>q.expires||!q.signature.equals(signature(p,kind)))throw new IllegalArgumentException("Stock changed or confirmation expired. Review the sale again.");}
    public static void logout(UUID id){PENDING.remove(id);}
}
