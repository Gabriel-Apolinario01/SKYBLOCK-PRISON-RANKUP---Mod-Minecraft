package br.com.prisonrankup.mixin;

import br.com.prisonrankup.game.BoundItems;
import br.com.prisonrankup.game.MenuStar;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value=CreativeModeInventoryScreen.class, remap=false)
public abstract class CreativeBoundItemsMixin {
    @Shadow private Slot destroyItemSlot;

    @Inject(method="slotClicked", at=@At("HEAD"), cancellable=true, require=1, remap=false)
    private void skyPrison$protectCreativeInput(Slot slot, int slotId, int button, ContainerInput input, CallbackInfo ci) {
        var player=Minecraft.getInstance().player;
        if (player==null) return;
        var screen=(CreativeModeInventoryScreen)(Object)this;
        ItemStack carried=screen.getMenu().getCarried();
        ItemStack clicked=slot==null ? ItemStack.EMPTY : slot.getItem();
        boolean reservedSwap=input==ContainerInput.SWAP && button==MenuStar.SLOT && MenuStar.isStar(player.getInventory().getItem(MenuStar.SLOT));
        boolean protectedTrash=slot==destroyItemSlot && (BoundItems.protectedItem(carried)
            || input==ContainerInput.QUICK_MOVE && player.getInventory().getNonEquipmentItems().stream().anyMatch(BoundItems::protectedItem));
        if (MenuStar.isStar(clicked) || MenuStar.isStar(carried) || reservedSwap || protectedTrash
            || BoundItems.denyDropClick(clicked,carried,slot==null ? -999 : slotId,input)) ci.cancel();
    }
}
