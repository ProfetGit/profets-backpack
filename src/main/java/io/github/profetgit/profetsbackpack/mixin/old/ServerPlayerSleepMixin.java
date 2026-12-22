package io.github.profetgit.profetsbackpack.mixin.old;

import io.github.profetgit.profetsbackpack.bag.BagBlock;
import io.github.profetgit.profetsbackpack.bag.Bedroll;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A bedroll never sets the spawn, and the game checks the side it was rolled out to. NeoForge moves the vanilla checks into a lambda: hook what they call. */
@Mixin(ServerPlayer.class)
abstract class ServerPlayerSleepMixin {
    @Inject(method = "setRespawnPosition(Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/core/BlockPos;FZZ)V", at = @At("HEAD"), cancellable = true)
    private void profets_backpack$noSpawn(ResourceKey<Level> world, BlockPos bed, float yaw, boolean forced, boolean tell, CallbackInfo ci) {
        Level level = ((ServerPlayer) (Object) this).level();
        if (bed != null && world == level.dimension() && level.getBlockState(bed).getBlock() instanceof BagBlock) ci.cancel();
    }

    @ModifyVariable(method = "bedInRange", at = @At("HEAD"), argsOnly = true)
    private Direction profets_backpack$inRange(Direction way, BlockPos bed) {
        return profets_backpack$rolledOut(way, bed);
    }

    @ModifyVariable(method = "bedBlocked", at = @At("HEAD"), argsOnly = true)
    private Direction profets_backpack$blocked(Direction way, BlockPos bed) {
        return profets_backpack$rolledOut(way, bed);
    }

    @Unique
    private Direction profets_backpack$rolledOut(Direction way, BlockPos bed) {
        var bag = Bedroll.under(((ServerPlayer) (Object) this).level(), bed);
        return bag == null ? way : bag.mat().getOpposite();
    }
}
