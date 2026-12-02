package dev.entropy159.lib.client.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import dev.entropy159.lib.client.render.fbo.atlas.ItemFBO;
import net.minecraft.client.gui.render.DynamicAtlasAllocator;
import net.minecraft.client.gui.render.GuiItemAtlas;
import net.minecraft.client.renderer.item.TrackingItemStackRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(GuiItemAtlas.class)
public abstract class GuiItemAtlasMixin {
    @Redirect(method = "getOrUpdate", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/render/DynamicAtlasAllocator$Slot;state()Lnet/minecraft/client/gui/render/DynamicAtlasAllocator$SlotState;"))
    private DynamicAtlasAllocator.SlotState updateFBOSlots(DynamicAtlasAllocator.Slot slot, @Local(argsOnly = true, name = "item") TrackingItemStackRenderState item) {
        assert slot != null;
        if (item.getDataOrDefault(ItemFBO.HAS_FBO_DATA, false)) {
            return DynamicAtlasAllocator.SlotState.STALE;
        }
        return slot.state();
    }
}
