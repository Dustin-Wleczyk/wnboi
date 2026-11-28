package com.samsthenerd.wnboi.neoforge;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.samsthenerd.wnboi.utils.WheelMesh.Point;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3x2f;

final class NeoForgeWheelMesh {
    private static final RenderPipeline PIPELINE = RenderPipeline.builder(RenderPipelines.GUI_SNIPPET)
        .withLocation(Identifier.fromNamespaceAndPath("wnboi", "wheel"))
        .withPrimitiveTopology(PrimitiveTopology.TRIANGLES).withCull(false).build();

    private NeoForgeWheelMesh() {}

    static void submit(GuiGraphicsExtractor graphics, List<Point> triangles, Matrix3x2f pose, ScreenRectangle bounds) {
        var scissor = graphics.peekScissorStack();
        if (scissor != null) bounds = bounds.intersection(scissor);
        if (bounds != null) graphics.submitGuiElementRenderState(new Element(triangles, pose, scissor, bounds));
    }

    private record Element(List<Point> triangles, Matrix3x2f pose, ScreenRectangle scissorArea,
        ScreenRectangle bounds) implements GuiElementRenderState {
        @Override public RenderPipeline pipeline() { return PIPELINE; }
        @Override public TextureSetup textureSetup() { return TextureSetup.noTexture(); }

        @Override
        public void buildVertices(VertexConsumer consumer) {
            for (Point vertex : triangles)
                consumer.addVertexWith2DPose(pose, (float)vertex.pos().x, (float)vertex.pos().y).setColor(vertex.color());
        }
    }
}
