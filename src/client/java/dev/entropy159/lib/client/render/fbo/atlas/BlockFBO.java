package dev.entropy159.lib.client.render.fbo.atlas;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.resources.Identifier;

/// An {@link #AtlasFBO} for the block atlas.
public class BlockFBO extends AtlasFBO {
    public BlockFBO(Identifier id, RenderPipeline pipeline) {
        super(id, pipeline);
    }

    @Override
    public String getAtlasPath() {
        return "blocks";
    }

    @Override
    public String getTextureSubpath() {
        return "block";
    }
}
