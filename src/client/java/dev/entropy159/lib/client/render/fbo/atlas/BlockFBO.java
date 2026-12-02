package dev.entropy159.lib.client.render.fbo.atlas;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;

/// An {@link #AtlasFBO} for the block atlas.
public class BlockFBO extends AtlasFBO {
    public BlockFBO(Identifier id, RenderPipeline pipeline) {
        super(id, pipeline);
    }

    public BlockFBO(ResourceKey<Block> id, RenderPipeline pipeline) {
        this(id.identifier(), pipeline);
    }

    public BlockFBO(Block block, RenderPipeline pipeline) {
        this(BuiltInRegistries.BLOCK.getKey(block), pipeline);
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
