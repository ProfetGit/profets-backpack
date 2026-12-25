package io.github.profetgit.profetsbackpack.mixin.old.light;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.profetgit.profetsbackpack.client.light.LanternLight;
import io.github.profetgit.profetsbackpack.client.light.OldLight;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Puts this frame's lights in place before anything is drawn, and lights what asks for the light of a block every frame.
 * Before 900, and changing the value: Sodium Dynamic Lights ends getLightColor early with its own light, which skips
 * whatever comes after it. This way it starts from ours, and the brighter light wins.
 */
@Mixin(value = LevelRenderer.class, priority = 800)
public abstract class LevelRendererMixin {
    @Inject(method = "renderLevel", at = @At("HEAD"))
    private void profets_backpack$place(CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();
        LanternLight.place(mc);
        OldLight.upload(mc.gameRenderer.getMainCamera().getPosition());
    }

    /** Chunk meshes ask with a copy of the level and must not see the lights; the terrain shader adds them there. */
    @ModifyReturnValue(method = "getLightColor(Lnet/minecraft/world/level/BlockAndTintGetter;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;)I", at = @At("RETURN"))
    private static int profets_backpack$light(int coords, BlockAndTintGetter level, BlockState state, BlockPos pos) {
        return LanternLight.sees(level) ? LanternLight.light(state, pos, coords) : coords;
    }
}
