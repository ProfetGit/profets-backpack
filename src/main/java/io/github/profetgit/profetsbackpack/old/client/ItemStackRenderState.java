package io.github.profetgit.profetsbackpack.old.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Stands in for the newer game's class of this name: an item as it looks in a frame. */
public final class ItemStackRenderState {
    private final ItemStack stack;
    private final BakedModel model;

    public ItemStackRenderState(ItemStack stack) {
        this.stack = stack;
        this.model = Minecraft.getInstance().getItemRenderer().getModel(stack, Minecraft.getInstance().level, null, 0);
    }

    public boolean usesBlockLight() {
        return model.usesBlockLight();
    }

    public void submit(PoseStack pose, SubmitNodeCollector out, int light, int overlay, int outline) {
        Minecraft.getInstance().getItemRenderer().render(stack, ItemDisplayContext.FIXED, false, pose, out.buffers(), light, overlay, model);
    }
}
