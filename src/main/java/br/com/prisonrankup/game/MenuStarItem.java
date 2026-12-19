package br.com.prisonrankup.game;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

public final class MenuStarItem extends Item {
    public MenuStarItem(Properties properties) { super(properties.stacksTo(1).fireResistant().rarity(Rarity.EPIC)); }
    @Override public boolean onDroppedByPlayer(ItemStack stack, Player player) { return false; }
    @Override public boolean canFitInsideContainerItems() { return false; }
    @Override public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (hand == InteractionHand.MAIN_HAND && player instanceof ServerPlayer server && MenuStar.valid(player, player.getItemInHand(hand))) GameActions.open(server, "home");
        return InteractionResult.SUCCESS;
    }
    @Override public InteractionResult useOn(UseOnContext context) {
        if (context.getPlayer() instanceof ServerPlayer server && MenuStar.valid(server, context.getItemInHand())) GameActions.open(server, "home");
        return InteractionResult.SUCCESS;
    }
    @Override public void appendHoverText(ItemStack stack, Item.TooltipContext context, net.minecraft.world.item.component.TooltipDisplay display, java.util.function.Consumer<Component> lines, TooltipFlag flag) {
        lines.accept(Component.literal("Right-click to open Sky Prison.").withStyle(ChatFormatting.AQUA));
        lines.accept(Component.literal("Your menu • reserved hotbar slot 9").withStyle(ChatFormatting.GRAY));
    }
}
