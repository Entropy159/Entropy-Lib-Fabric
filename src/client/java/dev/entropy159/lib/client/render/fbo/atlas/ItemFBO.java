package dev.entropy159.lib.client.render.fbo.atlas;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;

/// An {@link #AtlasFBO} for the item atlas.
public class ItemFBO extends AtlasFBO {
    public static final RenderStateDataKey<Boolean> HAS_FBO_DATA = RenderStateDataKey.create(() -> "Has FBO");

    public ItemFBO(Identifier id, RenderPipeline pipeline) {
        super(id, pipeline);
    }

    public ItemFBO(ResourceKey<Item> id, RenderPipeline pipeline) {
        this(id.identifier(), pipeline);
    }

    public ItemFBO(Item item, RenderPipeline pipeline) {
        this(BuiltInRegistries.ITEM.getKey(item), pipeline);
    }

    @Override
    public String getAtlasPath() {
        return "items";
    }

    @Override
    public String getTextureSubpath() {
        return "item";
    }
}
