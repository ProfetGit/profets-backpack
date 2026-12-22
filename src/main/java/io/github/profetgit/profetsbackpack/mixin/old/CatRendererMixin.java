package io.github.profetgit.profetsbackpack.mixin.old;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.profetgit.profetsbackpack.bag.BagBlock;
import net.minecraft.client.renderer.entity.CatRenderer;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A lying cat is drawn a little above what it lies on: on a bag it sinks into the roll, which sits towards the front. */
@Mixin(CatRenderer.class)
abstract class CatRendererMixin {
    private static final double SINK = 0.08, FORWARD = 0.1;

//? if >=1.21 {
    @Inject(method = "setupRotations(Lnet/minecraft/world/entity/animal/Cat;Lcom/mojang/blaze3d/vertex/PoseStack;FFFF)V", at = @At("HEAD"))
    private void profets_backpack$onTheRoll(Cat cat, PoseStack pose, float age, float yaw, float partial, float scale, CallbackInfo info) {
//?} else {
/*    @Inject(method = "setupRotations(Lnet/minecraft/world/entity/animal/Cat;Lcom/mojang/blaze3d/vertex/PoseStack;FFF)V", at = @At("HEAD"))
    private void profets_backpack$onTheRoll(Cat cat, PoseStack pose, float age, float yaw, float partial, CallbackInfo info) {
*///?}
        float lies = cat.getLieDownAmount(partial);
        if (lies <= 0) return;
        BlockState bag = cat.level().getBlockState(cat.blockPosition());
        if (!(bag.getBlock() instanceof BagBlock)) return;
        Direction front = bag.getValue(BagBlock.FACING);
        pose.translate(front.getStepX() * FORWARD * lies, -SINK * lies, front.getStepZ() * FORWARD * lies);
    }
}
