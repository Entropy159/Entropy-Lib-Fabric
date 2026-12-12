package dev.entropy159.lib.client.render.world;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelExtractionContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelTerrainRenderContext;
import net.minecraft.client.renderer.StagedVertexBuffer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

import java.util.function.Function;

/// Utility class for easier in-world rendering. Make a subclass and register it with {@link InWorldRenderers#register(Identifier, Function)}
///
/// @param <T> The render state to hold data for rendering
public abstract class InWorldRenderer<T> {
    protected final Identifier id;
    protected final StagedVertexBuffer buffer;
    protected StagedVertexBuffer.Draw draw = null;
    protected T state = null;

    public InWorldRenderer(Identifier id) {
        this.id = id;
        this.buffer = new StagedVertexBuffer(() -> "In-world renderer " + id, getBufferSize());
    }

    protected int getBufferSize() {
        return RenderType.SMALL_BUFFER_SIZE;
    }

    /// The render pipeline to use for rendering.
    protected abstract RenderPipeline getPipeline();

    protected RenderLocation getRenderLocation() {
        return RenderLocation.BEFORE_OUTLINE;
    }

    protected void extract(LevelExtractionContext context) {
        state = extractState(context);
    }

    /// Extract the render state for rendering
    protected abstract T extractState(LevelExtractionContext context);

    protected void prepare(LevelTerrainRenderContext context) {
        draw = null;
        if (state == null) {
            return;
        }
        var pipeline = getPipeline();
        var vertexFormat = pipeline.getVertexFormatBinding(0);
        var topology = pipeline.getPrimitiveTopology();
        if (vertexFormat == null) {
            throw new IllegalArgumentException("In-world renderer " + id + " pipeline must have a vertex format binding!");
        }
        var draw = buffer.appendDraw(vertexFormat, topology, topology == PrimitiveTopology.QUADS ? RenderSystem.getProjectionType().vertexSorting() : null);
        render(context, state, draw);
        buffer.upload();
        this.draw = draw;
    }

    protected void render(LevelTerrainRenderContext context, T state, StagedVertexBuffer.Draw draw) {
        Matrix4f matrix = new Matrix4f();
        Vec3 camera = context.levelState().cameraRenderState.pos;
        matrix.translate((float) -camera.x, (float) -camera.y, (float) -camera.z);
        final VertexConsumer builder = buffer.getVertexBuilder(draw);
        render(context, state, builder, matrix);
    }

    /// Perform the rendering logic here.
    protected abstract void render(LevelTerrainRenderContext context, T state, VertexConsumer builder, Matrix4f matrix);

    protected void draw(RenderPass pass) {
        if (draw == null) {
            return;
        }
        var info = buffer.getExecuteInfo(draw);
        if (info == null) {
            return;
        }
        pass.pushDebugGroup(() -> "In-world renderer " + id);
        pass.setPipeline(RenderSystem.getCompiledPipeline(getPipeline()));
        setUniforms(pass);
        pass.setVertexBuffer(0, info.vertexBuffer().slice());
        pass.setIndexBuffer(info.indexBuffer(), info.indexType());
        pass.drawIndexed(info.indexCount(), 1, info.firstIndex(), info.baseVertex(), 0);
        pass.popDebugGroup();
    }

    protected void setUniforms(RenderPass pass) {
        var dynamicTransforms = RenderSystem.getDynamicUniforms().writeTransform(RenderSystem.getModelViewMatrixCopy(), new Vector4f(1, 1, 1, 1), new Vector3f(), new Matrix4f());
        RenderSystem.bindDefaultUniforms(pass);
        pass.setUniform("DynamicTransforms", dynamicTransforms);
    }

    protected void endFrame() {
        buffer.endFrame();
    }
}
