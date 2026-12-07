package dev.entropy159.lib.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import dev.entropy159.lib.config.Config;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

public class ConfigCommand {
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(literal("config")
                .then(literal("reload")
                        .executes(ctx -> {
                            Config.forEach(Config::reload);
                            ctx.getSource().sendSuccess(() -> Component.literal("Reloaded all configs").withColor(TextColor.GREEN), true);
                            return 1;
                        })
                        .then(argument("file", StringArgumentType.greedyString())
                                .suggests((context, builder) -> {
                                    Config.forEach(config -> builder.suggest(config.getFileName()));
                                    return builder.buildFuture();
                                })
                                .executes(ctx -> {
                                    var filename = StringArgumentType.getString(ctx, "file");
                                    var config = Config.getAll().stream().filter(c -> c.getFileName().equals(filename)).findAny().orElse(null);
                                    if (config == null) {
                                        ctx.getSource().sendFailure(Component.literal("No config found with filename " + filename).withColor(TextColor.RED));
                                        return 0;
                                    }
                                    config.reload();
                                    ctx.getSource().sendSuccess(() -> Component.literal("Reloaded config " + filename).withColor(TextColor.GREEN), true);
                                    return 1;
                                }))));
    }
}
