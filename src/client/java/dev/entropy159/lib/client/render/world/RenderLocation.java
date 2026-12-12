package dev.entropy159.lib.client.render.world;

import com.mojang.blaze3d.framegraph.FrameGraphBuilder;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import net.minecraft.client.renderer.chunk.ChunkSectionsToRender;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;

/// When in the rendering logic a renderer should execute
///
/// @see net.minecraft.client.renderer.LevelRenderer#addMainPass(FrameGraphBuilder, FeatureRenderDispatcher.PreparedFrame, GpuBufferSlice, ChunkSectionsToRender, boolean)
public enum RenderLocation {
    BEFORE_SOLID,
    BEFORE_TRANSLUCENT,
    BEFORE_OUTLINE,
    BEFORE_SEE_THROUGH,
    BEFORE_ALWAYS_ON_TOP,
    END
}
