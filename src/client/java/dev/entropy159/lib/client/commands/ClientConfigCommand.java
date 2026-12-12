package dev.entropy159.lib.client.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import dev.entropy159.lib.client.config.ClientConfig;
import dev.entropy159.lib.config.Config;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.argument;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.literal;

public class ClientConfigCommand {
    public static void register(CommandDispatcher<FabricClientCommandSource> dispatcher) {
        dispatcher.register(literal("config-client")
                .then(literal("reload")
                        .executes(ctx -> {
                            Config.forEach(config -> {
                                if (config instanceof ClientConfig) {
                                    config.reload();
                                }
                            });
                            ctx.getSource().sendFeedback(Component.literal("Reloaded all configs").withColor(TextColor.GREEN));
                            return 1;
                        })
                        .then(argument("file", StringArgumentType.greedyString())
                                .suggests((context, builder) -> {
                                    Config.forEach(config -> {
                                        if (config instanceof ClientConfig) {
                                            builder.suggest(config.getFileName());
                                        }
                                    });
                                    return builder.buildFuture();
                                })
                                .executes(ctx -> {
                                    var filename = StringArgumentType.getString(ctx, "file");
                                    var config = Config.getAll().stream().filter(c -> c.getFileName().equals(filename)).findAny().orElse(null);
                                    if (config == null) {
                                        ctx.getSource().sendError(Component.literal("No config found with filename " + filename).withColor(TextColor.RED));
                                        return 0;
                                    }
                                    if (!(config instanceof ClientConfig)) {
                                        ctx.getSource().sendError(Component.literal("Selected config is not a client config").withColor(TextColor.RED));
                                        return 0;
                                    }
                                    config.reload();
                                    ctx.getSource().sendFeedback(Component.literal("Reloaded config " + filename).withColor(TextColor.GREEN));
                                    return 1;
                                }))));
    }
}
