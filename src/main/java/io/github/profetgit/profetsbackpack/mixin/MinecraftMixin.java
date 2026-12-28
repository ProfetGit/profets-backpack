package io.github.profetgit.profetsbackpack.mixin;

import io.github.profetgit.profetsbackpack.client.ProfetsBackpackClient;
import io.github.profetgit.profetsbackpack.selftest.SelfTest;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
    @Inject(method = "runTick", at = @At("TAIL"))
    private void profets_backpack$frame(boolean advance, CallbackInfo ci) {
//? if >=26.1 {
        io.github.profetgit.profetsbackpack.client.moves.Moves.frame();
//?}
        if (SelfTest.active()) SelfTest.onFrame((Minecraft) (Object) this);
    }

    @Inject(method = "startUseItem", at = @At("HEAD"), cancellable = true)
    private void profets_backpack$useSpent(CallbackInfo ci) {
        if (ProfetsBackpackClient.useSpent) ci.cancel();
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void profets_backpack$tick(CallbackInfo ci) {
        if (!((Minecraft) (Object) this).options.keyUse.isDown()) ProfetsBackpackClient.useSpent = false;
        if (SelfTest.active()) SelfTest.onClientTick((Minecraft) (Object) this);
    }
}
