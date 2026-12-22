package io.github.profetgit.profetsbackpack.mixin.light;

import io.github.profetgit.profetsbackpack.client.light.LanternLight;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.extract.LevelExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Puts this frame's lights in place before anything asks for its light: entities are extracted in here. */
@Mixin(LevelExtractor.class)
public abstract class LevelExtractorMixin {
    @Inject(method = "extract", at = @At("HEAD"))
    private void profets_backpack$place(CallbackInfo ci) {
        LanternLight.place(Minecraft.getInstance());
    }
}
