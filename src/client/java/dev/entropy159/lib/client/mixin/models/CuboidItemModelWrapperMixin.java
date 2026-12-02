package dev.entropy159.lib.client.mixin.models;

import dev.entropy159.lib.client.render.fbo.FBOManager;
import dev.entropy159.lib.client.render.fbo.atlas.ItemFBO;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.CuboidItemModelWrapper;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.resources.model.geometry.ItemQuads;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CuboidItemModelWrapper.class)
public abstract class CuboidItemModelWrapperMixin {
    @Shadow
    @Final
    private ItemQuads itemQuads;

    @Inject(method = "update", at = @At("TAIL"))
    private void addUpdateData(ItemStackRenderState output, ItemStack item, ItemModelResolver resolver, ItemDisplayContext displayContext, ClientLevel level, ItemOwner owner, int seed, CallbackInfo ci) {
        if (itemQuads.all().stream().anyMatch(quad -> FBOManager.textureHasFBO(quad.materialInfo().sprite().contents().name().withPath(p -> "textures/" + p + ".png")))) {
            output.setData(ItemFBO.HAS_FBO_DATA, true);
        }
    }
}
