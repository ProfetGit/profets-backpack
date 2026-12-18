package io.github.profetgit.profetsbackpack.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.profetgit.profetsbackpack.ProfetsBackpack;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;

/** The one place that hands bag parts to the game's renderer (it differs between Minecraft versions). */
final class BagDraw {
    static final BagModel MODEL = BagModel.bake();
    private static final RenderType TYPE = RenderTypes.entityCutout(ProfetsBackpack.id("textures/entity/leather_backpack.png"));

    private BagDraw() {}

    static void part(SubmitNodeCollector out, PoseStack pose, ModelPart part, int light, int outline) {
        out.submitModelPart(part, pose, TYPE, light, OverlayTexture.NO_OVERLAY, null, -1, outline);
    }

    /** Bag and flap, with the flap turned {@code open} radians. The model is shared, so the angle goes on the pose. */
    static void body(SubmitNodeCollector out, PoseStack pose, float open, int light, int outline) {
        part(out, pose, MODEL.bag(), light, outline);
        pose.pushPose();
        // the hinge: top edge on the wearer's side
        pose.translate(0.0F, -9 / 16.0F, -2 / 16.0F);
        pose.rotate(com.mojang.math.Axis.XP, open);
        pose.translate(0.0F, 9 / 16.0F, 2 / 16.0F);
        part(out, pose, MODEL.flap(), light, outline);
        pose.popPose();
    }
}
