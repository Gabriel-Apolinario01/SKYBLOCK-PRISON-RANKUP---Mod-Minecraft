package br.com.prisonrankup.equipment;

import br.com.prisonrankup.PrisonRankup;
import br.com.prisonrankup.boss.BossManager;
import br.com.prisonrankup.core.*;
import br.com.prisonrankup.data.PrisonData;
import br.com.prisonrankup.game.GameActions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.registries.*;
import net.neoforged.bus.api.IEventBus;
import java.util.*;

public final class EquipmentItems {
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(PrisonRankup.MODID);
    private static final Map<Integer,java.util.function.Supplier<Item>> SWORDS=new LinkedHashMap<>();
    static {for(int i=0;i<18;i++){if(i==3)continue;int tier=i;SWORDS.put(i,ITEMS.registerItem(EquipmentRules.SWORDS[i],props->new RpgSword(tier,props)));}}
    public static void register(IEventBus bus){ITEMS.register(bus);net.neoforged.neoforge.common.NeoForge.EVENT_BUS.register(EquipmentCombat.class);}
    public static Item swordItem(int tier){return tier==3?BossManager.GOBLIN_SLAYER.get():SWORDS.get(tier).get();}
    public static int tier(ItemStack stack){for(int i=0;i<18;i++)if(stack.is(swordItem(i)))return br.com.prisonrankup.compat.ItemData.has(stack)&&br.com.prisonrankup.compat.ItemData.read(stack).getBooleanOr("DeepMainSword",false)?Math.max(0,Math.min(17,br.com.prisonrankup.compat.ItemData.read(stack).getIntOr("DeepSwordTier",0))):i;return -1;}
    public static SwordData held(ServerPlayer player) {
        var stack=player.getMainHandItem();int tier=tier(stack);
        if(tier<0)return null;
        var data=PrisonData.get(player.level());var p=data.profile(player);var tag=br.com.prisonrankup.compat.ItemData.mutable(stack);
        if(p.initialized){
            if(!tag.getBooleanOr("DeepMainSword",false)&&(!tag.read("PrisonOwner",net.minecraft.core.UUIDUtil.CODEC).isPresent()||tag.read("PrisonOwner",net.minecraft.core.UUIDUtil.CODEC).orElseThrow().equals(player.getUUID()))){
                MainEquipment.reconcile(player);
                for(int i=0;i<36;i++)if(MainEquipment.active(player,player.getInventory().getItem(i))){
                    int selected=player.getInventory().getSelectedSlot();if(i!=selected){var displaced=player.getInventory().getItem(selected);player.getInventory().setItem(selected,player.getInventory().getItem(i));player.getInventory().setItem(i,displaced);}break;
                }
                stack=player.getMainHandItem();
            }
            if(!MainEquipment.active(player,stack))return null;
            return p.swords.get(p.mainSwordId);
        }
        // Existing registered Slayer items migrate once; names or vanilla swords cannot enter here.
        if(!tag.contains("PrisonSword")) {
            if(p.swords.size()>=128)throw new IllegalArgumentException("Legacy sword collection limit reached.");
            var s=new SwordData();s.tier=tier;p.swords.put(s.id,s);tag.putString("PrisonSword",s.id);tag.store("PrisonOwner",net.minecraft.core.UUIDUtil.CODEC,player.getUUID());update(stack,s);data.setDirty();
        }
        if(!tag.read("PrisonOwner",net.minecraft.core.UUIDUtil.CODEC).isPresent()||!tag.read("PrisonOwner",net.minecraft.core.UUIDUtil.CODEC).orElseThrow().equals(player.getUUID()))return null;
        var s=p.swords.get(tag.getStringOr("PrisonSword",""));return s!=null&&s.tier==tier?s:null;
    }
    public static void menu(ServerPlayer player) {var s=held(player);if(s==null){GameActions.open(player,"swords");return;}var data=PrisonData.get(player.level());data.profile(player).selectedSword=s.id;data.setDirty();GameActions.open(player,"sword");}
    public static void buy(ServerPlayer player) {
        if(PrisonData.get(player.level()).profile(player).initialized){MainEquipment.reconcile(player);return;}
        var p=PrisonData.get(player.level()).profile(player);
        if(p.money<100||player.getInventory().getFreeSlot()<0||p.swords.size()>=128)throw new IllegalArgumentException("Requires $100 and a free slot. Legacy limit: 128 swords.");
        var s=new SwordData();var stack=new ItemStack(swordItem(0));br.com.prisonrankup.compat.ItemData.mutable(stack).putString("PrisonSword",s.id);br.com.prisonrankup.compat.ItemData.mutable(stack).store("PrisonOwner",net.minecraft.core.UUIDUtil.CODEC,player.getUUID());update(stack,s);
        p.money-=100;p.swords.put(s.id,s);player.getInventory().add(stack);PrisonData.get(player.level()).setDirty();
    }
    public static void change(ServerPlayer player,String action) {
        var p=PrisonData.get(player.level()).profile(player);var s=held(player);
        if(s==null||!s.id.equals(p.selectedSword))throw new IllegalArgumentException("Hold the sword shown in this menu.");
        if(action.startsWith("enchant:"))SwordEnchants.upgrade(p,s,action.substring(8));
        else switch(action){case "tier"->EquipmentRules.upgradeSword(p,s);case "level"->EquipmentRules.trainSword(p,s);case "prestige"->EquipmentRules.prestigeSword(p,s);case "skill"->{long cost=100L*(s.skill+1)*(s.skill+1);if(s.skill>=10||p.tokens<cost)throw new IllegalArgumentException("Requires T"+cost+"; maximum 10.");p.tokens-=cost;s.skill++;}default->throw new IllegalArgumentException("Invalid upgrade.");}
        if(p.initialized)update(player.getMainHandItem(),s);
        else {var replacement=new ItemStack(swordItem(s.tier));br.com.prisonrankup.compat.ItemData.set(replacement,br.com.prisonrankup.compat.ItemData.read(player.getMainHandItem()).copy());update(replacement,s);player.setItemInHand(InteractionHand.MAIN_HAND,replacement);}
        PrisonData.get(player.level()).setDirty();
    }
    public static void update(ItemStack stack,SwordData s) {
        var tag=br.com.prisonrankup.compat.ItemData.mutable(stack);tag.putInt("DeepSwordTier",s.tier);tag.putBoolean("Unbreakable",true);tag.putLong("SwordXp",s.xp);tag.putInt("SwordLevel",EquipmentRules.swordLevel(s));tag.putInt("SwordPrestige",s.prestige);tag.putInt("CustomModelData",s.tier+(s.prestige>0?18:0));
        stack.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,Component.literal(EquipmentRules.swordName(s.tier)+" • Lv"+EquipmentRules.swordLevel(s)+" • P"+s.prestige));
    }
    public static void prestigeVisual(ServerPlayer player){
        var p=PrisonData.get(player.level()).profile(player);var held=player.getMainHandItem();
        int prestige=br.com.prisonrankup.game.PrisonItems.valid(player,held)?p.pickaxePrestige:br.com.prisonrankup.compat.ItemData.has(held)?br.com.prisonrankup.compat.ItemData.read(held).getIntOr("SwordPrestige",0):0;
        if(prestige>0)player.level().sendParticles(net.minecraft.core.particles.ParticleTypes.END_ROD,player.getX(),player.getY()+1,player.getZ(),Math.min(8,2+prestige),.3,.5,.3,.025);
    }
    public static class RpgSword extends Item {
        @Override public boolean onDroppedByPlayer(ItemStack stack, Player player) { return false; }
        public RpgSword(int tier, Item.Properties properties){super(properties.sword(ToolMaterial.IRON,1+tier*2,-2.4F).stacksTo(1).component(net.minecraft.core.component.DataComponents.UNBREAKABLE,net.minecraft.util.Unit.INSTANCE).rarity(tier<3?Rarity.COMMON:tier<6?Rarity.RARE:Rarity.EPIC));}
        @Override public boolean isDamageable(ItemStack stack){return false;}
        @Override public boolean isFoil(ItemStack stack){return br.com.prisonrankup.compat.ItemData.mutable(stack).getIntOr("SwordPrestige",0)>0||tier(stack)>=4;}
        @Override public InteractionResult use(Level level,Player player,InteractionHand hand){if(player instanceof ServerPlayer sp&&hand==InteractionHand.MAIN_HAND)menu(sp);return InteractionResult.SUCCESS;}
        @Override public void appendHoverText(ItemStack stack, Item.TooltipContext context, net.minecraft.world.item.component.TooltipDisplay display, java.util.function.Consumer<Component> lines, TooltipFlag flag){lines.accept(Component.literal("Unbreakable • right-click: equipment menu"));lines.accept(Component.literal("XP "+br.com.prisonrankup.compat.ItemData.mutable(stack).getLongOr("SwordXp",0L)+" • Prestige "+br.com.prisonrankup.compat.ItemData.mutable(stack).getIntOr("SwordPrestige",0)));}
    }
}
