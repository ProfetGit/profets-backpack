package io.github.profetgit.profetsbackpack.mixin.light;

import com.llamalad7.mixinextras.sugar.Local;
import io.github.profetgit.profetsbackpack.client.light.LanternLight;
import io.github.profetgit.profetsbackpack.client.light.LightBuffers;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Writes this frame's lights before the level's passes run, so all of them bind the same finished buffer. */
@Mixin(LevelRenderer.class)
public abstract class LevelRendererMixin {
    @Inject(method = "render", at = @At(value = "INVOKE",
        target = "Lcom/mojang/blaze3d/framegraph/FrameGraphBuilder;execute(Lcom/mojang/blaze3d/resource/GraphicsResourceAllocator;Lcom/mojang/blaze3d/framegraph/FrameGraphBuilder$Inspector;)V"))
    private void profets_backpack$upload(CallbackInfo ci, @Local(argsOnly = true) CameraRenderState camera) {
        LightBuffers.upload(camera.pos);
    }
}
