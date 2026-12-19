package br.com.prisonrankup.game;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;

public final class PrisonCommands {
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        var root = Commands.literal("prison").executes(c -> run(c.getSource(), "page", "home"));
        root.then(Commands.literal("start").executes(c -> run(c.getSource(), "start", "")));
        root.then(Commands.literal("spawn").executes(c -> run(c.getSource(), "spawn", "")));
        root.then(Commands.literal("recover").executes(c -> run(c.getSource(), "page", "pickaxe_recover")));
        root.then(Commands.literal("help").executes(c -> run(c.getSource(), "page", "help")));
        root.then(Commands.literal("mapstatus").executes(c -> run(c.getSource(),"page","mapstatus")));
        root.then(Commands.literal("menu").executes(c -> run(c.getSource(), "page", "home")));
        dispatcher.register(root);
        for (String alias : new String[]{"rankup", "rankupmax", "sell", "sellall"})
            dispatcher.register(Commands.literal(alias).executes(c -> run(c.getSource(), alias.equals("sellall") ? "sell" : alias, "")));
        dispatcher.register(Commands.literal("sell")
            .then(Commands.literal("items").executes(c->run(c.getSource(),"sellitems","")))
            .then(Commands.literal("crops").executes(c->run(c.getSource(),"farmsell",""))));
        dispatcher.register(Commands.literal("mine").executes(c -> run(c.getSource(), "mine", ""))
            .then(Commands.argument("rank", StringArgumentType.word()).suggests((c,b) -> {
                for (char rank = 'A'; rank <= 'R'; rank++) b.suggest(String.valueOf(rank)); return b.buildFuture();
            }).executes(c -> run(c.getSource(), "mine", StringArgumentType.getString(c, "rank")))));
        for (String alias : new String[]{"mines", "shop", "pickaxe", "pets", "crates", "quests", "prestige", "farms"})
            dispatcher.register(Commands.literal(alias).executes(c -> run(c.getSource(), "page", alias)));
        dispatcher.register(Commands.literal("enchant").executes(c -> run(c.getSource(), "page", "enchants"))
            .then(Commands.argument("id", StringArgumentType.word()).suggests((c,b) -> {
                br.com.prisonrankup.core.Balance.ENCHANTS.keySet().forEach(b::suggest); return b.buildFuture();
            }).executes(c -> run(c.getSource(), "enchant", StringArgumentType.getString(c,"id")))));
        dispatcher.register(Commands.literal("plot").executes(c -> run(c.getSource(), "plot", "")));
        dispatcher.register(Commands.literal("boss").executes(c -> run(c.getSource(), "page", "bosses"))
            .then(Commands.literal("arena").executes(c -> run(c.getSource(), "arena", "")))
            .then(Commands.literal("summon").executes(c -> run(c.getSource(), "boss", "")))
            .then(Commands.literal("claim").executes(c -> run(c.getSource(), "loot", "")))
            .then(Commands.literal("loot").executes(c -> run(c.getSource(), "loot", ""))));
    }
    private static int run(CommandSourceStack source, String action, String argument) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        GameActions.execute(source.getPlayerOrException(), action, argument); return 1;
    }
}
