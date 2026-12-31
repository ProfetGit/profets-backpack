package io.github.profetgit.profetsbackpack.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.profetgit.profetsbackpack.ProfetsBackpack;
import io.github.profetgit.profetsbackpack.bag.Bags;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.SubmitNodeCollector;
//? if >=26.1 {
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
//?}
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Vector3f;

/**
 * The hung lantern: a chain of three solid iron links, and the game's own lantern model, both at
 * half size like the bag (model units, callers have scaled the pose by 0.5). The pose sits at the hook; the chain hangs
 * from it and the lamp from the chain's end, each turned by its own swing angles.
 */
final class LanternDraw {
    static final float CHAIN = 8.0F;
    private static final ModelPart CHAIN_PART = chain();
    private static final RenderType CHAIN_TYPE = RenderTypes.entityCutout(Identifier.fromNamespaceAndPath(ProfetsBackpack.ID, "textures/entity/lantern_chain.png"));

    private LanternDraw() {}

    /** Three iron links, every other one turned a quarter, each hooked through the next with a little air between them. */
    private static ModelPart chain() {
        MeshDefinition mesh = new MeshDefinition();
        CubeListBuilder links = CubeListBuilder.create();
        link(links, 0.0F, true);
        link(links, 2.1F, false);
        link(links, 4.2F, true);
        mesh.getRoot().addOrReplaceChild("chain", links, PartPose.ZERO);
        return LayerDefinition.create(mesh, 16, 16).bakeRoot().getChild("chain");
    }

    /**
     * One link, 3.8 high and 2.75 wide, of bars 0.75 thick: boxes of whole units for the texture, shrunk or stretched to fit
     * (texture and layout: dev/art/chain).
     */
    private static void link(CubeListBuilder out, float y, boolean across) {
        CubeDeformation bar = new CubeDeformation(-0.125F), side = new CubeDeformation(-0.125F, 0.15F, -0.125F);
        float top = y - 0.125F, bottom = y + 2.925F, mid = y + 0.9F;
        if (across) {
            out.texOffs(0, 0).addBox(-1.5F, top, -0.5F, 3, 1, 1, bar).texOffs(8, 0).addBox(-1.5F, bottom, -0.5F, 3, 1, 1, bar)
                .texOffs(0, 2).addBox(-1.5F, mid, -0.5F, 1, 2, 1, side).texOffs(4, 2).addBox(0.5F, mid, -0.5F, 1, 2, 1, side);
        } else {
            out.texOffs(0, 5).addBox(-0.5F, top, -1.5F, 1, 1, 3, bar).texOffs(8, 5).addBox(-0.5F, bottom, -1.5F, 1, 1, 3, bar)
                .texOffs(8, 2).addBox(-0.5F, mid, -1.5F, 1, 2, 1, side).texOffs(12, 2).addBox(-0.5F, mid, 0.5F, 1, 2, 1, side);
        }
    }

    /**
     * Draws chain and lamp. Angles: one turn from hanging straight down, a about x and b about z at once ({@link Pendulum});
     * the lamp's are absolute (not relative to the chain). {@code twist}: how far the lamp is turned on its chain.
     */
    static void draw(SubmitNodeCollector out, PoseStack pose, ItemStack lantern, float a1, float b1, float a2, float b2, float twist,
                     int light, int outline) {
        DrawGuard.draw(pose, "the hung lantern", () -> hang(out, pose, lantern, a1, b1, a2, b2, twist, light, outline));
    }

    private static void hang(SubmitNodeCollector out, PoseStack pose, ItemStack lantern, float a1, float b1, float a2, float b2, float twist,
                     int light, int outline) {
        pose.pushPose();
        turn(pose, a1, b1);
        pose.rotate(Axis.YP, twist / 2);
        out.submitModelPart(CHAIN_PART, pose, CHAIN_TYPE, light, OverlayTexture.NO_OVERLAY, null, -1, outline);
        pose.popPose();

        Vector3f end = Pendulum.way(a1, b1).mul(CHAIN / 16.0F);
        pose.pushPose();
        pose.translate(end.x, end.y, end.z);
        turn(pose, a2, b2);
        pose.rotate(Axis.YP, twist);
        lamp(out, pose, lantern, light, outline);
        pose.popPose();
    }

    private static void turn(PoseStack pose, float a, float b) {
        float side = (float) Math.atan2(-b, a);
        pose.rotate(Axis.YP, side);
        pose.rotate(Axis.XP, (float) Math.hypot(a, b));
        pose.rotate(Axis.YP, -side);
    }

    /** The vanilla standing lantern, hanging from the origin by its cap. */
    private static void lamp(SubmitNodeCollector out, PoseStack pose, ItemStack lantern, int light, int outline) {
        if (!(lantern.getItem() instanceof BlockItem item)) return;
        BlockState state = item.getBlock().defaultBlockState();
//? if >=26.1 {
        List<BlockStateModelPart> parts = new ArrayList<>();
        Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(state).collectParts(RandomSource.create(42L), parts);
        parts.replaceAll(NoHandle::new);
//?} else {
/*
*///?}
        pose.pushPose();
        // the pose space has y pointing down: turn the model upside down so the lantern hangs below its cap
        pose.rotate(Axis.ZP, (float) Math.PI);
        pose.translate(-0.5F, -9 / 16.0F, -0.5F);
        int lit = LightCoordsUtil.max(light, LightCoordsUtil.pack(state.getLightEmission(), 0));
//? if >=26.1 {
        out.submitBlockModel(pose, Sheets.cutoutBlockItemSheet(), parts, new int[0], lit, OverlayTexture.NO_OVERLAY, outline);
//?} else {
/*        io.github.profetgit.profetsbackpack.old.client.LampDraw.draw(out, pose, state, lit);
*///?}
        pose.popPose();
    }

//? if >=26.1 {
    /** A lantern without its own handle: two flat crossed sheets on the cap that would poke through the chain's last link. */
    private record NoHandle(BlockStateModelPart part) implements BlockStateModelPart {
        @Override
        public List<BakedQuad> getQuads(Direction side) {
            List<BakedQuad> quads = part.getQuads(side);
            return side != null ? quads : quads.stream().filter(q -> !handle(q)).toList();
        }

        private static boolean handle(BakedQuad q) {
            float low = 1, x0 = 1, x1 = 0, z0 = 1, z1 = 0;
            for (int i = 0; i < BakedQuad.VERTEX_COUNT; i++) {
                var p = q.position(i);
                low = Math.min(low, p.y());
                x0 = Math.min(x0, p.x());
                x1 = Math.max(x1, p.x());
                z0 = Math.min(z0, p.z());
                z1 = Math.max(z1, p.z());
            }
            return low > 8.9F / 16 && q.direction().getAxis().isHorizontal() && x1 - x0 > 0.01F && z1 - z0 > 0.01F;
        }

        @Override
        public boolean useAmbientOcclusion() {
            return part.useAmbientOcclusion();
        }

        @Override
        public Material.Baked particleMaterial() {
            return part.particleMaterial();
        }

        @Override
        public int materialFlags() {
            return part.materialFlags();
        }
    }
//?}

    static ItemStack lantern(ItemStack bag) {
        return Bags.lantern(bag);
    }
}
