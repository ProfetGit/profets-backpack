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

/** A bag on the ground: it lands with a squash, and the flap flops open while someone looks inside. */
final class BagBlockRenderer implements BlockEntityRenderer<BagBlockEntity, BagBlockRenderer.State> {
    private static final float OPEN = 2.75F;

    static final class State extends BlockEntityRenderState {
        float yaw, flap, squash;
        Tier tier = Tier.LEATHER;
        net.minecraft.world.item.DyeColor color;
        net.minecraft.world.item.ItemStack lantern = net.minecraft.world.item.ItemStack.EMPTY;
        float swingA, swingB;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(BagBlockEntity bag, State state, float partial, Vec3 camera,
                                   ModelFeatureRenderer.CrumblingOverlay breaking) {
        BlockEntityRenderer.super.extractRenderState(bag, state, partial, camera, breaking);
        state.yaw = bag.getBlockState().getValue(BagBlock.FACING).toYRot();
        state.tier = bag.tier();
        state.color = Bags.color(bag.bag());
        state.lantern = Bags.lantern(bag.bag());

        float age = bag.getLevel().getGameTime() - bag.placedAt() + partial;
        state.squash = age >= 0 && age < 12 ? (float) (Math.exp(-age / 3.5F) * Math.cos(age * 0.9F)) * 0.22F : 0;

        // a lantern sways for a while after the bag lands
        state.swingA = age >= 0 ? (float) (0.22 * Math.exp(-age / 28.0) * Math.sin(age * 0.42)) : 0;
        state.swingB = age >= 0 ? (float) (0.16 * Math.exp(-age / 34.0) * Math.cos(age * 0.31)) : 0;

        float target = bag.getBlockState().getValue(BagBlock.OPEN) ? OPEN : 0;
        long now = System.nanoTime();
        float dt = bag.flapTime == 0 ? 0 : Math.min(0.1F, (now - bag.flapTime) / 1.0e9F);
        if (bag.flapTime == 0) bag.flapAngle = target;
        bag.flapTime = now;
        while (dt > 0) {
            float h = Math.min(1 / 120.0F, dt);
            dt -= h;
            bag.flapSpeed += h * (120 * (target - bag.flapAngle) - 9 * bag.flapSpeed);
            bag.flapAngle += h * bag.flapSpeed;
            // shut flaps hit the bag and bounce
            if (bag.flapAngle < 0) {
                bag.flapAngle = 0;
                bag.flapSpeed = -bag.flapSpeed * 0.3F;
            }
        }
        state.flap = bag.flapAngle;
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector out, CameraRenderState camera) {
        pose.pushPose();
        pose.translate(0.5F, 0.0F, 0.5F);
        pose.rotateDegrees(Axis.YP, -state.yaw);
        pose.scale(-0.5F * (1 + state.squash * 0.6F), -0.5F * (1 - state.squash), 0.5F * (1 + state.squash * 0.6F));
        // the bag's own middle, front to back, over the block's middle
        BagDims d = state.tier.dims;
        pose.translate(0.0F, 0.0F, -(d.z0 + d.z1) / 2 / 16.0F);
        BagDraw.body(out, pose, state.tier, BagDraw.type(state.tier, state.color), !state.lantern.isEmpty(), state.flap, state.lightCoords, 0);
        if (!state.lantern.isEmpty()) {
            BagModel model = BagDraw.model(state.tier);
            pose.pushPose();
            pose.translate(-model.lanternX() / 16.0F, -model.lanternY() / 16.0F, model.lanternZ() / 16.0F);
            LanternDraw.draw(out, pose, state.lantern, state.swingA, state.swingB, state.swingA * 1.4F, state.swingB * 1.4F, state.lightCoords, 0);
            pose.popPose();
        }
        pose.popPose();
    }
}
