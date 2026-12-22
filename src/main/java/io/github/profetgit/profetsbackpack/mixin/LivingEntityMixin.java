package io.github.profetgit.profetsbackpack.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.profetgit.profetsbackpack.bag.Bedroll;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.CollisionGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Whoever sleeps at a bag lies in the bedroll beside it, not on top of the bag. */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin extends Entity {
    private LivingEntityMixin(EntityType<?> type, Level level) {
        super(type, level);
    }

    @Inject(method = "setPosToBed(DLnet/minecraft/core/BlockPos;)V", at = @At("HEAD"), cancellable = true)
    private void profets_backpack$intoBedroll(double height, BlockPos bed, CallbackInfo info) {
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

    @WrapOperation(method = "lambda$stopSleeping$0", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/block/AbstractBedBlock;findStandUpPosition(Lnet/minecraft/world/entity/EntityType;Lnet/minecraft/world/level/CollisionGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;F)Ljava/util/Optional;"))
    private Optional<Vec3> profets_backpack$besideBedroll(EntityType<?> type, CollisionGetter level, BlockPos bed, Direction way, float yaw, Operation<Optional<Vec3>> call) {
        var bag = Bedroll.under(level(), bed);
        return call.call(type, level, bed, bag == null ? way : bag.mat().getOpposite(), yaw);
    }
}
