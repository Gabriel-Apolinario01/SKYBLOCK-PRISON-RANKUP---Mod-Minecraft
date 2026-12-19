package br.com.prisonrankup.game;

import br.com.prisonrankup.core.PlayerProfile;
import br.com.prisonrankup.data.PrisonData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;

/** The reserved hotbar item is a distinct registry item, never a recipe's vanilla Nether Star. */
public final class MenuStar {
    public static final int SLOT = 8;
    private static final ThreadLocal<Boolean> WRITING = ThreadLocal.withInitial(() -> false);
    public static boolean isStar(ItemStack stack) { return stack.getItem() instanceof MenuStarItem; }
    public static boolean valid(Player player, ItemStack stack) {
        return isStar(stack) && br.com.prisonrankup.compat.ItemData.has(stack) && br.com.prisonrankup.compat.ItemData.read(stack).read("DeepMenuOwner",net.minecraft.core.UUIDUtil.CODEC).isPresent()
            && player.getUUID().equals(br.com.prisonrankup.compat.ItemData.read(stack).read("DeepMenuOwner",net.minecraft.core.UUIDUtil.CODEC).orElseThrow());
    }
    public static boolean denyWrite(int slot, ItemStack current, ItemStack next) {
        return !WRITING.get() && (isStar(next) || slot == SLOT && isStar(current));
    }
    public static boolean denyClick(AbstractContainerMenu menu, int slot, int button, ContainerInput type, Player player) {
        if (isStar(menu.getCarried())) return true;
        if (slot >= 0 && slot < menu.slots.size() && isStar(menu.getSlot(slot).getItem())) return true;
        ItemStack clicked = slot >= 0 && slot < menu.slots.size() ? menu.getSlot(slot).getItem() : ItemStack.EMPTY;
        if (BoundItems.denyDropClick(clicked, menu.getCarried(), slot, type)) return true;
        return type == ContainerInput.SWAP && button == SLOT && isStar(player.getInventory().getItem(SLOT));
    }
    public static void queue(PlayerProfile p, ItemStack stack) {
        if (!stack.isEmpty()) p.pendingStacks.add(br.com.prisonrankup.compat.ItemStacks.save(stack));
    }
    public static void deliver(ServerPlayer player) {
        // Death creates pending bound tools; never put them back on the discarded player entity.
        if (!player.isAlive() || player.isRemoved()) return;
        var data = PrisonData.get(player.level()); var p = data.profile(player);
        for (int i = 0, budget = 4; i < p.pendingStacks.size() && budget-- > 0;) {
            ItemStack stack;
            stack = br.com.prisonrankup.compat.ItemStacks.load(p.pendingStacks.get(i));
            // Creative Inventory.add discards overflow. Bound tools must stay queued in every mode.
            if (BoundItems.protectedItem(stack) && player.getInventory().getFreeSlot() < 0) { i++; continue; }
            int count = stack.getCount(); if(br.com.prisonrankup.collection.PhysicalKeys.isKey(stack))br.com.prisonrankup.collection.PhysicalKeys.insert(player,stack);else player.getInventory().add(stack);
            if (stack.isEmpty()) { p.pendingStacks.remove(i); data.setDirty(); }
            else { if (count != stack.getCount()) { p.pendingStacks.set(i, br.com.prisonrankup.compat.ItemStacks.save(stack)); data.setDirty(); } i++; }
        }
    }
    public static void reconcile(ServerPlayer player) {
        if (!player.isAlive()) return;
        SellItemsMenu.recover(player);
        var data = PrisonData.get(player.level()); var p = data.profile(player);
        var inventory = player.getInventory(); boolean changed = false;
        WRITING.set(true);
        try {
            // Also cleans legacy/creative copies on the cursor or in an open container.
            for (var slot : player.containerMenu.slots) if (slot.container != inventory && isStar(slot.getItem())) { slot.set(ItemStack.EMPTY); changed = true; }
            if (isStar(player.containerMenu.getCarried())) { player.containerMenu.setCarried(ItemStack.EMPTY); changed = true; }
            for (int i = 0; i < inventory.getContainerSize(); i++) if (i != SLOT && isStar(inventory.getItem(i))) { inventory.setItem(i, ItemStack.EMPTY); changed = true; }
            ItemStack current = inventory.getItem(SLOT);
            if (!valid(player, current) || current.getCount() != 1) {
                if (!current.isEmpty() && !isStar(current)) queue(p, current.copy());
                ItemStack star = new ItemStack(PrisonItems.MENU_STAR.get());
                br.com.prisonrankup.compat.ItemData.mutable(star).store("DeepMenuOwner",net.minecraft.core.UUIDUtil.CODEC,player.getUUID());
                br.com.prisonrankup.compat.ItemData.mutable(star).putBoolean("DeepPrisonMenu", true);
                star.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,Component.literal("Sky Prison Menu"));
                inventory.setItem(SLOT, star); changed = true;
            } else if (current.getHoverName().getString().equals("Deep Prison Menu")) {
                // Refresh the public name on an existing bound star, retaining its owner.
                current.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,Component.literal("Sky Prison Menu"));
                changed = true;
            }
        } finally { WRITING.remove(); }
        if (changed) { data.setDirty(); inventory.setChanged(); player.containerMenu.broadcastChanges(); }
        // Creative inventory predicts drops locally even when the server rejects them.
        // Reassert the reserved slot so Q/creative cursor operations cannot leave a ghost-empty hotbar.
        if(player.connection != null && (changed || player.level().getServer().getTickCount()%20==0))
            player.connection.send(inventory.createInventoryUpdatePacket(SLOT));
    }
}
