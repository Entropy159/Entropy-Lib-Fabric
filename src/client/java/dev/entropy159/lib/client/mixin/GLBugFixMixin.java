package dev.entropy159.lib.client.mixin;

import com.mojang.renderpearl.backend.opengl.DirectStateAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(targets = "com.mojang.renderpearl.backend.opengl.GlCommandEncoder")
public abstract class GLBugFixMixin {
    //This bug was officially fixed in later versions but still exists on 26.3 :(
    @Redirect(method = "copyTextureToTexture", at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/backend/opengl/DirectStateAccess;blitFrameBuffers(IIIIIIIIIIII)V"))
    private void fixBug(DirectStateAccess instance, int readFbo, int drawFbo, int sourceX, int sourceY, int width, int height, int destX, int destY, int width2, int height2, int mask, int filter) {
        instance.blitFrameBuffers(readFbo, drawFbo, sourceX, sourceY, sourceX + width, sourceY + height, destX, destY, destX + width2, destY + height2, mask, filter);
    }
}
