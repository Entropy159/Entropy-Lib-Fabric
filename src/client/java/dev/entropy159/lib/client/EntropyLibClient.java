package dev.entropy159.lib.client;

import dev.entropy159.lib.EntropyLib;
import dev.entropy159.lib.client.render.fbo.FBOManager;
import dev.entropy159.lib.client.render.fbo.atlas.AtlasFBO;
import dev.entropy159.lib.client.render.fbo.atlas.BlockFBO;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.arguments.IdentifierArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.util.ARGB;
import net.minecraft.util.Unit;
import net.minecraft.util.Util;

import java.awt.*;
import java.io.IOException;
import java.util.concurrent.atomic.AtomicInteger;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.argument;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.literal;

public class EntropyLibClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        LevelRenderEvents.BEFORE_RENDER_PASS.register(ctx -> {
            FBOManager.renderAll();
        });

        ResourceLoader.get(PackType.CLIENT_RESOURCES).registerReloadListener(EntropyLib.id("fbo_reload"), (currentReload, taskExecutor, preparationBarrier, reloadExecutor) -> preparationBarrier.wait(Unit.INSTANCE).thenRun(FBOManager::initLate));

        ClientCommandRegistrationCallback.EVENT.register(((dispatcher, context) -> {
            dispatcher.register(literal("entropylib")
                    .then(literal("dumpatlas")
                            .then(argument("atlas", IdentifierArgument.id())
                                    .suggests((ctx, builder) -> {
                                        Minecraft.getInstance().getAtlasManager().forEach((id, atlas) -> {
                                            builder.suggest(id.toString());
                                        });
                                        return builder.buildFuture();
                                    })
                                    .executes(ctx -> {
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
                                    })
                            )
                    ).then(literal("debugfbo")
                            .then(argument("fbo", IdentifierArgument.id())
                                    .suggests((ctx, builder) -> {
                                        FBOManager.forEach((id, fbo) -> builder.suggest(id.toString()));
                                        return builder.buildFuture();
                                    })
                                    .executes(ctx -> {
                                        Identifier fboID = ctx.getArgument("fbo", Identifier.class);
                                        var fbo = FBOManager.getFBO(fboID);
                                        if (fbo == null) {
                                            ctx.getSource().sendError(Component.literal("No FBO found with ID " + fboID).withColor(TextColor.RED));
                                            return 0;
                                        }
                                        fbo.debugGuiRender = !fbo.debugGuiRender;
                                        ctx.getSource().sendFeedback(Component.literal("Set debug UI to " + fbo.debugGuiRender + " for FBO " + fboID).withColor(TextColor.GREEN));
                                        return 1;
                                    })
                            )
                    )
            );
        }));

        HudElementRegistry.addLast(EntropyLib.id("fbo_debug"), (graphics, delta) -> {
            AtomicInteger currentX = new AtomicInteger();
            FBOManager.forEach((id, fbo) -> {
                if (fbo.debugGuiRender) {
                    int size = 64;
                    int x = currentX.getAndAdd(size);
                    graphics.blit(fbo.getTextureLocation(), x, 0, x + size, size, 0, 1, 0, 1);
                }
            });
        });

        FBOManager.initEarly();

        var testFBO = FBOManager.register(new BlockFBO(Identifier.withDefaultNamespace("birch_planks"), AtlasFBO.BASIC_PIPELINE));
        LevelRenderEvents.BEFORE_RENDER_PASS.register(ctx -> {
            float hue = Util.getMillis() / 5000f;
            testFBO.setColor(ARGB.color(255, Color.HSBtoRGB(hue, 1, 1)));
        });
    }
}