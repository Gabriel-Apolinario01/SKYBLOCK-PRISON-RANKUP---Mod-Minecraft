package br.com.prisonrankup.mixin;

import br.com.prisonrankup.game.MenuStar;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value=AbstractContainerMenu.class, remap=false)
public abstract class MenuClickMixin {
    // Minecraft 26.2 ships named classes; development and release use the same target.
    @Inject(method="clicked", at=@At("HEAD"), cancellable=true, require=1, remap=false)
    private void deepPrison$protectSlot(int slot, int button, ContainerInput type, Player player, CallbackInfo ci) {
        if (MenuStar.denyClick((AbstractContainerMenu)(Object)this, slot, button, type, player)) {
            ci.cancel();
            if (player instanceof net.minecraft.server.level.ServerPlayer server) br.com.prisonrankup.game.BoundItems.syncInventory(server);
        }
    }
}
