package dev.entropy159.lib.client.render.fbo.atlas;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import dev.entropy159.lib.EntropyLib;
import dev.entropy159.lib.client.render.fbo.FBO;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.Identifier;
import org.apache.commons.lang3.NotImplementedException;

import java.util.Arrays;

/// An {@link FBO} that renders to a specific texture on an atlas. This is an abstract class meant to be extended for specific atlases.
public abstract class AtlasFBO extends FBO {
    /// Basic pipeline, same as {@link FBO#BASIC_PIPELINE_SNIPPET} but with Sampler0.
    public static final RenderPipeline.Snippet BASIC_PIPELINE_SNIPPET = createBasicSnippet();
    /// Same as {@link #BASIC_PIPELINE_SNIPPET} but with Sampler1.
    public static final RenderPipeline.Snippet SAMPLER1_PIPELINE_SNIPPET = createSampler1Snippet();

    /// texture + color
    public static final Identifier ADD_CONSTANT_FRAGMENT = EntropyLib.id("fbo/add_constant");
    /// texture + (overlay * color)
    public static final Identifier ADD_OVERLAY_FRAGMENT = EntropyLib.id("fbo/add_overlay");
    /// texture * color
    public static final Identifier MULT_CONSTANT_FRAGMENT = EntropyLib.id("fbo/mult_constant");
    /// texture + (overlay * color)
    public static final Identifier MULT_OVERLAY_FRAGMENT = EntropyLib.id("fbo/mult_overlay");

    /// Basic pipeline, uses {@link #BASIC_VERTEX} and {@link #MULT_CONSTANT_FRAGMENT} to multiply texture by color.
    public static final RenderPipeline BASIC_PIPELINE = RenderPipelines.register(RenderPipeline.builder(BASIC_PIPELINE_SNIPPET)
            .withLocation(EntropyLib.id("pipeline/basic"))
            .withVertexShader(BASIC_VERTEX)
            .withFragmentShader(MULT_CONSTANT_FRAGMENT)
            .build());
    /// @see #ADD_CONSTANT_FRAGMENT
    public static final RenderPipeline ADD_CONSTANT_PIPELINE = RenderPipelines.register(RenderPipeline.builder(BASIC_PIPELINE_SNIPPET)
            .withLocation(EntropyLib.id("pipeline/add_constant"))
            .withVertexShader(BASIC_VERTEX)
            .withFragmentShader(ADD_CONSTANT_FRAGMENT)
            .build());
    /// @see #ADD_OVERLAY_FRAGMENT
    public static final RenderPipeline ADD_OVERLAY_PIPELINE = RenderPipelines.register(RenderPipeline.builder(SAMPLER1_PIPELINE_SNIPPET)
            .withLocation(EntropyLib.id("pipeline/add_overlay"))
            .withVertexShader(BASIC_VERTEX)
            .withFragmentShader(ADD_OVERLAY_FRAGMENT)
            .build());
    /// @see #MULT_OVERLAY_FRAGMENT
    public static final RenderPipeline MULT_OVERLAY_PIPELINE = RenderPipelines.register(RenderPipeline.builder(SAMPLER1_PIPELINE_SNIPPET)
            .withLocation(EntropyLib.id("pipeline/mult_overlay"))
            .withVertexShader(BASIC_VERTEX)
            .withFragmentShader(MULT_OVERLAY_FRAGMENT)
            .build());

    protected GpuTexture originalTexture;
    protected GpuTextureView originalTextureView;

    public AtlasFBO(Identifier id, RenderPipeline pipeline) {
        super(id, pipeline, 16, 16);
    }

    @Override
    public void init() {
        var sprite = getAtlasSprite();
        resize(sprite.entropylib$getWidth(), sprite.entropylib$getHeight());
        super.init();
    }

    @Override
    public void render() {
        if (!shouldRender()) {
            return;
        }

        getPreRender().run();

        AtlasFBOTarget target = (AtlasFBOTarget) getTarget();
        if (target == null) {
            init();
            target = (AtlasFBOTarget) getTarget();
        }
        if (target.width != getWidth() || target.height != getHeight()) {
            target.resize(getWidth(), getHeight());
        }
        if (target.getColorTexture() == null) {
            EntropyLib.LOGGER.error("Render target color texture for FBO {} is null, cannot render!", getID());
            getPostRender().run();
            return;
        }
        if (target.getColorTextureView() == null) {
            EntropyLib.LOGGER.error("Render target color texture view for FBO {} is null, cannot render!", getID());
            getPostRender().run();
            return;
        }

        var sprite = getAtlasSprite();

        int padding = sprite.entropylib$getPadding();

        GpuTexture source = target.getColorTexture();
        GpuTexture destination = getAtlasTexture();

        int width = sprite.entropylib$getWidth();
        int height = sprite.entropylib$getHeight();

        if (getWidth() != width || getHeight() != height) {
            resize(width, height);
        }

        if (originalTexture == null) {
            originalTexture = RenderSystem.getDevice().createTexture(getID().toString() + " FBO original texture", 15, GpuFormat.RGBA8_UNORM, sprite.entropylib$getWidth(), sprite.entropylib$getHeight(), 1, 1);
        }
        if (originalTextureView == null) {
            originalTextureView = RenderSystem.getDevice().createTextureView(originalTexture);
        }
        sprite.entropylib$uploadOriginal(originalTexture, 0);

        for (int mip = 0; mip < source.getMipLevels(); mip++) {
            renderInternal(target.getView(mip), new RenderPass.RenderArea(0, 0, source.getWidth(mip), source.getHeight(mip)), pass -> {
                pass.setUniform("Sampler0", originalTextureView, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
                getUniforms().accept(pass);
            });
        }

        int x = sprite.entropylib$getX() + padding;
        int y = sprite.entropylib$getY() + padding;

        var encoder = RenderSystem.getDevice().createCommandEncoder();
        for (int mip = 0; mip < Math.min(source.getMipLevels(), destination.getMipLevels()); mip++) {
            int scale = 1 << mip;

            int mipX = x / scale;
            int mipY = y / scale;

            int mipWidth = Math.max(1, width >> mip);
            int mipHeight = Math.max(1, height >> mip);

            encoder.copyTextureToTexture(source, destination, mip, mipX, mipY, 0, 0, mipWidth, mipHeight);

            if (padding > 0) {
                encoder.copyTextureToTexture(source, destination, mip, mipX - 1, mipY, 0, 0, 1, mipHeight);
                encoder.copyTextureToTexture(source, destination, mip, mipX, mipY - 1, 0, 0, mipWidth, 1);
                encoder.copyTextureToTexture(source, destination, mip, mipX + mipWidth, mipY, mipWidth - 1, 0, 1, mipHeight);
                encoder.copyTextureToTexture(source, destination, mip, mipX, mipY + mipHeight, 0, mipHeight - 1, mipWidth, 1);
            }
        }
        encoder.submit();

        getPostRender().run();
    }

    @Override
    protected FBOTarget createTarget() {
        return new AtlasFBOTarget(this);
    }

    @Override
    public boolean modifiesTexture(Identifier id) {
        return super.modifiesTexture(id) || id.getPath().matches("textures/" + getTextureSubpath() + "/.*");
    }

    /// Gets the subpath of the atlas, e.g. "blocks" for the block atlas
    ///
    /// @see #getAtlasLocation()
    public abstract String getAtlasPath();

    /// Gets the subpath for the textures.
    ///
    /// @see #getTextureLocation()
    public abstract String getTextureSubpath();

    /// The location of the atlas to modify.
    ///
    /// @see #getAtlas()
    public Identifier getAtlasLocation() {
        return Identifier.withDefaultNamespace(getAtlasPath());
    }

    /// The atlas to modify.
    public AbstractTexture getAtlas() {
        return Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(getAtlasLocation());
    }

    /// The GpuTexture of the atlas to render to.
    public GpuTexture getAtlasTexture() {
        return getAtlas().getTexture();
    }

    public Identifier getAtlasSpriteLocation() {
        return getID().withPath(p -> getTextureSubpath() + "/" + p);
    }

    /// Gets the sprite in the atlas. If {@link #getAtlas()} does not return a TextureAtlas then this must be overridden too.
    ///
    /// @see #getAtlas()
    public AtlasSpriteObject getAtlasSprite() {
        if (getAtlas() instanceof TextureAtlas texAtlas) {
            return (AtlasSpriteObject) texAtlas.getSprite(getAtlasSpriteLocation());
        }
        throw new NotImplementedException("If getAtlas() is changed to not return a TextureAtlas, then getAtlasSprite() must also be changed to return a valid SpriteObject!");
    }

    @Override
    public boolean lateInit() {
        return true;
    }

    @Override
    public void close() {
        super.close();
        if (originalTexture != null) {
            originalTexture.close();
            originalTexture = null;
        }
        if (originalTextureView != null) {
            originalTextureView.close();
            originalTextureView = null;
        }
    }

    private static RenderPipeline.Snippet createBasicSnippet() {
        return RenderPipeline.builder(FBO.BASIC_PIPELINE_SNIPPET)
                .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
                .buildSnippet();
    }

    private static RenderPipeline.Snippet createSampler1Snippet() {
        return RenderPipeline.builder(BASIC_PIPELINE_SNIPPET)
                .withBindGroupLayout(BindGroupLayouts.SAMPLER1)
                .buildSnippet();
    }

    /// Extension of {@link dev.entropy159.lib.client.render.fbo.FBO.FBOTarget} to also generate mipmap views.
    public static class AtlasFBOTarget extends FBOTarget {
        private GpuTextureView[] views;

        public AtlasFBOTarget(FBO fbo) {
            super(fbo);
        }

        @Override
        public void createBuffers(final int width, final int height) {
            RenderSystem.assertOnRenderThread();
            GpuDevice device = RenderSystem.getDevice();
            int maxTextureSize = device.getDeviceInfo().limits().maxTextureSize();
            if (width > 0 && width <= maxTextureSize && height > 0 && height <= maxTextureSize) {
                this.width = width;
                this.height = height;
                int mips = calculateMipLevels();
                if (this.colorFormat != null) {
                    this.colorTexture = device.createTexture(() -> this.label + " / Color", 15, this.colorFormat, width, height, 1, mips);
                    if (views != null) {
                        Arrays.asList(views).forEach(GpuTextureView::close);
                    }
                    views = new GpuTextureView[mips];
                    for (int mip = 0; mip < mips; mip++) {
                        views[mip] = device.createTextureView(colorTexture, mip, 1);
                    }
                    this.colorTextureView = views[0];
                }
            } else {
                throw new IllegalArgumentException("Window " + width + "x" + height + " size out of bounds (max. size: " + maxTextureSize + ")");
            }
        }

        @Override
        public void destroyBuffers() {
            super.destroyBuffers();
            if (views != null) {
                Arrays.asList(views).forEach(GpuTextureView::close);
                views = null;
            }
        }

        public GpuTextureView getView(int mip) {
            if (mip >= views.length) {
                return colorTextureView;
            }
            return views[mip];
        }

        protected int calculateMipLevels() {
            return 1 + (int) Math.floor(Math.log(Math.max(width, height)) / Math.log(2));
        }
    }
}
