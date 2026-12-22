package io.github.profetgit.profetsbackpack.mixin.old;

import io.github.profetgit.profetsbackpack.bag.Bedroll;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.CollisionGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Out of the bedroll you stand up beside it, wherever it was rolled out to. */
@Mixin(BedBlock.class)
abstract class BedBlockMixin {
    @ModifyVariable(method = "findStandUpPosition", at = @At("HEAD"), argsOnly = true)
    private static Direction profets_backpack$besideBedroll(Direction way, EntityType<?> type, CollisionGetter level, BlockPos bed, Direction same, float yaw) {
        var bag = level instanceof Level world ? Bedroll.under(world, bed) : null;
        return bag == null ? way : bag.mat().getOpposite();
    }
}
