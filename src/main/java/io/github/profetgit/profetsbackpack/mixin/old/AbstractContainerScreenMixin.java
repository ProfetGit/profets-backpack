package io.github.profetgit.profetsbackpack.mixin.old;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.profetgit.profetsbackpack.client.BagScreen;
import io.github.profetgit.profetsbackpack.client.Gui;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Counts of three and more digits smaller on the bag's screen, so they stay inside their slot. Later versions let the screen do it. */
@Mixin(AbstractContainerScreen.class)
abstract class AbstractContainerScreenMixin {
    @WrapOperation(method = "renderSlot", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/gui/GuiGraphics;renderItemDecorations(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;IILjava/lang/String;)V"))
    private void profets_backpack$smallCount(GuiGraphics graphics, Font font, ItemStack stack, int x, int y, String text, Operation<Void> draw) {
        boolean small = text == null && stack.getCount() >= 100 && (Object) this instanceof BagScreen;
        draw.call(graphics, font, stack, x, y, small ? "" : text);
        if (small) Gui.smallCount(graphics, Minecraft.getInstance(), String.valueOf(stack.getCount()), x, y);
    }
}
