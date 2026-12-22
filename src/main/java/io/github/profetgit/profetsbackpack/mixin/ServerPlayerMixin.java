package io.github.profetgit.profetsbackpack.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.github.profetgit.profetsbackpack.bag.Bags;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A parrot on a worn bag has something to hold on to: it stays through jumps and falls that don't hurt. */
@Mixin(ServerPlayer.class)
abstract class ServerPlayerMixin {
    @ModifyExpressionValue(method = "handleShoulderEntities", at = @At(value = "CONSTANT", args = "doubleValue=0.5"))
    private double profets_backpack$holdOn(double fall) {
        return Bags.worn((ServerPlayer) (Object) this).isEmpty() ? fall : 3.0;
    }
}
