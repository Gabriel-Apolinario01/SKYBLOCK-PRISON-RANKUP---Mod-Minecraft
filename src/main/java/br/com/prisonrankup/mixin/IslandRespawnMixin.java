package br.com.prisonrankup.mixin;

import br.com.prisonrankup.world.IslandRespawn;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.portal.TeleportTransition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = ServerPlayer.class, remap = false)
public abstract class IslandRespawnMixin {
    @Inject(method = "findRespawnPositionAndUseSpawnBlock", at = @At("HEAD"), cancellable = true, require = 1, remap = false)
    private void skyPrison$islandDefault(boolean consume, TeleportTransition.PostTeleportTransition post, CallbackInfoReturnable<TeleportTransition> cir) {
        var player = (ServerPlayer)(Object)this;
        if (IslandRespawn.usesIslandDefault(player)) {
            var transition = IslandRespawn.fallback(player, post, false);
            if (transition != null) cir.setReturnValue(transition);
        }
    }

    @Redirect(method = "findRespawnPositionAndUseSpawnBlock", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/portal/TeleportTransition;createDefault(Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/world/level/portal/TeleportTransition$PostTeleportTransition;)Lnet/minecraft/world/level/portal/TeleportTransition;"), require = 1, remap = false)
    private TeleportTransition skyPrison$missingDefault(ServerPlayer player, TeleportTransition.PostTeleportTransition post) {
        var transition = IslandRespawn.fallback(player, post, false);
        return transition != null ? transition : TeleportTransition.createDefault(player, post);
    }

    @Redirect(method = "findRespawnPositionAndUseSpawnBlock", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/portal/TeleportTransition;missingRespawnBlock(Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/world/level/portal/TeleportTransition$PostTeleportTransition;)Lnet/minecraft/world/level/portal/TeleportTransition;"), require = 1, remap = false)
    private TeleportTransition skyPrison$missingBed(ServerPlayer player, TeleportTransition.PostTeleportTransition post) {
        var transition = IslandRespawn.fallback(player, post, true);
        return transition != null ? transition : TeleportTransition.missingRespawnBlock(player, post);
    }
}
