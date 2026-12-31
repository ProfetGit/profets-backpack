package io.github.profetgit.profetsbackpack.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.profetgit.profetsbackpack.bag.BagBlock;
import io.github.profetgit.profetsbackpack.bag.BagDims;
import io.github.profetgit.profetsbackpack.bag.Bags;
import io.github.profetgit.profetsbackpack.bag.Tier;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * The bag while it is on its way between back and ground: where it sits at both ends, and drawing it anywhere between.
 * A bag's frame is what {@link BagDraw#body} is drawn in: model units, the bottom at y = 0, y pointing down.
 */
public final class CarriedDraw {
    /** How often each of the three ways a bag is shown was used, and with what matrix last: for the tests. */
    public static int wornDraws, blockDraws, carriedDraws;
    public static final Matrix4f lastWorn = new Matrix4f(), lastBlock = new Matrix4f();

    private CarriedDraw() {}

    static void wornDrawn(PoseStack pose) {
        wornDraws++;
        lastWorn.set(pose.last().pose());
    }

    static void blockDrawn(PoseStack pose, boolean hidden) {
        if (!hidden) blockDraws++;
        lastBlock.set(pose.last().pose());
    }

    public static boolean enabled() {
        Tune.reload();
        return Tune.moves;
    }

    /** From a player's torso to the worn bag's frame. */
    public static void seat(PoseStack pose, ItemStack chest) {
        WornDraw.place(pose, WornDraw.jacket(chest));
    }

    /** From a block's corner to the frame of a bag that stands there, at rest. */
    public static Matrix4f ground(Tier tier, float yaw) {
        PoseStack pose = new PoseStack();
        pose.translate(0.5F, 0.0F, 0.5F);
        pose.rotateDegrees(Axis.YP, -yaw);
        float size = 0.5F * Tier.SIZE;
        pose.scale(-size, -size, size);
        BagDims d = tier.dims;
        pose.translate(0.0F, 0.0F, -(d.z0 + d.z1) / 2 / 16.0F);
        return new Matrix4f(pose.last().pose());
    }

    /** The bag's middle in its frame, in blocks. */
    public static Vector3f middle(Tier tier) {
        BagDims d = tier.dims;
        return new Vector3f(0, -d.top / 2 / 16.0F, (d.z0 + d.z1) / 2 / 16.0F);
    }

    /** Where the lantern hangs from, in the bag's frame. */
    public static Vector3f hook(Tier tier) {
        BagModel model = BagDraw.model(tier);
        return new Vector3f(-model.lanternX() / 16.0F, -model.lanternY() / 16.0F, model.lanternZ() / 16.0F);
    }

    /** {@code squash}: 1 is the bag's own shape; less is flatter and wider, about its bottom. */
    public static void draw(SubmitNodeCollector out, PoseStack pose, ItemStack bag, Tier tier, float squash, float tongue, Hang hang, int light, int outline) {
        ItemStack lantern = Bags.lantern(bag);
        if (lantern.getItem() instanceof BlockItem item && item.getBlock().defaultBlockState().getLightEmission() > 0) {
            light = net.minecraft.util.LightCoordsUtil.pack(Math.min(11, net.minecraft.util.LightCoordsUtil.block(light)),
                net.minecraft.util.LightCoordsUtil.sky(light));
        }
        pose.pushPose();
        float wide = 1 + (1 - squash) * 0.4F;
        pose.scale(wide, squash, wide);
        var type = BagDraw.type(tier, Bags.color(bag));
        BagDraw.body(out, pose, tier, type, !lantern.isEmpty(), true, true, 0.0F, tongue, light, outline);
        ToolDraw.draw(out, pose, tier, type, Bags.tool(bag), light, outline);
        if (!lantern.isEmpty()) {
            Vector3f at = hook(tier);
            pose.translate(at.x, at.y, at.z);
            float[] a = hang.angles();
            LanternDraw.draw(out, pose, lantern, a[0], a[1], a[2], a[3], a[8], light, outline);
        }
        pose.popPose();
    }

    /** The lantern of a carried bag: it keeps its momentum from the back to the ground and back. */
    public static final class Hang {
        private final LanternSwing swing = new LanternSwing();

        /** {@code bag}: the bag's frame around the spot {@code around}, in the world's directions. */
        public void update(Tier tier, Matrix4f bag, Vec3 around, double ticks) {
            swing.carried(new Matrix4f(bag).translate(hook(tier)), around, ticks);
        }

        /** Chain a, b, lamp a, b, how fast each changes, and the lamp's twist. */
        public float[] angles() {
            double[] v = swing.hang.speed;
            return new float[] {swing.a1, swing.b1, swing.a2, swing.b2, (float) v[0], (float) v[1], (float) v[2], (float) v[3], swing.twist};
        }

        public void from(LivingEntity wearer) {
            swing.take(LanternSwing.of(wearer));
        }

        public void onto(LivingEntity wearer) {
            LanternSwing.of(wearer).take(swing);
        }
    }
}
