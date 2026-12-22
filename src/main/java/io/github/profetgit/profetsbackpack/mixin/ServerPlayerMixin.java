package io.github.profetgit.profetsbackpack.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.github.profetgit.profetsbackpack.bag.Bags;
import net.minecraft.server.level.ServerPlayer;
import io.github.profetgit.profetsbackpack.bag.Carry;
import io.github.profetgit.profetsbackpack.bag.OwnBackStore;
import net.minecraft.world.damagesource.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.At;

/** A parrot on a worn bag has something to hold on to: it stays through jumps and falls that don't hurt. */
@Mixin(ServerPlayer.class)
abstract class ServerPlayerMixin {
//? if >=26.1 {
    @ModifyExpressionValue(method = "handleShoulderEntities", at = @At(value = "CONSTANT", args = "doubleValue=0.5"))
    private double profets_backpack$holdOn(double fall) {
        return Bags.worn((ServerPlayer) (Object) this).isEmpty() ? fall : 3.0;
    }
//?}

    @Inject(method = "die", at = @At("TAIL"))
    private void profets_backpack$died(DamageSource source, CallbackInfo info) {
        Carry.died((ServerPlayer) (Object) this, source);
    }

    /** A kept bag goes along to the new body. Fabric copies its own; this field is empty there. */
    @Inject(method = "restoreFrom", at = @At("TAIL"))
    private void profets_backpack$keep(ServerPlayer old, boolean everything, CallbackInfo info) {
        ((OwnBackStore.Wearer) this).profets_backpack$back(((OwnBackStore.Wearer) old).profets_backpack$back());
    }
}
