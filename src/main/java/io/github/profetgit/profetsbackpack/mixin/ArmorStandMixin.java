package io.github.profetgit.profetsbackpack.mixin;

import io.github.profetgit.profetsbackpack.bag.Carry;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** An armour stand wears a bag on its back, beside whatever armour it has, and never loses it. */
@Mixin(ArmorStand.class)
abstract class ArmorStandMixin {
    @Shadow
    private int disabledSlots;

    @Shadow
    private EquipmentSlot getClickedSlot(Vec3 location) {
        throw new AssertionError();
    }

    @Inject(method = "interact", at = @At("HEAD"), cancellable = true)
    private void profets_backpack$bag(Player player, InteractionHand hand, Vec3 location, CallbackInfoReturnable<InteractionResult> info) {
        ArmorStand stand = (ArmorStand) (Object) this;
        // a stand locked by a map stays as its maker left it
        if (!(player instanceof ServerPlayer server) || player.isSpectator() || stand.isMarker() || disabledSlots != 0) return;
        boolean armour = stand.hasItemInSlot(getClickedSlot(location));
        if (Carry.stand(server, stand, hand, location, armour)) info.setReturnValue(InteractionResult.SUCCESS_SERVER);
    }

//? if >=26.4 {
    @Inject(method = "kill(Lnet/minecraft/server/level/ServerLevel;)V", at = @At("HEAD"))
    private void profets_backpack$drop(ServerLevel level, CallbackInfo info) {
//?} else if >=26.1 {
/*    @Inject(method = "kill(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/Entity;)V", at = @At("HEAD"))
    private void profets_backpack$drop(ServerLevel level, net.minecraft.world.entity.Entity killer, CallbackInfo info) {
*///?} else {
/*    @Inject(method = "kill()V", at = @At("HEAD"))
    private void profets_backpack$drop(CallbackInfo info) {
        if (!(((ArmorStand) (Object) this).level() instanceof ServerLevel level)) return;
*///?}
        Carry.dropFrom(level, (ArmorStand) (Object) this);
    }
}
