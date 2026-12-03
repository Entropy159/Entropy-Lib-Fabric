package dev.entropy159.lib.client.render.fbo;

import dev.entropy159.lib.EntropyLib;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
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
import net.minecraft.util.Unit;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BiConsumer;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.argument;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.literal;

public class FBOManager {
    private static final LinkedHashMap<Identifier, FBO> FBOS = new LinkedHashMap<>();
    private static boolean earlyInitialized = false;
    private static boolean lateInitialized = false;

    /// Registers an FBO for initialization and rendering. Returns the same FBO.
    public static <T extends FBO> T register(T fbo) {
        FBOS.putLast(fbo.getID(), fbo);
        if ((earlyInitialized && !fbo.lateInit()) || (lateInitialized && fbo.lateInit())) {
            fbo.init();
        }
        return fbo;
    }

    /// Registers an FBO for initialization and rendering and puts it at the start of the list so it renders before the others.
    public static <T extends FBO> T registerFirst(T fbo) {
        FBOS.putFirst(fbo.getID(), fbo);
        if ((earlyInitialized && !fbo.lateInit()) || (lateInitialized && fbo.lateInit())) {
            fbo.init();
        }
        return fbo;
    }

    public static void init() {
        LevelRenderEvents.BEFORE_RENDER_PASS.register(ctx -> {
            renderAll();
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
                                        forEach((id, fbo) -> builder.suggest(id.toString()));
                                        return builder.buildFuture();
                                    })
                                    .executes(ctx -> {
                                        Identifier fboID = ctx.getArgument("fbo", Identifier.class);
                                        var fbo = getFBO(fboID);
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
            forEach((id, fbo) -> {
                if (fbo.debugGuiRender) {
                    int size = 64;
                    int x = currentX.getAndAdd(size);
                    graphics.blit(fbo.getTextureLocation(), x, 0, x + size, size, 0, 1, 0, 1);
                }
            });
        });

        ClientLifecycleEvents.CLIENT_STARTED.register(client -> initEarly());
    }

    public static void initEarly() {
        EntropyLib.LOGGER.info("Initializing early FBOs...");
        FBOS.values().stream().filter(fbo -> !fbo.lateInit()).forEach(FBO::init);
        earlyInitialized = true;
    }

    public static void initLate() {
        EntropyLib.LOGGER.info("Initializing late FBOs...");
        FBOS.values().stream().filter(FBO::lateInit).forEach(FBO::init);
        lateInitialized = true;
    }

    public static FBO getFBO(Identifier id) {
        return FBOS.get(id);
    }

    public static boolean hasFBO(Identifier id) {
        return getFBO(id) != null;
    }

    public static boolean textureHasFBO(Identifier id) {
        return FBOS.values().stream().anyMatch(fbo -> fbo.modifiesTexture(id));
    }

    public static void forEach(BiConsumer<Identifier, FBO> action) {
        FBOS.forEach(action);
    }

    public static void renderAll() {
        FBOS.values().forEach(FBO::render);
    }

    public static void closeAll() {
        FBOS.values().forEach(FBO::close);
    }
}
