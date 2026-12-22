package io.github.profetgit.profetsbackpack.mixin.old;

import io.github.profetgit.profetsbackpack.bag.BagItem;
import io.github.profetgit.profetsbackpack.old.client.FlatIcon;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import com.mojang.blaze3d.vertex.PoseStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** In the inventory a bag is its flat icon in its colour. */
@Mixin(ItemRenderer.class)
abstract class ItemRendererMixin {
    @ModifyVariable(method = "render", at = @At("HEAD"), argsOnly = true)
    private BakedModel profets_backpack$icon(BakedModel model, ItemStack stack, ItemDisplayContext context, boolean left, PoseStack pose, MultiBufferSource buffers, int light, int overlay, BakedModel same) {
        return context == ItemDisplayContext.GUI && stack.getItem() instanceof BagItem ? FlatIcon.of(model, stack) : model;
    }
}
