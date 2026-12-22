package io.github.profetgit.profetsbackpack.mixin.iris;

import io.github.profetgit.profetsbackpack.client.light.OldLight;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Sodium (0.5 and 0.8) and Embeddium hand their shaders to the driver themselves. */
@Pseudo
@Mixin(targets = {"me.jellysquid.mods.sodium.client.gl.shader.ShaderWorkarounds", "net.caffeinemc.mods.sodium.client.gl.shader.ShaderWorkarounds",
    "org.embeddedt.embeddium.impl.gl.shader.ShaderWorkarounds"}, remap = false)
public abstract class SodiumSourceMixin {
    @ModifyVariable(method = "safeShaderSource", at = @At("HEAD"), argsOnly = true, require = 0, remap = false)
    private static CharSequence profets_backpack$patch(CharSequence text) {
        return OldLight.patch(text.toString());
    }
}
