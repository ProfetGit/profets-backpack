package io.github.profetgit.profetsbackpack.mixin.old;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.github.profetgit.profetsbackpack.bag.Bags;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A parrot on a worn bag has something to hold on to: it stays through jumps and falls that don't hurt. */
@Mixin(Player.class)
abstract class PlayerMixin {
    @ModifyExpressionValue(method = "aiStep", at = @At(value = "CONSTANT", args = "floatValue=0.5"))
    private float profets_backpack$holdOn(float fall) {
        return Bags.worn((Player) (Object) this).isEmpty() ? fall : 3.0F;
    }
}
