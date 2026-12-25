package io.github.profetgit.profetsbackpack.mixin.iris;

import com.llamalad7.mixinextras.sugar.Local;
import io.github.profetgit.profetsbackpack.client.light.LanternLight;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Sodium 0.5 reads a block's light level itself, past the game's lookup we add ours to. Snappy Blocks shades its copy of the
 * mined block with this, so the copy was black. Newer Sodium and Embeddium ask the game. Chunk meshes don't count ({@code sees}).
 */
@Pseudo
@Mixin(targets = "me.jellysquid.mods.sodium.client.model.light.data.LightDataAccess", remap = false)
public abstract class SodiumCopyMixin {
    @Shadow(remap = false)
    protected BlockAndTintGetter world;

    @ModifyArg(method = "compute(III)I", at = @At(value = "INVOKE", target = "Lme/jellysquid/mods/sodium/client/model/light/data/LightDataAccess;packBL(I)I"),
        require = 0, remap = false)
    private int profets_backpack$light(int level, @Local(ordinal = 0, argsOnly = true) int x, @Local(ordinal = 1, argsOnly = true) int y,
        @Local(ordinal = 2, argsOnly = true) int z) {
        if (!LanternLight.sees(world)) return level;
        BlockPos pos = new BlockPos(x, y, z);
        return Math.max(level, Math.min(15, (LanternLight.light(world.getBlockState(pos), pos, level << 4) & 0xFF) + 8 >> 4));
    }
}
