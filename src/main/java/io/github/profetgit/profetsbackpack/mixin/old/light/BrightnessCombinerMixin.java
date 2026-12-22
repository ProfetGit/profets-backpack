package io.github.profetgit.profetsbackpack.mixin.old.light;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import it.unimi.dsi.fastutil.ints.Int2IntFunction;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.blockentity.BrightnessCombiner;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The game compares whole levels here, which would make a double chest's light jump while the light moves. */
@Mixin(BrightnessCombiner.class)
public abstract class BrightnessCombinerMixin {
    @ModifyReturnValue(method = "acceptDouble(Lnet/minecraft/world/level/block/entity/BlockEntity;Lnet/minecraft/world/level/block/entity/BlockEntity;)Lit/unimi/dsi/fastutil/ints/Int2IntFunction;", at = @At("RETURN"))
    private Int2IntFunction profets_backpack$smooth(Int2IntFunction original, BlockEntity one, BlockEntity other) {
        return light -> {
            int a = LevelRenderer.getLightColor(one.getLevel(), one.getBlockPos()), b = LevelRenderer.getLightColor(other.getLevel(), other.getBlockPos());
            return Math.max(a & 0xFFFF, b & 0xFFFF) | Math.max(a & 0xFFFF0000, b & 0xFFFF0000);
        };
    }
}
