package io.github.profetgit.profetsbackpack.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.profetgit.profetsbackpack.bag.Bags;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.ParrotOnShoulderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** With a bag on, the parrots sit on its roll (drawn by the bag's layer) instead of the shoulders. */
@Mixin(ParrotOnShoulderLayer.class)
abstract class ParrotOnShoulderLayerMixin {
    @Inject(method = "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/AvatarRenderState;FF)V",
        at = @At("HEAD"), cancellable = true)
    private void profets_backpack$onTheBag(PoseStack pose, SubmitNodeCollector out, int light, AvatarRenderState state, float yRot, float xRot, CallbackInfo info) {
        if (Minecraft.getInstance().level != null && Minecraft.getInstance().level.getEntity(state.id) instanceof Player player
            && Bags.isBag(Bags.worn(player))) info.cancel();
    }
}
