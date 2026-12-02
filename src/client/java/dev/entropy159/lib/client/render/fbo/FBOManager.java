package dev.entropy159.lib.client.render.fbo;

import dev.entropy159.lib.EntropyLib;
import net.minecraft.resources.Identifier;

import java.util.LinkedHashMap;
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
