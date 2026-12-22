package io.github.profetgit.profetsbackpack.mixin.light;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.commands.RenderPass;
import io.github.profetgit.profetsbackpack.client.light.LightBuffers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Binds the light block next to Projection, Fog and Globals. Sodium draws terrain inside the same vanilla passes. */
@Mixin(RenderSystem.class)
public abstract class RenderSystemMixin {
    @Inject(method = "bindDefaultUniforms", at = @At("TAIL"))
    private static void profets_backpack$bind(RenderPass pass, CallbackInfo ci) {
        LightBuffers.bind(pass);
    }
}
