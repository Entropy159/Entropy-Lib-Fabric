package dev.entropy159.lib.client.render.fbo;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.TextureUtil;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.*;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import com.mojang.renderpearl.api.vertex.VertexFormat;
import dev.entropy159.lib.EntropyLib;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector4f;
import org.jspecify.annotations.NonNull;

import java.nio.file.Path;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.function.Consumer;
import java.util.function.Supplier;

/// A handler to render shaders to textures. You can use this class or check out some subclasses for specific use cases.
/// If extending this class, try to use getter methods instead of instance variables for easier subclassing.
public class FBO {
    /// Blend function to overwrite destination while keeping source color and transparency.
    public static final BlendFunction OVERWRITE = new BlendFunction(BlendFactor.ONE, BlendFactor.ZERO);

    /// Snippet for easy render pipeline creation.
    public static final RenderPipeline.Snippet BASIC_PIPELINE_SNIPPET = createBasicSnippet();

    /// Basic vertex shader location. Gives vertexColor (The color set in the FBO) and texCoord0 (texture coordinates from 0-1)
    public static final Identifier BASIC_VERTEX = EntropyLib.id("fbo/basic");

    private final Identifier id;
    private RenderPipeline pipeline;
    private int width;
    private int height;
    private @Nullable Integer clearColor = null;
    private int color = 0xFFFFFFFF;
    private final GpuFormat colorFormat;
    private final VertexFormat vertexFormat;
    private Runnable preRender = () -> {
    };
    private Consumer<RenderPass> uniforms = pass -> {
    };
    private Runnable postRender = () -> {
    };
    private Supplier<Boolean> shouldRender = () -> true;
    private FBOTarget target;
    public boolean debugGuiRender = false;
    private boolean dumpNextFrame = false;

    public FBO(Identifier id, RenderPipeline pipeline, int width, int height, VertexFormat vertexFormat, GpuFormat colorFormat, GpuFormat depthFormat) {
        if (!colorFormat.hasColorAspect()) {
            throw new IllegalArgumentException("Invalid color format: " + colorFormat);
        }
        if (depthFormat != null && !depthFormat.hasDepthAspect()) {
            throw new IllegalArgumentException("Invalid depth format: " + depthFormat);
        }

        this.id = id;
        this.pipeline = pipeline;
        this.width = width;
        this.height = height;
        this.vertexFormat = vertexFormat;
        this.colorFormat = colorFormat;
    }

    public FBO(Identifier id, RenderPipeline pipeline, int width, int height, VertexFormat vertexFormat) {
        this(id, pipeline, width, height, vertexFormat, GpuFormat.RGBA8_UNORM, GpuFormat.D32_FLOAT);
    }

    public FBO(Identifier id, RenderPipeline pipeline, int width, int height) {
        this(id, pipeline, width, height, pipeline.getVertexFormatBinding(0));
    }

    /// Initializes render target and registers the dynamic texture.
    public void init() {
        Optional.ofNullable(getTarget()).ifPresent(RenderTarget::destroyBuffers);
        target = createTarget();
        Minecraft.getInstance().getTextureManager().register(getTextureLocation(), createTexture());
    }

    /// Override to use a subclass of FBOTarget.
    protected FBOTarget createTarget() {
        return new FBOTarget(this);
    }

    /// Override to use a subclass of FBOTexture.
    protected FBOTexture createTexture() {
        return new FBOTexture(this);
    }

    public void render() {
        if (!shouldRender()) {
            return;
        }
        getPreRender().run();
        var target = getTarget();
        if (target == null) {
            init();
            target = getTarget();
        }
        if (target.width != getWidth() || target.height != getHeight()) {
            target.resize(getWidth(), getHeight());
        }
        if (target.getColorTextureView() == null) {
            EntropyLib.LOGGER.error("Render target color view for FBO {} is null, cannot render!", getID());
            getPostRender().run();
            return;
        }

        renderInternal(target.getColorTextureView(), new RenderPass.RenderArea(0, 0, target.width, target.height), getUniforms());

        if (dumpNextFrame) {
            dumpNextFrame = false;
            var folder = FabricLoader.getInstance().getGameDir().resolve("fbo-dumps");
            dumpContents(folder);
        }

        getPostRender().run();
    }

    /// Does the actual rendering logic, this is the shared part of the rendering code for this and AtlasFBO.
    protected void renderInternal(GpuTextureView target, RenderPass.RenderArea renderArea, Consumer<RenderPass> uniforms) {
        try (var allocator = ByteBufferBuilder.exactlySized(4 * getVertexFormat().getVertexSize())) {
            BufferBuilder builder = new BufferBuilder(allocator, getPipeline().getPrimitiveTopology(), getVertexFormat());
            addVertex(builder, 0, 0);
            addVertex(builder, 1, 0);
            addVertex(builder, 1, 1);
            addVertex(builder, 0, 1);

            try (var data = builder.buildOrThrow()) {
                try (var vertexBuffer = RenderSystem.getDevice().createBuffer(() -> "FBO vertex buffer", GpuBuffer.USAGE_VERTEX, data.vertexBuffer())) {
                    var indices = data.indexBuffer();
                    try (var indexBuffer = indices == null ? null : RenderSystem.getDevice().createBuffer(() -> "FBO index buffer", GpuBuffer.USAGE_INDEX, indices)) {
                        var encoder = RenderSystem.getDevice().createCommandEncoder();
                        try (RenderPass pass = encoder.createRenderPass(() -> "FBO " + getID().toString(), target, Optional.ofNullable(getClearColor()).map(c -> new Vector4f(ARGB.red(c) / 255f, ARGB.green(c) / 255f, ARGB.blue(c) / 255f, ARGB.alpha(c) / 255f)), null, OptionalDouble.empty(), renderArea)) {
                            pass.setPipeline(RenderSystem.getCompiledPipeline(getPipeline()));
                            pass.setVertexBuffer(0, vertexBuffer.slice());
                            RenderSystem.bindDefaultUniforms(pass);
                            uniforms.accept(pass);
                            if (indexBuffer == null) {
                                pass.draw(4, 1, 0, 0);
                            } else {
                                pass.setIndexBuffer(indexBuffer, data.drawState().indexType());
                                pass.drawIndexed(data.drawState().indexCount(), 1, 0, 0, 0);
                            }
                        }
                        encoder.submit();
                    }
                }
            }
        }
    }

    /// Called to add a vertex, split into a separate method for subclasses to override if needed.
    protected void addVertex(BufferBuilder builder, int x, int y) {
        var format = getVertexFormat();
        int normalizedX = x * 2 - 1;
        int normalizedY = y * 2 - 1;
        var consumer = builder.addVertex(normalizedX, normalizedY, 0);
        format.getElements().forEach(element -> {
            switch (element.name()) {
                case DefaultVertexFormat.COLOR_SEMANTIC_NAME -> consumer.setColor(getColor());
                case DefaultVertexFormat.UV0_SEMANTIC_NAME -> consumer.setUv(x, y);
                case DefaultVertexFormat.UV1_SEMANTIC_NAME -> consumer.setOverlay(OverlayTexture.NO_OVERLAY);
                case DefaultVertexFormat.UV2_SEMANTIC_NAME -> consumer.setLight(LightCoordsUtil.FULL_BRIGHT);
                case DefaultVertexFormat.NORMAL_SEMANTIC_NAME -> consumer.setNormal(0, 0, 1);
                case DefaultVertexFormat.LINE_WIDTH_SEMANTIC_NAME -> consumer.setLineWidth(1);
            }
        });
    }

    public Identifier getID() {
        return id;
    }

    public Identifier getTextureLocation() {
        return getID().withPath(s -> "textures/fbo/" + s + ".png");
    }

    /// Whether this FBO modifies the given texture location. Used for updating items in GUIs
    public boolean modifiesTexture(Identifier id) {
        return id.equals(getTextureLocation());
    }

    public FBOTarget getTarget() {
        return target;
    }

    public RenderPipeline getPipeline() {
        return pipeline;
    }

    public FBO setPipeline(RenderPipeline pipeline) {
        this.pipeline = pipeline;
        return this;
    }

    public VertexFormat getVertexFormat() {
        return vertexFormat;
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    public GpuFormat getColorFormat() {
        return colorFormat;
    }

    public FBO resize(int width, int height) {
        this.width = width;
        this.height = height;
        return this;
    }

    public @Nullable Integer getClearColor() {
        return clearColor;
    }

    /// The clear color is what shows if the shader does not render to that pixel.
    public FBO setClearColor(@Nullable Integer color) {
        clearColor = color;
        return this;
    }

    public int getColor() {
        return color;
    }

    /// The color passed to the shader, for the base shaders it's the color modifier for the overlay textures.
    public FBO setColor(int color) {
        this.color = color;
        return this;
    }

    public Runnable getPreRender() {
        return preRender;
    }

    /// Sets the code to run before rendering each frame.
    public FBO setPreRender(Runnable preRender) {
        this.preRender = preRender;
        return this;
    }

    /// Add a runnable to run after rendering each frame, appends to the end of the current value.
    public FBO appendPreRender(Runnable preRender) {
        var previous = getPreRender();
        setPreRender(() -> {
            previous.run();
            preRender.run();
        });
        return this;
    }

    /// Add a runnable to run after rendering each frame, appends to the start of the current value.
    public FBO prependPreRender(Runnable preRender) {
        var previous = getPreRender();
        setPreRender(() -> {
            preRender.run();
            previous.run();
        });
        return this;
    }

    public Consumer<RenderPass> getUniforms() {
        return uniforms;
    }

    /// Sets the function called to set custom uniforms for the shader.
    public FBO setUniforms(Consumer<RenderPass> uniforms) {
        this.uniforms = uniforms;
        return this;
    }

    /// Adds to the function called to set custom uniforms for the shader, added to the end of the current value.
    public FBO appendUniforms(Consumer<RenderPass> uniforms) {
        var previous = getUniforms();
        setUniforms(pass -> {
            previous.accept(pass);
            uniforms.accept(pass);
        });
        return this;
    }

    /// Adds to the function called to set custom uniforms for the shader, added to the start of the current value.
    public FBO prependUniforms(Consumer<RenderPass> uniforms) {
        var previous = getUniforms();
        setUniforms(pass -> {
            uniforms.accept(pass);
            previous.accept(pass);
        });
        return this;
    }

    public Runnable getPostRender() {
        return postRender;
    }

    /// Sets the function called after rendering each frame.
    public FBO setPostRender(Runnable postRender) {
        this.postRender = postRender;
        return this;
    }

    /// Adds to the end of the function called after rendering each frame.
    public FBO appendPostRender(Runnable postRender) {
        var previous = getPostRender();
        setPostRender(() -> {
            previous.run();
            postRender.run();
        });
        return this;
    }

    /// Adds to the start the function called after rendering each frame.
    public FBO prependPostRender(Runnable postRender) {
        var previous = getPostRender();
        setPostRender(() -> {
            postRender.run();
            previous.run();
        });
        return this;
    }

    /// Shortcut for setting a texture as a sampler uniform.
    /// Sets the uniform but also gets the texture before rendering to prevent trying to load a texture during rendering.
    ///
    /// @param name The name of the sampler's uniform
    /// @param id   The location of the texture
    public FBO setSampler(String name, Identifier id, FilterMode filterMode) {
        appendPreRender(() -> Minecraft.getInstance().getTextureManager().getTexture(id));
        appendUniforms(pass -> pass.setUniform(name, Minecraft.getInstance().getTextureManager().getTexture(id).getTextureView(), RenderSystem.getSamplerCache().getClampToEdge(filterMode)));
        return this;
    }

    /// Calls {@link #setSampler(String, Identifier, FilterMode)} with the filter mode as NEAREST.
    public FBO setSampler(String name, Identifier id) {
        return setSampler(name, id, FilterMode.NEAREST);
    }

    /// Sets the condition for whether the FBO should render.
    public void setShouldRender(Supplier<Boolean> condition) {
        this.shouldRender = condition;
    }

    public boolean shouldRender() {
        return shouldRender.get();
    }

    /// Whether to call {@link #init()} after resource loading. If false, will initialize during mod initialization.
    public boolean lateInit() {
        return false;
    }

    public void close() {
        var target = getTarget();
        if (target != null) {
            target.destroyBuffers();
        }
    }

    public void dumpCurrent() {
        dumpNextFrame = true;
    }

    protected void dumpContents(Path folder) {
        folder.toFile().mkdir();
        var texture = getTarget().getColorTexture();
        if (texture != null) {
            TextureUtil.writeAsPNG(folder, getID().toLanguageKey(), texture, texture.getMipLevels(), color -> color);
        }
    }

    private static RenderPipeline.Snippet createBasicSnippet() {
        return RenderPipeline.builder()
                .withBindGroupLayout(BindGroupLayouts.GLOBALS)
                .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR)
                .withPrimitiveTopology(PrimitiveTopology.TRIANGLE_FAN)
                .withDepthStencilState(Optional.empty())
                .withColorTargetState(new ColorTargetState(OVERWRITE))
                .withCull(false)
                .buildSnippet();
    }

    /// Dynamic texture that points to the FBO's render target.
    public static class FBOTexture extends AbstractTexture {
        private final FBO fbo;

        public FBOTexture(FBO fbo) {
            this.fbo = fbo;
        }

        @Override
        public @NonNull GpuTexture getTexture() {
            return Objects.requireNonNull(fbo.getTarget().getColorTexture());
        }

        @Override
        public @NonNull GpuTextureView getTextureView() {
            return Objects.requireNonNull(fbo.getTarget().getColorTextureView());
        }
    }

    /// A simple render target for the FBO to render to.
    public static class FBOTarget extends RenderTarget {
        protected final FBO fbo;

        public FBOTarget(FBO fbo) {
            super("FBO " + fbo.getID().toString(), fbo.getColorFormat(), null);
            this.fbo = fbo;
            resize(fbo.getWidth(), fbo.getHeight());
        }
    }
}
