package io.github.profetgit.profetsbackpack.mixin.light;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.profetgit.profetsbackpack.client.light.LanternLight;
import net.minecraft.client.renderer.block.MovingBlockRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.BlockAndLightGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Lights what is drawn anew every frame and asks for the light of a block: chests, signs and the other block entities,
 * particles, rain and snow, paintings, pistons and falling blocks. Chunk meshes ask through their own copy of the level
 * on worker threads and must not see the lights; the terrain shader adds them there.
 * Before 900, and changing the value: Sodium Dynamic Lights ends this method early with its own light, which skips
 * whatever comes after it. This way it starts from ours, and the brighter light wins.
 */
@Mixin(value = LightCoordsUtil.class, priority = 800)
public abstract class LightCoordsUtilMixin {
    @ModifyReturnValue(method = "getLightCoords(Lnet/minecraft/util/LightCoordsUtil$BrightnessGetter;Lnet/minecraft/world/level/BlockAndLightGetter;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;)I", at = @At("RETURN"))
    private static int profets_backpack$light(int coords, LightCoordsUtil.BrightnessGetter getter, BlockAndLightGetter level, BlockState state, BlockPos pos) {
        return LanternLight.sees(level) || level instanceof MovingBlockRenderState ? LanternLight.light(state, pos, coords) : coords;
    }

    /** Vanilla compares whole levels here, which would make a double chest's light jump while the light moves. */
    @ModifyReturnValue(method = "max", at = @At("RETURN"))
    private static int profets_backpack$smoothMax(int original, int one, int other) {
        return LightCoordsUtil.smoothPack(Math.max(LightCoordsUtil.smoothBlock(one), LightCoordsUtil.smoothBlock(other)),
            Math.max(LightCoordsUtil.smoothSky(one), LightCoordsUtil.smoothSky(other)));
    }
}
