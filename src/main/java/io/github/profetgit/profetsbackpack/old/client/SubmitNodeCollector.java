package io.github.profetgit.profetsbackpack.old.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;

/** Stands in for the newer game's class of this name: here everything is drawn at once. */
public record SubmitNodeCollector(MultiBufferSource buffers) {
    public interface Shape {
        void draw(PoseStack.Pose at, VertexConsumer buffer);
    }

    public void submitModelPart(ModelPart part, PoseStack pose, RenderType type, int light, int overlay, Object sprite, int color, int outline) {
        part.render(pose, buffers.getBuffer(type), light, overlay);
    }

    public void submitCustomGeometry(PoseStack pose, RenderType type, Shape shape) {
        shape.draw(pose.last(), buffers.getBuffer(type));
    }
}
