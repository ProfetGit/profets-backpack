package io.github.profetgit.profetsbackpack.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.profetgit.profetsbackpack.bag.BagBlock;
import io.github.profetgit.profetsbackpack.bag.BagBlockEntity;
import io.github.profetgit.profetsbackpack.bag.BagDims;
import io.github.profetgit.profetsbackpack.bag.Bags;
import io.github.profetgit.profetsbackpack.bag.Tier;
import net.minecraft.client.renderer.SubmitNodeCollector;

/** A bag on the ground, the same on every version: what it looks like now, and drawing that. */
public final class BagBlockDraw {
    private static final int OWN_LIGHT = 11;

    private BagBlockDraw() {}

    public static final class Look {
        public int light;
        boolean hidden;
        float yaw, flap, tongue, lift, squash;
        Tier tier = Tier.LEATHER;
        net.minecraft.world.item.DyeColor color;
        net.minecraft.world.item.ItemStack lantern = net.minecraft.world.item.ItemStack.EMPTY;
        net.minecraft.world.item.ItemStack tool = net.minecraft.world.item.ItemStack.EMPTY;
        java.util.List<net.minecraft.world.item.ItemStack> things = java.util.List.of();
        float rise;
        final BedrollDraw.Look bedroll = new BedrollDraw.Look();
        float a1, b1, a2, b2;
    }

    /** {@code state.light} is set before. */
    public static void read(BagBlockEntity bag, Look state, float partial) {
        // its own lantern fills its block with full light, which shader packs draw as a glowing, washed-out bag
        if (bag.getBlockState().getValue(BagBlock.LIGHT) > 0) {
            state.light = net.minecraft.util.LightCoordsUtil.pack(Math.min(OWN_LIGHT, net.minecraft.util.LightCoordsUtil.block(state.light)),
                net.minecraft.util.LightCoordsUtil.sky(state.light));
        }
//? if >=26.1 {
        state.hidden = io.github.profetgit.profetsbackpack.client.moves.Moves.hides(bag.getBlockPos());
//?}
        state.yaw = bag.getBlockState().getValue(BagBlock.FACING).toYRot();
        state.tier = bag.tier();
        state.color = Bags.color(bag.bag());
        state.lantern = Bags.lantern(bag.bag());
        state.tool = Bags.tool(bag.bag());

        BedrollDraw.read(bag, state.bedroll, partial);
        if (!(bag.motion instanceof BagMotion)) bag.motion = new BagMotion(bag.tier());
        BagMotion motion = (BagMotion) bag.motion;
//? if >=26.1 {
        float[] landing = io.github.profetgit.profetsbackpack.client.moves.Moves.landing(bag.getBlockPos());
        if (landing != null) motion.land(landing[0], landing[1], landing[2], landing[3]);
//?}
        motion.update(bag.getBlockState().getValue(BagBlock.OPEN), bag.getLevel().getGameTime() - bag.placedAt() + partial);
        state.flap = motion.flap;
        state.tongue = motion.tongue;
        state.rise = ContentsDraw.rise(motion.flap);
        state.things = state.rise > 0 ? ContentsDraw.pick(bag.bag(), state.tier) : java.util.List.of();
        state.lift = motion.lift;
        state.squash = motion.squash;
        state.a1 = motion.a1;
        state.b1 = motion.b1;
        state.a2 = motion.a2;
        state.b2 = motion.b2;
    }

    public static void draw(Look state, PoseStack pose, SubmitNodeCollector out) {
        DrawGuard.draw(pose, "the set-down bag", () -> whole(state, pose, out));
    }

    private static void whole(Look state, PoseStack pose, SubmitNodeCollector out) {
        if (state.bedroll.shown) BedrollDraw.draw(out, pose, state.bedroll, state.light);
//? if >=26.1 {
        CarriedDraw.blockDrawn(pose, state.hidden);
//?}
        if (state.hidden) return;
        pose.pushPose();
        pose.translate(0.5F, 0.0F, 0.5F);
        pose.rotateDegrees(Axis.YP, -state.yaw);
        float wide = 1 + (1 - state.squash) * 0.4F;
        pose.translate(0.0F, state.lift / 32.0F, 0.0F);
        float size = 0.5F * Tier.SIZE;
        pose.scale(-size * wide, -size * state.squash, size * wide);
        // the bag's own middle, front to back, over the block's middle
        BagDims d = state.tier.dims;
        pose.translate(0.0F, 0.0F, -(d.z0 + d.z1) / 2 / 16.0F);
        BagDraw.body(out, pose, state.tier, BagDraw.type(state.tier, state.color), !state.lantern.isEmpty(), true, !state.bedroll.shown,
            state.flap, state.tongue, state.light, 0);
        ContentsDraw.draw(out, pose, state.tier, state.things, state.rise, state.light);
        ToolDraw.draw(out, pose, state.tier, BagDraw.type(state.tier, state.color), state.tool, state.light, 0);
        if (!state.lantern.isEmpty()) {
            BagModel model = BagDraw.model(state.tier);
            pose.pushPose();
            pose.translate(-model.lanternX() / 16.0F, -model.lanternY() / 16.0F, model.lanternZ() / 16.0F);
            LanternDraw.draw(out, pose, state.lantern, state.a1, state.b1, state.a2, state.b2, state.light, 0);
            pose.popPose();
        }
        pose.popPose();
    }
}
