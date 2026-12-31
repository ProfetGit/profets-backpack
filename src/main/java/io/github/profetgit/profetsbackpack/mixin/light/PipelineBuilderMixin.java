package io.github.profetgit.profetsbackpack.mixin.light;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.pipeline.PipelineBuilder;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.ShaderSource;
import com.mojang.renderpearl.api.pipeline.CompiledRenderPipeline;
//? if >=26.4 {
import com.mojang.renderpearl.api.pipeline.RenderPassLayout;
//?}
import io.github.profetgit.profetsbackpack.client.light.ShaderPatcher;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Every pipeline compile ends here: vanilla's own terrain pipelines from ShaderManager's resource reload (they never go
 * through PipelineCache.get), Sodium's and other late ones from PipelineCache.get. Runs on the reload's worker threads.
 */
@Mixin(PipelineBuilder.class)
public abstract class PipelineBuilderMixin {
//? if >=26.4 {
    @WrapMethod(method = "compilePipeline(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lcom/mojang/renderpearl/api/pipeline/RenderPassLayout$Subpass;Lcom/mojang/blaze3d/pipeline/ShaderSource;)Lcom/mojang/renderpearl/api/pipeline/CompiledRenderPipeline$Pending;")
    private CompiledRenderPipeline.Pending profets_backpack$patch(RenderPipeline pipeline, RenderPassLayout.Subpass subpass, ShaderSource source,
                                                           Operation<CompiledRenderPipeline.Pending> original) {
        return ShaderPatcher.compile(pipeline, source, s -> original.call(pipeline, subpass, s));
    }
//?} else {
/*    @WrapMethod(method = "compilePipeline")
    private java.util.concurrent.CompletableFuture<CompiledRenderPipeline.Pending> profets_backpack$patch(RenderPipeline pipeline, ShaderSource source,
            java.util.concurrent.Executor executor, Operation<java.util.concurrent.CompletableFuture<CompiledRenderPipeline.Pending>> original) {
        return ShaderPatcher.compile(pipeline, source, s -> original.call(pipeline, s, executor));
    }
*///?}

    @Inject(method = "generateBackendCreateInfo", at = @At("RETURN"))
    private void profets_backpack$failed(CallbackInfoReturnable<?> cir, @Local(argsOnly = true) ShaderSource source) {
        if (cir.getReturnValue() == null) ShaderPatcher.failed(source);
    }
}
