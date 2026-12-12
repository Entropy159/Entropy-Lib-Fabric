package dev.entropy159.lib.client.mixin;

import com.llamalad7.mixinextras.expression.Definition;
import com.llamalad7.mixinextras.expression.Expression;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.RenderPass;
import dev.entropy159.lib.client.render.world.InWorldRenderers;
import dev.entropy159.lib.client.render.world.RenderLocation;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.chunk.ChunkSectionsToRender;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
public class LevelRendererMixin {
    @Inject(method = "lambda$addMainPass$0", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LevelRenderer;executeSolid(Lnet/minecraft/client/renderer/chunk/ChunkSectionsToRender;Lnet/minecraft/client/renderer/feature/FeatureRenderDispatcher$PreparedFrame;Lcom/mojang/renderpearl/api/commands/RenderPass;)V"))
    private void beforeSolid(GpuBufferSlice terrainFog, boolean useImprovedTransparency, ChunkSectionsToRender chunkSectionsToRender, FeatureRenderDispatcher.PreparedFrame featureFrame, boolean hasAlwaysOnTopGizmos, boolean consistentDepthRequired, CallbackInfo ci, @Local(name = "renderPass") RenderPass pass) {
        InWorldRenderers.renderAll(RenderLocation.BEFORE_SOLID, pass);
    }

    @Inject(method = "lambda$addMainPass$0", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LevelRenderer;executeClassicTransparency(Lnet/minecraft/client/renderer/chunk/ChunkSectionsToRender;Lnet/minecraft/client/renderer/feature/FeatureRenderDispatcher$PreparedFrame;Lcom/mojang/renderpearl/api/commands/RenderPass;)V"))
    private void beforeClassicTransparency(GpuBufferSlice terrainFog, boolean useImprovedTransparency, ChunkSectionsToRender chunkSectionsToRender, FeatureRenderDispatcher.PreparedFrame featureFrame, boolean hasAlwaysOnTopGizmos, boolean consistentDepthRequired, CallbackInfo ci, @Local(name = "renderPass") RenderPass pass) {
        InWorldRenderers.renderAll(RenderLocation.BEFORE_TRANSLUCENT, pass);
    }

    @Inject(method = "lambda$addMainPass$0", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LevelRenderer;executeOit(Lnet/minecraft/client/renderer/chunk/ChunkSectionsToRender;Lnet/minecraft/client/renderer/feature/FeatureRenderDispatcher$PreparedFrame;)V"))
    private void beforeOIT(GpuBufferSlice terrainFog, boolean useImprovedTransparency, ChunkSectionsToRender chunkSectionsToRender, FeatureRenderDispatcher.PreparedFrame featureFrame, boolean hasAlwaysOnTopGizmos, boolean consistentDepthRequired, CallbackInfo ci) {
        InWorldRenderers.renderAll(RenderLocation.BEFORE_TRANSLUCENT);
    }

    @Inject(method = "lambda$addMainPass$0", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LevelRenderer;executeOutline(Lnet/minecraft/client/renderer/feature/FeatureRenderDispatcher$PreparedFrame;)V"))
    private void beforeOutline(GpuBufferSlice terrainFog, boolean useImprovedTransparency, ChunkSectionsToRender chunkSectionsToRender, FeatureRenderDispatcher.PreparedFrame featureFrame, boolean hasAlwaysOnTopGizmos, boolean consistentDepthRequired, CallbackInfo ci) {
        InWorldRenderers.renderAll(RenderLocation.BEFORE_OUTLINE);
    }

    @WrapOperation(method = "lambda$addMainPass$0", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/feature/FeatureRenderDispatcher$PreparedFrame;hasAnySeeThrough()Z"))
    private boolean beforeSeeThrough(FeatureRenderDispatcher.PreparedFrame instance, Operation<Boolean> original) {
        InWorldRenderers.renderAll(RenderLocation.BEFORE_SEE_THROUGH);
        return original.call(instance);
    }

    @Definition(id = "hasAlwaysOnTopGizmos", local = @Local(type = boolean.class, name = "hasAlwaysOnTopGizmos", argsOnly = true))
    @Expression("hasAlwaysOnTopGizmos")
    @ModifyExpressionValue(method = "lambda$addMainPass$0", at = @At("MIXINEXTRAS:EXPRESSION"))
    private boolean beforeAlwaysOnTop(boolean original) {
        InWorldRenderers.renderAll(RenderLocation.BEFORE_ALWAYS_ON_TOP);
        return original;
    }

    @Inject(method = "lambda$addMainPass$0", at = @At("TAIL"))
    private void end(GpuBufferSlice terrainFog, boolean useImprovedTransparency, ChunkSectionsToRender chunkSectionsToRender, FeatureRenderDispatcher.PreparedFrame featureFrame, boolean hasAlwaysOnTopGizmos, boolean consistentDepthRequired, CallbackInfo ci) {
        InWorldRenderers.renderAll(RenderLocation.END);
        InWorldRenderers.closeAll();
    }
}
