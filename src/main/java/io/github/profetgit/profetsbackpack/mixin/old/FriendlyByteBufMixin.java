package io.github.profetgit.profetsbackpack.mixin.old;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 1.20.1 sends a stack's count as one byte, so a Deep Pockets stack of 128 or more would arrive empty: the real count travels in its tag. */
@Mixin(FriendlyByteBuf.class)
abstract class FriendlyByteBufMixin {
    @Unique private static final String profets_backpack$COUNT = "profets_backpack_count";

    @Inject(method = "writeItem", at = @At("HEAD"), cancellable = true)
    private void profets_backpack$big(ItemStack stack, CallbackInfoReturnable<FriendlyByteBuf> cir) {
        if (stack.getCount() <= Byte.MAX_VALUE) return;
        ItemStack small = stack.copyWithCount(1);
        small.getOrCreateTag().putInt(profets_backpack$COUNT, stack.getCount());
        cir.setReturnValue(((FriendlyByteBuf) (Object) this).writeItem(small));
    }

    @Inject(method = "readItem", at = @At("RETURN"))
    private void profets_backpack$bigAgain(CallbackInfoReturnable<ItemStack> cir) {
        ItemStack stack = cir.getReturnValue();
        if (stack.getTag() == null || !stack.getTag().contains(profets_backpack$COUNT)) return;
        stack.setCount(stack.getTag().getInt(profets_backpack$COUNT));
        stack.removeTagKey(profets_backpack$COUNT);
    }
}
