package dev.entropy159.lib.client.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import dev.entropy159.lib.client.render.TextureAliases;
import net.minecraft.client.renderer.texture.atlas.SpriteSource;
import net.minecraft.client.renderer.texture.atlas.SpriteSourceList;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(SpriteSourceList.class)
public abstract class TextureAliasMixin {
    @Inject(method = "load", at = @At("RETURN"))
    private static void addPortalTextures(ResourceManager resourceManager, Identifier atlasId, CallbackInfoReturnable<SpriteSourceList> cir, @Local(name = "loaders") List<SpriteSource> loaders) {
        TextureAliases.addAll(atlasId, loaders::add);
    }
}
