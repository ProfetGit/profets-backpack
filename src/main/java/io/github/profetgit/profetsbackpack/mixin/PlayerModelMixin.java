package io.github.profetgit.profetsbackpack.mixin;

import io.github.profetgit.profetsbackpack.client.BedrollDraw;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Under the bedroll's cover only the head is drawn: animation mods and 3D skins would push arms and sleeves through it. */
@Mixin(PlayerModel.class)
abstract class PlayerModelMixin extends HumanoidModel<AvatarRenderState> {
    private PlayerModelMixin(ModelPart root) {
        super(root);
    }

    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V", at = @At("TAIL"))
    private void profets_backpack$headOnly(AvatarRenderState state, CallbackInfo info) {
        if (state.getDataOrDefault(BedrollDraw.COVERED, false)) {
            body.visible = leftArm.visible = rightArm.visible = leftLeg.visible = rightLeg.visible = false;
        }
    }
}
