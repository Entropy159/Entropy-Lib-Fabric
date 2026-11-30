package dev.entropy159.lib.client.mixin;

import dev.entropy159.lib.client.render.fbo.FBOManager;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public abstract class FBOCloseMixin {
    @Inject(method = "close", at = @At("TAIL"))
    private void closeFBOs(CallbackInfo ci) {
        FBOManager.closeAll();
    }
}
