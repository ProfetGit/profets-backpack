package io.github.profetgit.profetsbackpack.mixin;

import io.github.profetgit.profetsbackpack.selftest.SelfTest;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Tests only: films the player from a spot that keeps its distance but does not turn with them. */
@Mixin(value = Camera.class, priority = 2000)
abstract class TestCameraMixin {
    @Shadow
    protected abstract void setPosition(Vec3 position);

    @Shadow
    protected abstract void setRotation(float yRot, float xRot);

    @Shadow
    private void prepareCullFrustum() {}

    @Inject(method = "alignWithEntity", at = @At("TAIL"))
    private void profets_backpack$film(float partial, CallbackInfo info) {
        profets_backpack$aim(partial);
    }

    /** Again last of all: animation mods bring a camera of their own. */
    @Inject(method = "extractRenderState", at = @At("HEAD"))
    private void profets_backpack$filmLast(CameraRenderState state, DeltaTracker time, CallbackInfo info) {
        if (profets_backpack$aim(Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false))) prepareCullFrustum();
    }

    @Unique
    private boolean profets_backpack$aim(float partial) {
        if (!SelfTest.active() || SelfTest.film == null || Minecraft.getInstance().player == null) return false;
        float yaw = SelfTest.film[0], pitch = SelfTest.film[1], far = SelfTest.film[2];
        Vec3 look = Vec3.directionFromRotation(pitch, yaw);
        setRotation(yaw, pitch);
        setPosition(Minecraft.getInstance().player.getPosition(partial).add(0, SelfTest.film[3], 0).subtract(look.scale(far)));
        return true;
    }
}
