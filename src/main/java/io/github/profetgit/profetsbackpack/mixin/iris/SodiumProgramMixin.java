package io.github.profetgit.profetsbackpack.mixin.iris;

import io.github.profetgit.profetsbackpack.client.light.OldLight;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = {"me.jellysquid.mods.sodium.client.gl.shader.GlProgram$Builder", "net.caffeinemc.mods.sodium.client.gl.shader.GlProgram$Builder",
    "org.embeddedt.embeddium.impl.gl.shader.GlProgram$Builder"}, remap = false)
public abstract class SodiumProgramMixin {
    @Shadow(remap = false) @Final private int program;

    @Inject(method = "link", at = @At("RETURN"), require = 0, remap = false)
    private void profets_backpack$linked(CallbackInfoReturnable<Object> cir) {
        OldLight.linked(program, true);
    }
}
