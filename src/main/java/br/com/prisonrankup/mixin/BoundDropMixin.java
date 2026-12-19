package br.com.prisonrankup.mixin;

import br.com.prisonrankup.game.BoundItems;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value=ServerPlayer.class, remap=false)
public abstract class BoundDropMixin {
    @Inject(method="drop(Z)V", at=@At("HEAD"), cancellable=true, require=1, remap=false)
    private void skyPrison$denyHandDrop(boolean all, CallbackInfo ci) {
        var player=(ServerPlayer)(Object)this;
        if (BoundItems.protectedItem(player.getMainHandItem())) { ci.cancel(); BoundItems.syncInventory(player); }
    }

    @Inject(method="drop(Lnet/minecraft/world/item/ItemStack;ZZ)Lnet/minecraft/world/entity/item/ItemEntity;", at=@At("HEAD"), cancellable=true, require=1, remap=false)
    private void skyPrison$retainEquipment(ItemStack stack, boolean random, boolean fromHand, CallbackInfoReturnable<ItemEntity> cir) {
        if (BoundItems.protectedItem(stack)) {
            BoundItems.retainDetached((ServerPlayer)(Object)this, stack);
            cir.setReturnValue(null);
        }
    }
}
