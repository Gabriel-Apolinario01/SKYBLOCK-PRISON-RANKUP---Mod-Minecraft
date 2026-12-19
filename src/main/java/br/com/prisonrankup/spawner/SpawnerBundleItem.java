package br.com.prisonrankup.spawner;

import net.minecraft.world.item.*;
import net.minecraft.world.InteractionResult;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;

public final class SpawnerBundleItem extends Item {
    public SpawnerBundleItem(Properties properties){super(properties.stacksTo(1).fireResistant());}
    @Override public InteractionResult useOn(net.minecraft.world.item.context.UseOnContext ctx){
        if(ctx.getPlayer() instanceof ServerPlayer player){try{PlacedSpawners.place(player,ctx.getClickedPos(),ctx.getClickedFace());}catch(IllegalArgumentException e){br.com.prisonrankup.game.GameActions.tell(player,e.getMessage());}}
        return InteractionResult.SUCCESS;
    }
    @Override public void appendHoverText(ItemStack stack,Item.TooltipContext context,net.minecraft.world.item.component.TooltipDisplay display,java.util.function.Consumer<Component> lines,TooltipFlag flag){
        lines.accept(Component.literal("Place the entire bundle on your Plot or Island."));
        lines.accept(Component.literal("Sneak + right-click: merge matching inventory bundles (max 9,999)."));
        lines.accept(Component.literal("Bound to its owner • quantity is stored inside this item."));
    }
}
