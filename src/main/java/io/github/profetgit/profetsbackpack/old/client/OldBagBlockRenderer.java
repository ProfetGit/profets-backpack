package io.github.profetgit.profetsbackpack.old.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.profetgit.profetsbackpack.bag.BagBlockEntity;
import io.github.profetgit.profetsbackpack.client.BagBlockDraw;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;

/** A bag on the ground. */
public final class OldBagBlockRenderer implements BlockEntityRenderer<BagBlockEntity> {
    private final BagBlockDraw.Look look = new BagBlockDraw.Look();

    @Override
    public void render(BagBlockEntity bag, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        look.light = light;
        BagBlockDraw.read(bag, look, partial);
        BagBlockDraw.draw(look, pose, new SubmitNodeCollector(buffers));
    }
}
