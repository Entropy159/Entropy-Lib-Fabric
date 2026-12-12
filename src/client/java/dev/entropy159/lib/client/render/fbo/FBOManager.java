package dev.entropy159.lib.client.render.fbo;

import dev.entropy159.lib.EntropyLib;
import dev.entropy159.lib.client.render.RenderUtils;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.util.Unit;
import org.jetbrains.annotations.ApiStatus;

import java.util.LinkedHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BiConsumer;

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

    @ApiStatus.Internal
    public static void init() {
        LevelRenderEvents.BEFORE_RENDER_PASS.register(ctx -> {
            renderAll();
        });

        ResourceLoader.get(PackType.CLIENT_RESOURCES).registerReloadListener(EntropyLib.id("fbo_reload"), (currentReload, taskExecutor, preparationBarrier, reloadExecutor) -> preparationBarrier.wait(Unit.INSTANCE).thenRun(FBOManager::initLate));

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

        RenderUtils.addOnClose(FBOManager::closeAll);
    }

    private static void initEarly() {
        EntropyLib.LOGGER.info("Initializing early FBOs...");
        FBOS.values().stream().filter(fbo -> !fbo.lateInit()).forEach(FBO::init);
        earlyInitialized = true;
    }

    private static void initLate() {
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

    private static void renderAll() {
        FBOS.values().forEach(FBO::render);
    }

    private static void closeAll() {
        FBOS.values().forEach(FBO::close);
    }
}
