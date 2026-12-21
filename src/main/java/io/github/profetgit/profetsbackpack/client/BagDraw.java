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
            Minecraft.getInstance().getTextureManager().registerProvider(id, new DyedTexture(base, palette));
            type = RenderTypes.entityCutout(id);
            DYED[tier.ordinal()][color.ordinal()] = type;
        }
        return type;
    }

    static void part(SubmitNodeCollector out, PoseStack pose, RenderType type, ModelPart part, int light, int outline) {
        out.submitModelPart(part, pose, type, light, OverlayTexture.NO_OVERLAY, null, -1, outline);
    }

    /** Bag and flap, with the flap turned {@code open} radians about its hinge. */
    static void body(SubmitNodeCollector out, PoseStack pose, Tier tier, RenderType type, boolean hook, float open, int light, int outline) {
        BagModel model = model(tier);
        part(out, pose, type, model.bag(), light, outline);
        if (hook) part(out, pose, type, model.hook(), light, outline);
        pose.pushPose();
        pose.translate(0.0F, -18 / 16.0F, -4 / 16.0F);
        pose.rotate(Axis.XP, open);
        pose.translate(0.0F, 18 / 16.0F, 4 / 16.0F);
        part(out, pose, type, model.flap(), light, outline);
        pose.popPose();
    }
}
