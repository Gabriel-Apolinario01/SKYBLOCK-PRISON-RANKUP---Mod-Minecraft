package br.com.prisonrankup.mixin;

import br.com.prisonrankup.game.BoundItems;
import br.com.prisonrankup.game.MenuStar;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundSetCreativeModeSlotPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value=ServerGamePacketListenerImpl.class, remap=false)
public abstract class BoundActionMixin {
    @Shadow public ServerPlayer player;

    // These targets run after Minecraft has moved packet processing to the server thread.
    @Inject(method="handlePlayerAction", at=@At(value="INVOKE", target="Lnet/minecraft/server/level/ServerPlayer;resetLastActionTime()V"), cancellable=true, require=1, remap=false)
    private void skyPrison$denyOffhandSwap(ServerboundPlayerActionPacket packet, CallbackInfo ci) {
        if (packet.getAction() == ServerboundPlayerActionPacket.Action.SWAP_ITEM_WITH_OFFHAND && BoundItems.denyHandSwap(player)) {
            ci.cancel(); BoundItems.syncInventory(player);
        }
    }

    @Inject(method="handleSetCreativeModeSlot", at=@At(value="INVOKE", target="Lnet/minecraft/server/level/ServerPlayer;hasInfiniteMaterials()Z"), cancellable=true, require=1, remap=false)
    private void skyPrison$denyCreativeStarChange(ServerboundSetCreativeModeSlotPacket packet, CallbackInfo ci) {
        int slot=packet.slotNum();
        boolean starSlot=slot>=0 && slot<player.inventoryMenu.slots.size() && MenuStar.isStar(player.inventoryMenu.getSlot(slot).getItem());
        if (starSlot || MenuStar.isStar(packet.itemStack()) || slot<0 && BoundItems.protectedItem(packet.itemStack())) {
            ci.cancel(); BoundItems.syncInventory(player);
        }
    }
}
