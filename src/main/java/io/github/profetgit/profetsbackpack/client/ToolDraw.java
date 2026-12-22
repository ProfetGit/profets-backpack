package io.github.profetgit.profetsbackpack.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.profetgit.profetsbackpack.bag.Tier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** The tool strapped to the bag's side, away from the lantern: the item's own model hung in a strap right under its heavy end, with a loop
 * lower down that keeps it still. Model units. */
final class ToolDraw {
    /** The item's size (1 gives it the bag's own pixel size, 1.3 the size in a hand), its middle's height, and its depth. */
    private static final float SCALE = 1.0F, HEIGHT = 11, DEPTH = 2.5F;
    /** The strap under the head (or a sword's guard) and the loop round the lower end. */
    private static final float STRAP = 11, LOOP = 5;
    /** The handles of picks, axes, shovels and hoes are drawn a little beside the sprite's diagonal. */
    private static final float HANDLE = 0.7F;
    /** The loop wears the leather of the bag's back board; these are its corners on the three textures. */
    private static final ModelPart[] STRAPS = {loop(1, 4), loop(39, 4), loop(51, 4)}, LOOPS = {loop(1, 3), loop(39, 3), loop(51, 3)}, TABS = {null, tab(39), tab(51)};

    private ToolDraw() {}

    private static ModelPart loop(int u, int deep) {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("loop", CubeListBuilder.create().texOffs(u, 1).addBox(-1.75F, -1, -deep / 2.0F, 3, 2, deep), PartPose.ZERO);
        return LayerDefinition.create(mesh, 128, 128).bakeRoot().getChild("loop");
    }

    /** From the strap's loop past the side pouch to the bag's wall. */
    private static ModelPart tab(int u) {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("tab", CubeListBuilder.create().texOffs(u, 1)
            .addBox(1, -1, -1, 4, 2, 2, new net.minecraft.client.model.geom.builders.CubeDeformation(-0.1F)), PartPose.ZERO);
        return LayerDefinition.create(mesh, 128, 128).bakeRoot().getChild("tab");
    }

    static void draw(SubmitNodeCollector out, PoseStack pose, Tier tier, RenderType type, ItemStack tool, int light, int outline) {
        if (tool.isEmpty()) return;
        float side = -tier.dims.x1;
        boolean sword = tool.is(ItemTags.SWORDS);
        boolean beside = tool.is(ItemTags.PICKAXES) || tool.is(ItemTags.AXES) || tool.is(ItemTags.SHOVELS) || tool.is(ItemTags.HOES);
        pose.pushPose();
        pose.translate(side / 16, -LOOP / 16, DEPTH / 16);
        BagDraw.part(out, pose, type, LOOPS[tier.ordinal()], light, outline);
        pose.translate(0, (LOOP - STRAP) / 16, 0);
        BagDraw.part(out, pose, type, STRAPS[tier.ordinal()], light, outline);
        if (TABS[tier.ordinal()] != null) BagDraw.part(out, pose, type, TABS[tier.ordinal()], light, outline);
        pose.popPose();

        ItemStackRenderState item = new ItemStackRenderState();
        Minecraft mc = Minecraft.getInstance();
        mc.getItemModelResolver().updateForTopItem(item, tool, ItemDisplayContext.FIXED, mc.level, null, 0);
        pose.pushPose();
        pose.translate((side - SCALE / 2 - 0.05F) / 16, -HEIGHT / 16, (DEPTH + (beside ? HANDLE : 0)) / 16);
        // this space has y pointing down; a sword hangs point down, everything else stands on its handle
        pose.rotateDegrees(Axis.ZP, sword ? 0 : 180);
        pose.rotateDegrees(Axis.YP, -90); // an axe's blade faces away from the wearer
        // sprites lie on their diagonal
        pose.rotateDegrees(Axis.ZP, -45);
        pose.scale(SCALE, SCALE, SCALE);
        item.submit(pose, out, light, OverlayTexture.NO_OVERLAY, outline);
        pose.popPose();
    }
}
