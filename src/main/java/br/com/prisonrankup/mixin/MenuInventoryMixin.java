package br.com.prisonrankup.mixin;

import br.com.prisonrankup.game.MenuStar;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value=Inventory.class, remap=false)
public abstract class MenuInventoryMixin {
    // LocalPlayer removes this stack before sending Q/Ctrl+Q to the server.
    @Inject(method="removeFromSelected", at=@At("HEAD"), cancellable=true, require=1, remap=false)
    private void skyPrison$protectPredictedDrop(boolean all, CallbackInfoReturnable<ItemStack> cir) {
        var inventory=(Inventory)(Object)this;
        if (br.com.prisonrankup.game.BoundItems.protectedItem(inventory.getSelectedItem())) cir.setReturnValue(ItemStack.EMPTY);
    }

    @Inject(method="setSelectedItem", at=@At("HEAD"), cancellable=true, require=1, remap=false)
    private void skyPrison$protectSelectedWrite(ItemStack next, CallbackInfoReturnable<ItemStack> cir) {
        var inventory=(Inventory)(Object)this;
        if (inventory.player instanceof net.minecraft.server.level.ServerPlayer && MenuStar.denyWrite(inventory.getSelectedSlot(), inventory.getSelectedItem(), next))
            cir.setReturnValue(inventory.getSelectedItem());
    }

    @Inject(method="removeItem(II)Lnet/minecraft/world/item/ItemStack;", at=@At("HEAD"), cancellable=true, require=1, remap=false)
    private void skyPrison$protectStarRemoval(int slot, int count, CallbackInfoReturnable<ItemStack> cir) {
        var inventory=(Inventory)(Object)this;
        if (MenuStar.isStar(inventory.getItem(slot))) cir.setReturnValue(ItemStack.EMPTY);
    }

    @Inject(method="setItem", at=@At("HEAD"), cancellable=true, require=1, remap=false)
    private void deepPrison$protectWrite(int slot, ItemStack next, CallbackInfo ci) {
        var inventory=(Inventory)(Object)this;
        if (inventory.player instanceof net.minecraft.server.level.ServerPlayer && MenuStar.denyWrite(slot, inventory.getItem(slot), next)) ci.cancel();
    }
}
