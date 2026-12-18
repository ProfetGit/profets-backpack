package io.github.profetgit.profetsbackpack.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.profetgit.profetsbackpack.bag.BagBlock;
import io.github.profetgit.profetsbackpack.bag.BagBlockEntity;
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

        float age = bag.getLevel().getGameTime() - bag.placedAt() + partial;
        state.squash = age >= 0 && age < 12 ? (float) (Math.exp(-age / 3.5F) * Math.cos(age * 0.9F)) * 0.22F : 0;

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
        pose.scale(-(1 + state.squash * 0.6F), -(1 - state.squash), 1 + state.squash * 0.6F);
        BagDraw.body(out, pose, state.flap, state.lightCoords, 0);
        pose.popPose();
    }
}
