package io.github.profetgit.profetsbackpack.mixin.light;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import com.mojang.renderpearl.api.pipeline.ShaderType;
import io.github.profetgit.profetsbackpack.client.light.LightBuffers;
import io.github.profetgit.profetsbackpack.client.light.ShaderPatcher;
import java.util.Map;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Pipelines whose shader gets the light also declare its uniform block. Covers vanilla and Sodium terrain alike. */
@Mixin(RenderPipeline.Builder.class)
public abstract class RenderPipelineBuilderMixin {
    @Shadow @Final private Map<ShaderType, Identifier> shaders;

    @Shadow public abstract RenderPipeline.Builder withBindGroupLayout(BindGroupLayout layout);

    @Inject(method = "build", at = @At("HEAD"))
    private void profets_backpack$declare(CallbackInfoReturnable<RenderPipeline> cir) {
        if (ShaderPatcher.wants(shaders.get(ShaderType.FRAGMENT))) withBindGroupLayout(LightBuffers.LAYOUT);
    }
}
