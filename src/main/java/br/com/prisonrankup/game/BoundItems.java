package br.com.prisonrankup.game;

import br.com.prisonrankup.compat.ItemStacks;
import br.com.prisonrankup.data.PrisonData;
import br.com.prisonrankup.equipment.EquipmentItems;
import br.com.prisonrankup.equipment.HarvestHoe;
import br.com.prisonrankup.equipment.MainEquipment;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;

/** Shared by client prediction and server actions; ordinary Minecraft items remain movable. */
public final class BoundItems {
    private BoundItems() {}

    public static boolean protectedItem(ItemStack stack) {
        return !stack.isEmpty() && (MenuStar.isStar(stack) || stack.is(PrisonItems.PICKAXE.get())
            || stack.is(PrisonItems.HOE.get()) || EquipmentItems.tier(stack) >= 0);
    }

    public static boolean denyDropClick(ItemStack clicked, ItemStack carried, int slot, ContainerInput input) {
        return input == ContainerInput.THROW && protectedItem(clicked)
            || slot == -999 && protectedItem(carried)
                && (input == ContainerInput.PICKUP || input == ContainerInput.THROW || input == ContainerInput.QUICK_MOVE);
    }

    public static boolean denyHandSwap(net.minecraft.world.entity.player.Player player) {
        return MenuStar.isStar(player.getMainHandItem()) || MenuStar.isStar(player.getOffhandItem());
    }

    /** A menu closing with a full inventory, or a death, must retain the actual upgraded item. */
    public static void retainDetached(ServerPlayer player, ItemStack stack) {
        if (MenuStar.isStar(stack)) return; // Reconcile creates the unique star in its reserved slot.
        if (!PrisonItems.valid(player, stack) && !HarvestHoe.valid(player, stack) && !MainEquipment.active(player, stack)) return;
        if (player.isAlive()) for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            if (ItemStack.isSameItemSameComponents(player.getInventory().getItem(slot), stack)) return;
        }
        var data = PrisonData.get(player.level());
        var profile = data.profile(player);
        String saved = ItemStacks.save(stack);
        if (!profile.pendingStacks.contains(saved)) { profile.pendingStacks.add(saved); data.setDirty(); }
    }

    public static void syncInventory(ServerPlayer player) {
        if (player.connection == null) return;
        player.inventoryMenu.sendAllDataToRemote();
        if (player.containerMenu != player.inventoryMenu) player.containerMenu.sendAllDataToRemote();
        player.connection.send(player.getInventory().createInventoryUpdatePacket(MenuStar.SLOT));
    }
}
