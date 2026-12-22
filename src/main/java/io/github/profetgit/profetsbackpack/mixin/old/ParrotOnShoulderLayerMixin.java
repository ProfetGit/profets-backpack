package io.github.profetgit.profetsbackpack.mixin.old;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.profetgit.profetsbackpack.bag.Bags;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.ParrotOnShoulderLayer;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** With a bag on, the parrots sit on its roll (drawn by the bag's layer) instead of the shoulders. */
@Mixin(ParrotOnShoulderLayer.class)
abstract class ParrotOnShoulderLayerMixin {
    @Inject(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/player/Player;FFFFFF)V",
        at = @At("HEAD"), cancellable = true)
    private void profets_backpack$onTheBag(PoseStack pose, MultiBufferSource buffers, int light, Player player, float a, float b, float c, float d, float e, float f, CallbackInfo info) {
        if (Bags.isBag(Bags.worn(player))) info.cancel();
    }
}
