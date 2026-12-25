package io.github.profetgit.profetsbackpack.mixin;

import io.github.profetgit.profetsbackpack.bag.WornLight;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 26.3 only: when you land, the server sends the real blocks where you were a moment before, often over the light block it shows you. */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class SupportBlocksMixin {
    @Shadow public ServerPlayer player;

    @Inject(method = "forceSendPlayerSupportBlocks", at = @At(value = "INVOKE", target = "Ljava/util/stream/Stream;forEach(Ljava/util/function/Consumer;)V", shift = At.Shift.AFTER))
    private void profets_backpack$light(CallbackInfo ci) {
        WornLight.resend(player);
    }
}
