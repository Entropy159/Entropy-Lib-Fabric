package dev.entropy159.lib.client.render.fbo.atlas;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.resources.Identifier;

public class GuiFBO extends AtlasFBO {
    public GuiFBO(Identifier id, RenderPipeline pipeline) {
        super(id, pipeline);
    }

    @Override
    public String getAtlasPath() {
        return "gui";
    }

    @Override
    public String getTextureSubpath() {
        return "gui";
    }
}
