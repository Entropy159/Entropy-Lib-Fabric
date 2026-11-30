package dev.entropy159.lib.client.mixin;

import com.mojang.renderpearl.api.textures.GpuTexture;
import dev.entropy159.lib.client.render.fbo.atlas.AtlasSpriteObject;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(TextureAtlasSprite.class)
public abstract class TextureAtlasSpriteMixin implements AtlasSpriteObject {
    @Shadow
    public abstract SpriteContents contents();

    @Shadow
    public abstract int getX();

    @Shadow
    public abstract int getY();

    @Shadow
    @Final
    private int padding;

    @Shadow
    public abstract void uploadFirstFrame(GpuTexture destination, int level);

    @Override
    public int entropylib$getWidth() {
        return contents().width();
    }

    @Override
    public int entropylib$getHeight() {
        return contents().height();
    }

    @Override
    public int entropylib$getX() {
        return getX();
    }

    @Override
    public int entropylib$getY() {
        return getY();
    }

    @Override
    public int entropylib$getPadding() {
        return padding;
    }

    @Override
    public void entropylib$uploadOriginal(GpuTexture texture, int mipmap) {
        uploadFirstFrame(texture, mipmap);
    }
}
