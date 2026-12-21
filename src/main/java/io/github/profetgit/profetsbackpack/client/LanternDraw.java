package io.github.profetgit.profetsbackpack.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.profetgit.profetsbackpack.bag.Bags;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The hung lantern: the game's own chain texture on two crossed flat planes, and the game's own lantern model, both at
 * half size like the bag (model units, callers have scaled the pose by 0.5). The pose sits at the hook; the chain hangs
 * from it and the lamp from the chain's end, each turned by its own swing angles.
 */
final class LanternDraw {
    static final float CHAIN = 8.0F;
    private static final ModelPart CHAIN_PART = chain();
    private static final RenderType CHAIN_TYPE = RenderTypes.entityCutout(Identifier.withDefaultNamespace("textures/block/iron_chain.png"));

    private LanternDraw() {}

    private static ModelPart chain() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition chain = root.addOrReplaceChild("chain", CubeListBuilder.create(), PartPose.ZERO);
        chain.addOrReplaceChild("a", CubeListBuilder.create().texOffs(0, 0).addBox(-1.5F, 0, 0, 3, 8, 0, EnumSet.of(Direction.NORTH)),
            PartPose.rotation(0, (float) (Math.PI / 4), 0));
        chain.addOrReplaceChild("b", CubeListBuilder.create().texOffs(3, 0).addBox(-1.5F, 0, 0, 3, 8, 0, EnumSet.of(Direction.NORTH)),
            PartPose.rotation(0, (float) (-Math.PI / 4), 0));
        return LayerDefinition.create(mesh, 16, 16).bakeRoot().getChild("chain");
    }

    /**
     * Draws chain and lamp. Angles: (a, b) = turn about x then z, as the swing computes them; the lamp's are absolute
     * (not relative to the chain).
     */
    static void draw(SubmitNodeCollector out, PoseStack pose, ItemStack lantern, float a1, float b1, float a2, float b2,
                     int light, int outline) {
        pose.pushPose();
        pose.rotate(Axis.ZP, b1);
        pose.rotate(Axis.XP, a1);
        out.submitModelPart(CHAIN_PART, pose, CHAIN_TYPE, light, OverlayTexture.NO_OVERLAY, null, -1, outline);
        pose.popPose();

        float ex = -(float) (Math.sin(b1) * Math.cos(a1)) * CHAIN / 16.0F;
        float ey = (float) (Math.cos(b1) * Math.cos(a1)) * CHAIN / 16.0F;
        float ez = (float) Math.sin(a1) * CHAIN / 16.0F;
        pose.pushPose();
        pose.translate(ex, ey, ez);
        pose.rotate(Axis.ZP, b2);
        pose.rotate(Axis.XP, a2);
        lamp(out, pose, lantern, light, outline);
        pose.popPose();
    }

    /** The vanilla standing lantern, hanging from the origin by its cap. */
    private static void lamp(SubmitNodeCollector out, PoseStack pose, ItemStack lantern, int light, int outline) {
        if (!(lantern.getItem() instanceof BlockItem item)) return;
        BlockState state = item.getBlock().defaultBlockState();
        List<BlockStateModelPart> parts = new ArrayList<>();
        Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(state).collectParts(RandomSource.create(42L), parts);
        pose.pushPose();
        // the pose space has y pointing down: turn the model upside down so the lantern hangs below its cap
        pose.rotate(Axis.ZP, (float) Math.PI);
        pose.translate(-0.5F, -9 / 16.0F, -0.5F);
        int lit = LightCoordsUtil.max(light, LightCoordsUtil.pack(state.getLightEmission(), 0));
        out.submitBlockModel(pose, Sheets.cutoutBlockItemSheet(), parts, new int[0], lit, OverlayTexture.NO_OVERLAY, outline);
        pose.popPose();
    }

    static ItemStack lantern(ItemStack bag) {
        return Bags.lantern(bag);
    }
}
