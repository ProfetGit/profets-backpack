package io.github.profetgit.profetsbackpack.mixin;

import io.github.profetgit.profetsbackpack.bag.OwnBackStore;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//? if >=1.21.6 {
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
//?} else {
/*import net.minecraft.nbt.CompoundTag;
*///?}

/** The back slot of {@link OwnBackStore}, saved with whoever has it. On a Fabric server it stays empty: the attachment has the bag. */
@Mixin(LivingEntity.class)
abstract class LivingEntityBackMixin implements OwnBackStore.Wearer {
    @Unique private static final String profets_backpack$KEY = "profets_backpack:back";
    @Unique private ItemStack profets_backpack$back = ItemStack.EMPTY;

    @Override
    public ItemStack profets_backpack$back() {
        return profets_backpack$back;
    }

    @Override
    public void profets_backpack$back(ItemStack bag) {
        profets_backpack$back = bag;
    }

//? if >=1.21.6 {
    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void profets_backpack$save(ValueOutput output, CallbackInfo info) {
        if (!profets_backpack$back.isEmpty()) output.store(profets_backpack$KEY, ItemStack.CODEC, profets_backpack$back);
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void profets_backpack$load(ValueInput input, CallbackInfo info) {
        profets_backpack$back = input.read(profets_backpack$KEY, ItemStack.CODEC).orElse(ItemStack.EMPTY);
    }
//?} else if >=1.21 {
/*    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void profets_backpack$save(CompoundTag tag, CallbackInfo info) {
        if (!profets_backpack$back.isEmpty()) tag.put(profets_backpack$KEY, profets_backpack$back.save(((LivingEntity) (Object) this).registryAccess()));
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void profets_backpack$load(CompoundTag tag, CallbackInfo info) {
        profets_backpack$back = ItemStack.parseOptional(((LivingEntity) (Object) this).registryAccess(), tag.getCompound(profets_backpack$KEY));
    }
*///?} else {
/*    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void profets_backpack$save(CompoundTag tag, CallbackInfo info) {
        if (!profets_backpack$back.isEmpty()) tag.put(profets_backpack$KEY, profets_backpack$back.save(new CompoundTag()));
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void profets_backpack$load(CompoundTag tag, CallbackInfo info) {
        profets_backpack$back = ItemStack.of(tag.getCompound(profets_backpack$KEY));
    }
*///?}
}
