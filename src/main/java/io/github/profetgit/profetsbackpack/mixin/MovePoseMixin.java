package io.github.profetgit.profetsbackpack.mixin;

import io.github.profetgit.profetsbackpack.client.moves.ThirdPerson;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A player in the middle of a bag move: posed last, over whatever else animates them. */
@Mixin(value = PlayerModel.class, priority = 1500)
abstract class MovePoseMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V", at = @At("TAIL"))
    private void profets_backpack$move(AvatarRenderState state, CallbackInfo info) {
        ThirdPerson.pose((HumanoidModel<?>) (Object) this, state);
    }
}
