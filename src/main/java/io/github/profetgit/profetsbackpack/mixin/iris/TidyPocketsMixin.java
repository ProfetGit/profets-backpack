package io.github.profetgit.profetsbackpack.mixin.iris;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.github.profetgit.profetsbackpack.bag.BagMenu;
import java.util.List;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Tidy Pockets takes every slot of a chest screen that is not yours for storage, so sorting a bag pulled the lantern, the tool,
 * the gadgets and the crafting grid into it. In a bag only the rows are storage.
 */
@Pseudo
@Mixin(targets = "io.github.profetgit.tidypockets.inv.Inv", remap = false)
public abstract class TidyPocketsMixin {
    @Inject(method = "containerSlots", at = @At("RETURN"), cancellable = true, require = 0, remap = false)
    private static void profets_backpack$rows(AbstractContainerMenu menu, Player player, CallbackInfoReturnable<List<Slot>> cir) {
        if (menu instanceof BagMenu bag) cir.setReturnValue(cir.getReturnValue().stream().filter(slot -> slot.index < bag.getRowCount() * 9).toList());
    }

    /** Its sorting can't move a stack over the normal size (Deep Pockets): those stay where they are, the rest is sorted. */
    @ModifyExpressionValue(method = "sortRegion", at = @At(value = "INVOKE", target = "Lio/github/profetgit/tidypockets/inv/Inv;containerSlots", remap = false),
        require = 0, remap = false)
    private static List<Slot> profets_backpack$movable(List<Slot> slots) {
        return slots.stream().filter(slot -> slot.getItem().getCount() <= slot.getItem().getMaxStackSize()).toList();
    }
}
