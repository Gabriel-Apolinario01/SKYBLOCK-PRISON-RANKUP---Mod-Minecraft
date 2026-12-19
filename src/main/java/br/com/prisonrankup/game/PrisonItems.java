package br.com.prisonrankup.game;

import br.com.prisonrankup.PrisonRankup;
import br.com.prisonrankup.core.Balance;
import br.com.prisonrankup.core.PlayerProfile;
import br.com.prisonrankup.data.PrisonData;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.*;
import java.util.List;
import java.util.UUID;

public final class PrisonItems {
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(PrisonRankup.MODID);
    public static final java.util.function.Supplier<Item> MENU_STAR = ITEMS.registerItem("menu_star", MenuStarItem::new);
    public static final java.util.function.Supplier<Item> SPAWNER_BUNDLE=ITEMS.registerItem("spawner_bundle",br.com.prisonrankup.spawner.SpawnerBundleItem::new);
    public static final java.util.function.Supplier<Item> HOE=ITEMS.registerItem("harvest_hoe",br.com.prisonrankup.equipment.HarvestHoe::new);
    public static final java.util.function.Supplier<Item> PET_CHARM=ITEMS.registerItem("pet_charm",props->new Item(props.stacksTo(1).rarity(Rarity.RARE)));
    public static final java.util.function.Supplier<Item> PICKAXE = ITEMS.registerItem("prison_pickaxe", props -> new Item(props.pickaxe(ToolMaterial.NETHERITE, 1, -2.8F).fireResistant().component(net.minecraft.core.component.DataComponents.UNBREAKABLE,net.minecraft.util.Unit.INSTANCE)) {
        @Override public boolean onDroppedByPlayer(ItemStack stack, net.minecraft.world.entity.player.Player player) { return false; }
        @Override public float getDestroySpeed(ItemStack stack, net.minecraft.world.level.block.state.BlockState state) {
            int tier=Math.max(0,Math.min(17,br.com.prisonrankup.compat.ItemData.mutable(stack).getIntOr("PrisonTier",0)));
            return (br.com.prisonrankup.equipment.EquipmentRules.PICKAXES.get(tier).speed()+Math.min(20,Math.max(0,br.com.prisonrankup.compat.ItemData.mutable(stack).getIntOr("PrisonEfficiency",0)))*.35F)*(1+Math.min(60,Math.max(0,br.com.prisonrankup.compat.ItemData.mutable(stack).getIntOr("PrisonPetSpeed",0)))/100F);
        }
        @Override public boolean isDamageable(ItemStack stack){return false;}
        @Override public boolean isFoil(ItemStack stack){return br.com.prisonrankup.compat.ItemData.mutable(stack).getIntOr("PrisonTier",0)>=4||br.com.prisonrankup.compat.ItemData.mutable(stack).getIntOr("PrisonPrestige",0)>0;}
        @Override public net.minecraft.world.InteractionResult use(Level level,net.minecraft.world.entity.player.Player player,net.minecraft.world.InteractionHand hand) {
            if(player instanceof ServerPlayer sp&&hand==net.minecraft.world.InteractionHand.MAIN_HAND&&valid(sp,sp.getMainHandItem()))GameActions.open(sp,"pickaxe");
            return net.minecraft.world.InteractionResult.SUCCESS;
        }
        @Override public void appendHoverText(ItemStack stack, Item.TooltipContext context, net.minecraft.world.item.component.TooltipDisplay display, java.util.function.Consumer<Component> lines, TooltipFlag flag) {
            lines.accept(Component.literal("Bound equipment • right-click to open").withStyle(ChatFormatting.AQUA));
            lines.accept(Component.literal("Level " + br.com.prisonrankup.compat.ItemData.mutable(stack).getIntOr("PrisonLevel",0) + " | XP " + br.com.prisonrankup.compat.ItemData.mutable(stack).getLongOr("PrisonXp",0L)));
            lines.accept(Component.literal("Evolve by mining. Equipment XP is separate from vanilla XP.").withStyle(ChatFormatting.GRAY));
            lines.accept(Component.literal("Unbreakable • right-click: equipment menu"));
        }
    });
    public static void register(IEventBus bus) { ITEMS.register(bus); }
    public static boolean valid(ServerPlayer player, ItemStack stack) {
        PlayerProfile p = PrisonData.get(player.level()).profile(player);
        return stack.is(PICKAXE.get()) && br.com.prisonrankup.compat.ItemData.has(stack)
            && player.getUUID().toString().equals(br.com.prisonrankup.compat.ItemData.read(stack).getStringOr("PrisonOwner",""))
            && p.pickaxeId.equals(br.com.prisonrankup.compat.ItemData.read(stack).getStringOr("PrisonTool",""));
    }
    public static boolean recover(ServerPlayer player) {
        if (player.getInventory().getFreeSlot() < 0) {
            player.sendSystemMessage(Component.literal("Free one slot to recover your pickaxe."));
            return false;
        }
        PrisonData data = PrisonData.get(player.level());
        PlayerProfile p = data.profile(player);
        p.pickaxeId = UUID.randomUUID().toString();
        // Rotating the authoritative identity also invalidates copies in chests/other dimensions.
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack old = player.getInventory().getItem(i);
            if (old.is(PICKAXE.get())) player.getInventory().setItem(i, ItemStack.EMPTY);
        }
        ItemStack stack = new ItemStack(PICKAXE.get());
        br.com.prisonrankup.compat.ItemData.mutable(stack).putString("PrisonOwner", player.getUUID().toString());
        br.com.prisonrankup.compat.ItemData.mutable(stack).putString("PrisonTool", p.pickaxeId);
        br.com.prisonrankup.compat.ItemData.mutable(stack).putBoolean("Unbreakable", true);
        update(stack, p);
        player.getInventory().add(stack);
        data.setDirty();
        return true;
    }
    public static void update(ItemStack stack, PlayerProfile p) {
        if(!stack.is(PICKAXE.get()))return;
        br.com.prisonrankup.compat.ItemData.mutable(stack).putLong("PrisonXp", p.pickaxeXp);
        br.com.prisonrankup.compat.ItemData.mutable(stack).putInt("PrisonLevel", Balance.pickaxeLevel(p));
        br.com.prisonrankup.compat.ItemData.mutable(stack).putInt("PrisonEfficiency", p.enchants.getOrDefault("efficiency",0));
        br.com.prisonrankup.compat.ItemData.mutable(stack).putInt("PrisonPetSpeed",br.com.prisonrankup.collection.CollectionRules.bonus(p,"mining"));
        br.com.prisonrankup.compat.ItemData.mutable(stack).remove("PrisonWear");
        br.com.prisonrankup.compat.ItemData.mutable(stack).putInt("PrisonTier",p.pickaxeTier);
        br.com.prisonrankup.compat.ItemData.mutable(stack).putInt("PrisonPrestige",p.pickaxePrestige);
        br.com.prisonrankup.compat.ItemData.mutable(stack).putInt("CustomModelData",p.pickaxeTier+(p.pickaxePrestige>0?18:0));
        stack.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,Component.literal(br.com.prisonrankup.equipment.EquipmentRules.PICKAXES.get(p.pickaxeTier).name()+" • Lv"+Balance.pickaxeLevel(p)+" • P"+p.pickaxePrestige));
    }
}
