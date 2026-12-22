package io.github.profetgit.profetsbackpack.mixin.light;

import io.github.profetgit.profetsbackpack.client.light.LightMap;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A block that starts or stops being in the way of your light is seen in the next frame, not at the next recheck. */
@Mixin(ClientLevel.class)
public abstract class ClientLevelMixin {
    @Inject(method = "setBlocksDirty", at = @At("HEAD"))
    private void profets_backpack$changed(BlockPos pos, BlockState before, BlockState after, CallbackInfo ci) {
        LightMap.changed(pos, before, after);
    }
}
