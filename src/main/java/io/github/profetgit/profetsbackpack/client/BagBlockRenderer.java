package io.github.profetgit.profetsbackpack.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.profetgit.profetsbackpack.bag.BagBlockEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.Vec3;

/** A bag on the ground: it lands with a squash, and the lid flops back while someone looks inside. */
public final class BagBlockRenderer implements BlockEntityRenderer<BagBlockEntity, BagBlockRenderer.State> {
//? if >=26.4 {
    public static net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider<BagBlockEntity, State> provider() {
        return context -> new BagBlockRenderer();
    }
//?}

    public static final class State extends BlockEntityRenderState {
        final BagBlockDraw.Look look = new BagBlockDraw.Look();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(BagBlockEntity bag, State state, float partial, Vec3 camera,
                                   ModelFeatureRenderer.CrumblingOverlay breaking) {
        BlockEntityRenderer.super.extractRenderState(bag, state, partial, camera, breaking);
        state.look.light = state.lightCoords;
        BagBlockDraw.read(bag, state.look, partial);
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector out, CameraRenderState camera) {
        BagBlockDraw.draw(state.look, pose, out);
    }
}
