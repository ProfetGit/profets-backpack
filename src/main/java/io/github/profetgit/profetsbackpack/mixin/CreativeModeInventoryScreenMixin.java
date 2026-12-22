package io.github.profetgit.profetsbackpack.mixin;

import io.github.profetgit.profetsbackpack.bag.BackSlot;
import io.github.profetgit.profetsbackpack.bag.Bags;
import io.github.profetgit.profetsbackpack.client.Gui;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Vanilla lays every slot after the shield out as a hotbar slot: put the back slot in its own place. */
@Mixin(CreativeModeInventoryScreen.class)
public abstract class CreativeModeInventoryScreenMixin extends AbstractContainerScreen<CreativeModeInventoryScreen.ItemPickerMenu> {
    private static final String WRAPPER =
        "Lnet/minecraft/client/gui/screens/inventory/CreativeModeInventoryScreen$SlotWrapper;<init>(Lnet/minecraft/world/inventory/Slot;III)V";

    private CreativeModeInventoryScreenMixin(CreativeModeInventoryScreen.ItemPickerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Shadow public abstract boolean isInventoryOpen();

    @ModifyArg(method = "showTab", at = @At(value = "INVOKE", target = WRAPPER), index = 2)
    private int profets_backpack$x(Slot target, int index, int x, int y) {
        return target instanceof BackSlot ? BackSlot.CREATIVE_X : x;
    }

    @ModifyArg(method = "showTab", at = @At(value = "INVOKE", target = WRAPPER), index = 3)
    private int profets_backpack$y(Slot target, int index, int x, int y) {
        return target instanceof BackSlot ? BackSlot.CREATIVE_Y : y;
    }

    @Inject(method = "extractBackground", at = @At("TAIL"))
    private void profets_backpack$backSlot(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        if (isInventoryOpen() && !(minecraft.player != null && Bags.slotElsewhere(minecraft.player))) Gui.slot(graphics, leftPos + BackSlot.CREATIVE_X, topPos + BackSlot.CREATIVE_Y);
    }
}
