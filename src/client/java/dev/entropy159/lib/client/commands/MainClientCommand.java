package dev.entropy159.lib.client.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import dev.entropy159.lib.client.render.fbo.FBOManager;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.arguments.IdentifierArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.Identifier;

import java.io.IOException;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.argument;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.literal;

public class MainClientCommand {
    public static void register(CommandDispatcher<FabricClientCommandSource> dispatcher) {
        dispatcher.register(literal("entropylib")
                .then(literal("dumpatlas")
                        .then(argument("atlas", IdentifierArgument.id())
                                .suggests((ctx, builder) -> {
                                    Minecraft.getInstance().getAtlasManager().forEach((id, atlas) -> {
                                        builder.suggest(id.toString());
                                    });
                                    return builder.buildFuture();
                                })
                                .executes(MainClientCommand::dumpAtlas)
                        )
                ).then(literal("debugfbo")
                        .then(argument("fbo", IdentifierArgument.id())
                                .suggests((ctx, builder) -> {
                                    FBOManager.forEach((id, fbo) -> builder.suggest(id.toString()));
                                    return builder.buildFuture();
                                })
                                .executes(MainClientCommand::debugFBO)
                        )
                ).then(literal("dumpfbo")
                        .then(argument("fbo", IdentifierArgument.id())
                                .suggests((ctx, builder) -> {
                                    FBOManager.forEach((id, fbo) -> builder.suggest(id.toString()));
                                    return builder.buildFuture();
                                })
                                .executes(MainClientCommand::dumpFBO)
                        )
                )
        );
    }

    private static int dumpAtlas(CommandContext<FabricClientCommandSource> ctx) {
        Identifier atlasID = ctx.getArgument("atlas", Identifier.class);
        var atlas = Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(atlasID);
        var dir = FabricLoader.getInstance().getGameDir().resolve("atlasdump-" + atlasID.getNamespace() + "-" + atlasID.getPath());
        if (!dir.toFile().mkdir()) {
            ctx.getSource().sendError(Component.literal("Failed to create the output directory!").withColor(TextColor.RED));
            return 0;
        }
        try {
            atlas.dumpContents(atlasID, dir);
        } catch (IOException e) {
            ctx.getSource().sendError(Component.literal("An I/O error occured trying to write the atlas dump!").withColor(TextColor.RED));
            return 0;
        }
        ctx.getSource().sendFeedback(Component.literal("Dumped texture atlas " + atlasID + " to game directory").withColor(TextColor.GREEN));
        return 1;
    }

    private static int dumpFBO(CommandContext<FabricClientCommandSource> ctx) {
        Identifier fboID = ctx.getArgument("fbo", Identifier.class);
        var fbo = FBOManager.getFBO(fboID);
        if (fbo == null) {
            ctx.getSource().sendError(Component.literal("No FBO found with ID " + fboID).withColor(TextColor.RED));
            return 0;
        }
        fbo.dumpCurrent();
        ctx.getSource().sendFeedback(Component.literal("Exported FBO " + fboID + " to game folder").withColor(TextColor.GREEN));
        return 1;
    }

    private static int debugFBO(CommandContext<FabricClientCommandSource> ctx) {
        Identifier fboID = ctx.getArgument("fbo", Identifier.class);
        var fbo = FBOManager.getFBO(fboID);
        if (fbo == null) {
            ctx.getSource().sendError(Component.literal("No FBO found with ID " + fboID).withColor(TextColor.RED));
            return 0;
        }
        fbo.debugGuiRender = !fbo.debugGuiRender;
        ctx.getSource().sendFeedback(Component.literal("Set debug UI to " + fbo.debugGuiRender + " for FBO " + fboID).withColor(TextColor.GREEN));
        return 1;
    }
}
