package io.github.profetgit.profetsbackpack.mixin;

import io.github.profetgit.profetsbackpack.bag.BackSlot;
import io.github.profetgit.profetsbackpack.bag.Bags;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Adds the back slot after vanilla's own slots, and sends a shift-clicked bag to it. */
@Mixin(InventoryMenu.class)
public abstract class InventoryMenuMixin extends AbstractContainerMenu {
    private InventoryMenuMixin(MenuType<?> type, int id) {
        super(type, id);
    }

    @Inject(method = "<init>", at = @At("TAIL"))
    private void profets_backpack$addBackSlot(Inventory inventory, boolean active, Player owner, CallbackInfo ci) {
        addSlot(new BackSlot(owner));
    }

    @Inject(method = "quickMoveStack", at = @At("HEAD"), cancellable = true)
    private void profets_backpack$wear(Player player, int index, CallbackInfoReturnable<ItemStack> cir) {
        if (index < InventoryMenu.INV_SLOT_START || index >= InventoryMenu.USE_ROW_SLOT_END) return;
        Slot from = slots.get(index);
        if (!Bags.isBag(from.getItem())) return;
        BackSlot back = BackSlot.of((InventoryMenu) (Object) this);
        if (back == null || !back.isActive() || back.hasItem()) return;
        ItemStack before = from.getItem().copy();
        back.setByPlayer(from.getItem().split(1));
        if (from.getItem().isEmpty()) from.setByPlayer(ItemStack.EMPTY, before);
        else from.setChanged();
        cir.setReturnValue(before);
    }
}
