package br.com.prisonrankup.equipment;

import br.com.prisonrankup.core.*;
import br.com.prisonrankup.data.PrisonData;
import br.com.prisonrankup.game.*;
import br.com.prisonrankup.compat.ItemData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.*;
import net.minecraft.world.InteractionResult;
import net.minecraft.network.chat.Component;

public final class HarvestHoe extends HoeItem {
    @Override public boolean onDroppedByPlayer(ItemStack stack, net.minecraft.world.entity.player.Player player) { return false; }
    public HarvestHoe(Item.Properties properties){super(ToolMaterial.NETHERITE,0,-3,properties.fireResistant().component(net.minecraft.core.component.DataComponents.UNBREAKABLE,net.minecraft.util.Unit.INSTANCE));}
    @Override public InteractionResult use(net.minecraft.world.level.Level level,net.minecraft.world.entity.player.Player player,net.minecraft.world.InteractionHand hand){if(player instanceof ServerPlayer sp&&valid(sp,sp.getItemInHand(hand)))GameActions.open(sp,"hoe");return InteractionResult.SUCCESS;}
    @Override public InteractionResult useOn(net.minecraft.world.item.context.UseOnContext ctx){
        if(ctx.getPlayer() instanceof ServerPlayer sp){
            if(!valid(sp,ctx.getItemInHand()))return InteractionResult.FAIL;
            if(!sp.isShiftKeyDown()){GameActions.open(sp,"hoe");return InteractionResult.SUCCESS;}
            if(!br.com.prisonrankup.world.PrisonWorld.isOwnedBuild(sp,ctx.getClickedPos()))return InteractionResult.FAIL;
        }
        return super.useOn(ctx);
    }
    public static boolean valid(ServerPlayer player,ItemStack stack){var p=PrisonData.get(player.level()).profile(player);var t=ItemData.read(stack);return stack.is(PrisonItems.HOE.get())&&t.getStringOr("PrisonOwner","").equals(player.getUUID().toString())&&t.getStringOr("PrisonHoe","").equals(p.hoeId);}
    public static void recover(ServerPlayer player){
        if(player.getInventory().getFreeSlot()<0)throw new IllegalArgumentException("Free an inventory slot for your hoe.");
        var p=PrisonData.get(player.level()).profile(player);p.hoeId=java.util.UUID.randomUUID().toString();
        var stack=new ItemStack(PrisonItems.HOE.get());ItemData.mutable(stack).putString("PrisonOwner",player.getUUID().toString());ItemData.mutable(stack).putString("PrisonHoe",p.hoeId);update(stack,p);player.getInventory().add(stack);PrisonData.get(player.level()).setDirty();
    }
    /** Restore missing equipment after respawn/login, including saves affected by the old death bug. */
    public static void restoreMissing(ServerPlayer player){
        if(!player.isAlive()||player.isRemoved())return;
        var data=PrisonData.get(player.level());var p=data.profile(player);if(!p.initialized)return;
        boolean present=valid(player,player.containerMenu.getCarried());
        for(int slot=0;slot<player.getInventory().getContainerSize()&&!present;slot++)present=valid(player,player.getInventory().getItem(slot));
        if(!present)for(String saved:p.pendingStacks){
            if(valid(player,br.com.prisonrankup.compat.ItemStacks.load(saved))){present=true;break;}
        }
        if(!present){
            // A replacement invalidates any stale copy, while all upgrades remain in the profile.
            p.hoeId=java.util.UUID.randomUUID().toString();
            var stack=new ItemStack(PrisonItems.HOE.get());ItemData.mutable(stack).putString("PrisonOwner",player.getUUID().toString());ItemData.mutable(stack).putString("PrisonHoe",p.hoeId);update(stack,p);
            MenuStar.queue(p,stack);data.setDirty();
        }
        if(!p.hoeReceived){p.hoeReceived=true;data.setDirty();}
        MenuStar.deliver(player);
    }
    public static void update(ItemStack stack,PlayerProfile p){
        if(!stack.is(PrisonItems.HOE.get()))return;
        ItemData.mutable(stack).putLong("HoeXp",p.hoeXp);
        ItemData.mutable(stack).putInt("CustomModelData",p.hoeTier+(p.hoePrestige>0?18:0));
        stack.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,Component.literal(ToolProgression.THEMES[p.hoeTier]+" Hoe • Lv"+level(p)+" • P"+p.hoePrestige));
    }
    public static int level(PlayerProfile p){return Math.min(100,1+(int)Math.sqrt(p.hoeXp/20.0));}
    public static void change(PlayerProfile p,String action){
        switch(action){
            case "replant", "autosell" -> {boolean owned=action.equals("replant")?p.autoReplant:p.hoeAutoSell;if(owned)throw new IllegalArgumentException("This enchantment is already permanent.");if(p.money<100000)throw new IllegalArgumentException("Requires $100,000. Missing $"+(100000-p.money)+".");p.money-=100000;if(action.equals("replant"))p.autoReplant=true;else {p.hoeAutoSell=true;p.hoeAutoSellEnabled=true;}}
            case "toggle" -> {if(!p.hoeAutoSell)throw new IllegalArgumentException("Purchase Auto Sell first.");p.hoeAutoSellEnabled=!p.hoeAutoSellEnabled;}
            case "evolve" -> {if(p.hoeTier>=17)throw new IllegalArgumentException("Maximum evolution reached.");int required=(p.hoeTier+1)*5+1;if(level(p)<required||p.rank<p.hoeTier+1)throw new IllegalArgumentException("Requires Rank "+Balance.rankName(p.hoeTier+1)+" and Hoe Level "+required+".");p.hoeTier++;}
            case "prestige" -> {if(level(p)<100||p.hoeTier<17||p.hoePrestige>=1000)throw new IllegalArgumentException("Requires Hoe Level 100 and final evolution.");QuestChains.rememberLevels(p);p.hoePrestige++;p.hoeTier=0;p.hoeXp=0;}
            default -> throw new IllegalArgumentException("Unknown hoe action.");
        }
    }
    public static void xp(PlayerProfile p,int amount){int fraction=p.hoeXpFraction+amount*(br.com.prisonrankup.collection.CollectionRules.bonus(p,"xp")+p.hoePrestige*5+br.com.prisonrankup.farm.HoeEnchants.level(p,"wisdom")*10);p.hoeXp=Balance.add(p.hoeXp,amount+fraction/100,"Hoe XP");p.hoeXpFraction=fraction%100;}
    @Override public void appendHoverText(ItemStack stack,Item.TooltipContext context,net.minecraft.world.item.component.TooltipDisplay display,java.util.function.Consumer<Component> lines,TooltipFlag flag){lines.accept(Component.literal("Right-click: equipment menu • Sneak + right-click: till soil"));lines.accept(Component.literal("Harvest mature crops to evolve. Permanent enchantments survive Prestige."));}
}
