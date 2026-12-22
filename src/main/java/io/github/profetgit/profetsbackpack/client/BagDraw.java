package io.github.profetgit.profetsbackpack.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.profetgit.profetsbackpack.ProfetsBackpack;
import io.github.profetgit.profetsbackpack.bag.Tier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.DyeColor;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.item.ItemStack;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;

/**
 * The one place that hands bag parts to the game's renderer (it differs between Minecraft versions). Everything here
 * is in model units: callers scale the pose by 0.5 first (the models are double density).
 */
final class BagDraw {
    private static final RenderType[] TYPES = new RenderType[Tier.values().length];
    private static final RenderType[][] DYED = new RenderType[Tier.values().length][DyeColor.values().length];

    private BagDraw() {}

    static BagModel model(Tier tier) {
        return switch (tier) {
            case LEATHER -> BagModels.LEATHER;
            case IRON -> BagModels.IRON;
            case NETHERITE -> BagModels.NETHERITE;
        };
    }

    static RenderType type(Tier tier) {
        RenderType type = TYPES[tier.ordinal()];
        if (type == null) {
            type = RenderTypes.entityCutout(ProfetsBackpack.id("textures/entity/" + tier.id + ".png"));
            TYPES[tier.ordinal()] = type;
        }
        return type;
    }

    /** The render type for a bag of this tier and dye; the dyed texture is the green canvas recoloured on load. */
    static RenderType type(Tier tier, DyeColor color) {
        if (color == null) return type(tier);
        RenderType type = DYED[tier.ordinal()][color.ordinal()];
        if (type == null) {
            Identifier id = ProfetsBackpack.id("textures/entity/" + tier.id + "_" + color.getSerializedName() + ".png");
            Identifier base = ProfetsBackpack.id("textures/entity/" + tier.id + ".png");
            Identifier palette = ProfetsBackpack.id("dye/" + color.getSerializedName());
            DyedTexture.register(id, new DyedTexture(base, ProfetsBackpack.id("canvas"), palette));
            type = RenderTypes.entityCutout(id);
            DYED[tier.ordinal()][color.ordinal()] = type;
        }
        return type;
    }

    private static RenderType bedroll, redBedroll;

    /** The rolled-out bedroll has the colour of the roll on the bag: red on netherite, cream on the others. */
    static RenderType bedroll(Tier tier) {
        Identifier base = ProfetsBackpack.id("textures/entity/bedroll.png");
        if (tier != Tier.NETHERITE) {
            if (bedroll == null) bedroll = RenderTypes.entityCutout(base);
            return bedroll;
        }
        if (redBedroll == null) {
            Identifier id = ProfetsBackpack.id("textures/entity/bedroll_netherite.png");
            DyedTexture.register(id, new DyedTexture(base, ProfetsBackpack.id("bedroll"), ProfetsBackpack.id("bedroll_netherite")));
            redBedroll = RenderTypes.entityCutout(id);
        }
        return redBedroll;
    }

    /** An item as it looks in a frame, ready to be drawn. */
    static ItemStackRenderState item(ItemStack stack) {
//? if >=26.1 {
        ItemStackRenderState item = new ItemStackRenderState();
        Minecraft mc = Minecraft.getInstance();
        mc.getItemModelResolver().updateForTopItem(item, stack, net.minecraft.world.item.ItemDisplayContext.FIXED, mc.level, null, 0);
        return item;
//?} else {
/*        return new ItemStackRenderState(stack);
*///?}
    }

    static void part(SubmitNodeCollector out, PoseStack pose, RenderType type, ModelPart part, int light, int outline) {
        out.submitModelPart(part, pose, type, light, OverlayTexture.NO_OVERLAY, null, -1, outline);
    }

    /** The bag with its lid and tongue turned open by these angles (radians); {@code rest}: with its straps lying slack; {@code roll}: with the bedroll on the lid. */
    static void body(SubmitNodeCollector out, PoseStack pose, Tier tier, RenderType type, boolean hook, boolean rest, boolean roll,
                     float flap, float tongue, int light, int outline) {
        BagModel model = model(tier);
        part(out, pose, type, model.bag(), light, outline);
        if (hook) part(out, pose, type, model.hook(), light, outline);
        if (rest) part(out, pose, type, model.strapsRest(), light, outline);
        pose.pushPose();
        turn(pose, model.flapY(), model.flapZ(), flap);
        part(out, pose, type, model.flap(), light, outline);
        if (roll) part(out, pose, type, model.roll(), light, outline);
        turn(pose, model.tongueY(), model.tongueZ(), tongue);
        part(out, pose, type, model.tongue(), light, outline);
        pose.popPose();
    }

    /** Takes four corners (position, then texture pixel) clockwise from outside, and the way they face. */
    interface Quads {
        void quad(float x0, float y0, float z0, float u0, float v0, float x1, float y1, float z1, float u1, float v1,
                  float x2, float y2, float z2, float u2, float v2, float x3, float y3, float z3, float u3, float v3, float nx, float ny, float nz);
    }

    /** Draws loose quads with a 64 by 64 entity texture. */
    static void quads(SubmitNodeCollector out, PoseStack pose, RenderType type, int light, java.util.function.Consumer<Quads> shape) {
        out.submitCustomGeometry(pose, type, (at, buffer) -> shape.accept((x0, y0, z0, u0, v0, x1, y1, z1, u1, v1, x2, y2, z2, u2, v2, x3, y3, z3, u3, v3, nx, ny, nz) -> {
            float[][] corners = {{x0, y0, z0, u0, v0}, {x3, y3, z3, u3, v3}, {x2, y2, z2, u2, v2}, {x1, y1, z1, u1, v1}};
            for (float[] c : corners) {
//? if >=1.21 {
                buffer.addVertex(at, c[0], c[1], c[2]).setColor(-1).setUv(c[3] / 64, c[4] / 64)
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(at, nx, ny, nz);
//?} else {
/*                buffer.vertex(at.pose(), c[0], c[1], c[2]).color(255, 255, 255, 255).uv(c[3] / 64, c[4] / 64)
                    .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(at.normal(), nx, ny, nz).endVertex();
*///?}
            }
        }));
    }

    private static void turn(PoseStack pose, float y, float z, float angle) {
        pose.translate(0.0F, y / 16.0F, z / 16.0F);
        pose.rotate(Axis.XP, angle);
        pose.translate(0.0F, -y / 16.0F, -z / 16.0F);
    }
}
