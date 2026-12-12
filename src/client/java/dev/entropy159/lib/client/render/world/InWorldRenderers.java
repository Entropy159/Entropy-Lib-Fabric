package dev.entropy159.lib.client.render.world;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.commands.RenderPass;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelExtractionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.ApiStatus;

import java.util.*;
import java.util.function.Function;

/// Registration and management for {@link InWorldRenderer}s
public class InWorldRenderers {
    private static final HashMap<Identifier, InWorldRenderer<?>> RENDERERS = new HashMap<>();
    private static final List<InWorldRenderer<?>> TO_CLOSE = new ArrayList<>();

    @ApiStatus.Internal
    public static void init() {
        LevelExtractionEvents.END_EXTRACTION.register(ctx -> {
            RENDERERS.forEach((id, renderer) -> renderer.extract(ctx));
        });
        LevelRenderEvents.BEFORE_RENDER_PASS.register(ctx -> {
            RENDERERS.forEach((id, renderer) -> renderer.prepare(ctx));
        });
    }

    public static <T extends InWorldRenderer<?>> T register(Identifier id, Function<Identifier, T> constructor) {
        if (RENDERERS.containsKey(id)) {
            throw new IllegalArgumentException("In-world renderer with ID " + id + " is already registered!");
        }
        T renderer = constructor.apply(id);
        RENDERERS.put(id, renderer);
        return renderer;
    }

    @ApiStatus.Internal
    public static void renderAll(RenderLocation location) {
        var target = Minecraft.getInstance().gameRenderer.mainRenderTarget();
        List<InWorldRenderer<?>> toClose = new ArrayList<>();
        try (var pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> "In-world rendering " + location.name(), target.getColorTextureView(), Optional.empty(), target.getDepthTextureView(), OptionalDouble.empty())) {
            renderAll(location, pass, toClose);
        } finally {
            toClose.forEach(InWorldRenderer::endFrame);
        }
    }

    @ApiStatus.Internal
    public static void renderAll(RenderLocation location, RenderPass pass) {
        renderAll(location, pass, TO_CLOSE);
    }

    private static void renderAll(RenderLocation location, RenderPass pass, List<InWorldRenderer<?>> toClose) {
        RENDERERS.forEach((id, renderer) -> {
            if (renderer.getRenderLocation() == location) {
                renderer.draw(pass);
                toClose.add(renderer);
            }
        });
    }

    @ApiStatus.Internal
    public static void closeAll() {
        TO_CLOSE.forEach(InWorldRenderer::endFrame);
    }
}
