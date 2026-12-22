package io.github.profetgit.profetsbackpack.mixin.old;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.profetgit.profetsbackpack.bag.BagItem;
import io.github.profetgit.profetsbackpack.client.BagItemDraw;
import io.github.profetgit.profetsbackpack.old.client.SubmitNodeCollector;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A bag outside the inventory is the bag itself, drawn by {@link BagItemDraw}. */
@Mixin(BlockEntityWithoutLevelRenderer.class)
abstract class BlockEntityWithoutLevelRendererMixin {
    @Inject(method = "renderByItem", at = @At("HEAD"), cancellable = true)
    private void profets_backpack$bag(ItemStack stack, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers, int light, int overlay, CallbackInfo info) {
        if (!(stack.getItem() instanceof BagItem item)) return;
        BagItemDraw.draw(new SubmitNodeCollector(buffers), pose, item.tier(), stack, BagItemDraw.holder(stack), light, 0);
        info.cancel();
    }
}
