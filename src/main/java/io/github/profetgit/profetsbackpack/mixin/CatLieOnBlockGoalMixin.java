package io.github.profetgit.profetsbackpack.mixin;

import io.github.profetgit.profetsbackpack.bag.BagBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.CatLieOnBlockGoal;
import net.minecraft.world.entity.ai.goal.MoveToBlockGoal;
import net.minecraft.world.entity.animal.feline.Cat;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Bags are in the game's own tag of places a cat sleeps on. Here it curls up along the roll, and gets off when the bag is opened. */
@Mixin(CatLieOnBlockGoal.class)
abstract class CatLieOnBlockGoalMixin extends MoveToBlockGoal {
    @Shadow @Final private Cat cat;

    private CatLieOnBlockGoalMixin(PathfinderMob mob, double speed, int range) {
        super(mob, speed, range);
    }

    /** The game's search starts two blocks down and skips the cat's own level, where bags stand: look there first, now and then. */
    @Override
    protected boolean findNearestBlock() {
        if (cat.getRandom().nextInt(4) == 0 && profets_backpack$ownerNear()) {
            BlockPos from = cat.blockPosition();
            for (BlockPos pos : BlockPos.withinBoxByManhattanDistance(from, 8, 1, 8)) {
                if (!(cat.level().getBlockState(pos).getBlock() instanceof BagBlock) || !isValidTarget(cat.level(), pos) || !cat.isWithinHome(pos)) continue;
                if (!cat.level().getEntitiesOfClass(Cat.class, new AABB(pos).expandTowards(0, 1, 0), other -> other != cat && other.isLying()).isEmpty()) continue;
                blockPos = pos.immutable();
                return true;
            }
        }
        return super.findNearestBlock();
    }

    /** A cat on a bag gets up and follows when its owner leaves: a bag is a camp, not a home. */
    @Override
    public boolean canContinueToUse() {
        return super.canContinueToUse() && (!(cat.level().getBlockState(blockPos).getBlock() instanceof BagBlock) || profets_backpack$ownerNear());
    }

    @Unique
    private boolean profets_backpack$ownerNear() {
        LivingEntity owner = cat.getOwner();
        return owner != null && cat.distanceToSqr(owner) < 16 * 16;
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void profets_backpack$settle(CallbackInfo info) {
        BlockState state = cat.level().getBlockState(blockPos);
        if (!isReachedTarget() || !(state.getBlock() instanceof BagBlock)) return;
        // a bag is much smaller than a bed: slide to its middle
        double dx = blockPos.getX() + 0.5 - cat.getX(), dz = blockPos.getZ() + 0.5 - cat.getZ();
        cat.getNavigation().stop();
        if (dx * dx + dz * dz > 1.0E-4) cat.setPos(cat.getX() + dx * 0.25, cat.getY(), cat.getZ() + dz * 0.25);
        float along = state.getValue(BagBlock.FACING).getCounterClockWise().toYRot();
        cat.setYRot(along);
        cat.setYBodyRot(along);
        cat.setYHeadRot(along);
    }

    @Inject(method = "isValidTarget", at = @At("HEAD"), cancellable = true)
    private void profets_backpack$onlyShut(LevelReader level, BlockPos pos, CallbackInfoReturnable<Boolean> info) {
        BlockState state = level.getBlockState(pos);
//? if >=26.1 {
        if (state.getBlock() instanceof BagBlock && state.getValue(BagBlock.OPEN)) info.setReturnValue(false);
//?} else {
/*        // here cats only know beds, not a tag of places: a shut bag counts as one
        if (state.getBlock() instanceof BagBlock) info.setReturnValue(!state.getValue(BagBlock.OPEN) && level.isEmptyBlock(pos.above()));
*///?}
    }

    @Inject(method = "stop", at = @At("HEAD"))
    private void profets_backpack$hopOff(CallbackInfo info) {
        BlockState state = cat.level().getBlockState(blockPos);
        if (!cat.isLying() || !(state.getBlock() instanceof BagBlock) || !state.getValue(BagBlock.OPEN)) return;
        Direction front = state.getValue(BagBlock.FACING);
        cat.setDeltaMovement(front.getStepX() * 0.28, 0.32, front.getStepZ() * 0.28);
    }
}
