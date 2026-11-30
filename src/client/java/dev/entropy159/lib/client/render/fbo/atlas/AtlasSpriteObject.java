package dev.entropy159.lib.client.render.fbo.atlas;

import com.mojang.renderpearl.api.textures.GpuTexture;

/// A generic wrapper for the {@link AtlasFBO} sprites so it can use more than just a TextureAtlasSprite.
/// Can be implemented onto other objects to use them in an AtlasFBO subclass.
public interface AtlasSpriteObject {
    int entropylib$getWidth();

    int entropylib$getHeight();

    int entropylib$getX();

    int entropylib$getY();

    int entropylib$getPadding();

    void entropylib$uploadOriginal(GpuTexture texture, int mipmap);
}
