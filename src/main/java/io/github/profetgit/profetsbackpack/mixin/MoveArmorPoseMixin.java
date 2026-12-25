package io.github.profetgit.profetsbackpack.mixin;

import io.github.profetgit.profetsbackpack.client.moves.ThirdPerson;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** What a player wears moves with them during a bag move. The player's own model is {@link MovePoseMixin}'s. */
@Mixin(value = HumanoidModel.class, priority = 1500)
abstract class MoveArmorPoseMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V", at = @At("TAIL"))
    private void profets_backpack$move(HumanoidRenderState state, CallbackInfo info) {
        HumanoidModel<?> model = (HumanoidModel<?>) (Object) this;
        if (!(model instanceof PlayerModel)) ThirdPerson.pose(model, state);
    }
}
