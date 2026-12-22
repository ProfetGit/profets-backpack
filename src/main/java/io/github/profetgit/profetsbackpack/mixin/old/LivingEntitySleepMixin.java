package io.github.profetgit.profetsbackpack.mixin.old;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.profetgit.profetsbackpack.bag.BagBlock;
import io.github.profetgit.profetsbackpack.bag.BagBlockEntity;
import io.github.profetgit.profetsbackpack.bag.Bedroll;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Whoever sleeps at a bag lies in the bedroll beside it, not on top of the bag, and it is rolled up when they get out. */
@Mixin(LivingEntity.class)
abstract class LivingEntitySleepMixin extends Entity {
    private LivingEntitySleepMixin(EntityType<?> type, Level level) {
        super(type, level);
    }

    @Inject(method = "setPosToBed(Lnet/minecraft/core/BlockPos;)V", at = @At("HEAD"), cancellable = true)
    private void profets_backpack$intoBedroll(BlockPos bed, CallbackInfo info) {
        var bag = Bedroll.under(level(), bed);
        if (bag == null) return;
        setPos(bag.sleepSpot());
        info.cancel();
    }

    /** Your own game lets a sleeper sink to the block below; here that is the ground under the bedroll. */
    @Inject(method = "travel", at = @At("HEAD"), cancellable = true)
    private void profets_backpack$stayInBedroll(Vec3 input, CallbackInfo info) {
        BlockPos bed = ((LivingEntity) (Object) this).getSleepingPos().orElse(null);
        var bag = bed == null ? null : Bedroll.under(level(), bed);
        if (bag == null) return;
        setDeltaMovement(Vec3.ZERO);
        setPos(bag.sleepSpot());
        info.cancel();
    }

    @ModifyReturnValue(method = "getBedOrientation", at = @At("RETURN"))
    private Direction profets_backpack$headAtBag(Direction way) {
        BlockPos bed = way == null ? null : ((LivingEntity) (Object) this).getSleepingPos().orElse(null);
        var bag = bed == null ? null : Bedroll.under(level(), bed);
        return bag == null ? way : bag.mat().getOpposite();
    }

    @Inject(method = "clearSleepingPos", at = @At("HEAD"))
    private void profets_backpack$rollUp(CallbackInfo info) {
        BlockPos bed = ((LivingEntity) (Object) this).getSleepingPos().orElse(null);
        if (bed == null || level().isClientSide()) return;
        if (level().getBlockState(bed).getBlock() instanceof BagBlock block && level().getBlockEntity(bed) instanceof BagBlockEntity) block.onStopSleeping(level(), bed);
    }
}
