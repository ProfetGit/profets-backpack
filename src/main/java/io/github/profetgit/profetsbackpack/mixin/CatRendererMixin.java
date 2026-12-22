package io.github.profetgit.profetsbackpack.mixin;

import io.github.profetgit.profetsbackpack.bag.BagBlock;
import net.minecraft.client.renderer.entity.CatRenderer;
import net.minecraft.client.renderer.entity.state.CatRenderState;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.animal.feline.Cat;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A lying cat is drawn a little above what it lies on: on a bag it sinks into the roll, which sits towards the front. */
@Mixin(CatRenderer.class)
abstract class CatRendererMixin {
    private static final double SINK = 0.08, FORWARD = 0.1;

    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/animal/feline/Cat;Lnet/minecraft/client/renderer/entity/state/CatRenderState;F)V", at = @At("TAIL"))
    private void profets_backpack$onTheRoll(Cat cat, CatRenderState state, float partial, CallbackInfo info) {
        if (state.lieDownAmount <= 0) return;
        BlockState bag = cat.level().getBlockState(cat.blockPosition());
        if (!(bag.getBlock() instanceof BagBlock)) return;
        Direction front = bag.getValue(BagBlock.FACING);
        state.y -= SINK * state.lieDownAmount;
        state.x += front.getStepX() * FORWARD * state.lieDownAmount;
        state.z += front.getStepZ() * FORWARD * state.lieDownAmount;
    }
}
