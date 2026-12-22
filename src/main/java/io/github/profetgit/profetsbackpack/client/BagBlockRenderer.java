package io.github.profetgit.profetsbackpack.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.profetgit.profetsbackpack.bag.BagBlock;
import io.github.profetgit.profetsbackpack.bag.BagBlockEntity;
import io.github.profetgit.profetsbackpack.bag.BagDims;
import io.github.profetgit.profetsbackpack.bag.Bags;
import io.github.profetgit.profetsbackpack.bag.Tier;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.Vec3;

/** A bag on the ground: it lands with a squash, and the lid flops back while someone looks inside. */
public final class BagBlockRenderer implements BlockEntityRenderer<BagBlockEntity, BagBlockRenderer.State> {
    private static final int OWN_LIGHT = 11;

//? if >=26.4 {
    public static net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider<BagBlockEntity, State> provider() {
        return context -> new BagBlockRenderer();
    }
//?}

    public static final class State extends BlockEntityRenderState {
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

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(BagBlockEntity bag, State state, float partial, Vec3 camera,
                                   ModelFeatureRenderer.CrumblingOverlay breaking) {
        BlockEntityRenderer.super.extractRenderState(bag, state, partial, camera, breaking);
        // its own lantern fills its block with full light, which shader packs draw as a glowing, washed-out bag
        if (bag.getBlockState().getValue(BagBlock.LIGHT) > 0) {
            state.lightCoords = net.minecraft.util.LightCoordsUtil.pack(Math.min(OWN_LIGHT, net.minecraft.util.LightCoordsUtil.block(state.lightCoords)),
                net.minecraft.util.LightCoordsUtil.sky(state.lightCoords));
        }
        state.yaw = bag.getBlockState().getValue(BagBlock.FACING).toYRot();
        state.tier = bag.tier();
        state.color = Bags.color(bag.bag());
        state.lantern = Bags.lantern(bag.bag());
        state.tool = Bags.tool(bag.bag());

        BedrollDraw.read(bag, state.bedroll, partial);
        if (!(bag.motion instanceof BagMotion)) bag.motion = new BagMotion(bag.tier());
        BagMotion motion = (BagMotion) bag.motion;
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

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector out, CameraRenderState camera) {
        if (state.bedroll.shown) BedrollDraw.draw(out, pose, state.bedroll, state.lightCoords);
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
            state.flap, state.tongue, state.lightCoords, 0);
        ContentsDraw.draw(out, pose, state.tier, state.things, state.rise, state.lightCoords);
        ToolDraw.draw(out, pose, state.tier, BagDraw.type(state.tier, state.color), state.tool, state.lightCoords, 0);
        if (!state.lantern.isEmpty()) {
            BagModel model = BagDraw.model(state.tier);
            pose.pushPose();
            pose.translate(-model.lanternX() / 16.0F, -model.lanternY() / 16.0F, model.lanternZ() / 16.0F);
            LanternDraw.draw(out, pose, state.lantern, state.a1, state.b1, state.a2, state.b2, state.lightCoords, 0);
            pose.popPose();
        }
        pose.popPose();
    }
}
