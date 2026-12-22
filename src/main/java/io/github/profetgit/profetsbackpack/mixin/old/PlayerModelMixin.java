package io.github.profetgit.profetsbackpack.mixin.old;

import io.github.profetgit.profetsbackpack.bag.Bedroll;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Under the bedroll's cover only the head is drawn: arms and sleeves would stick through it. */
@Mixin(PlayerModel.class)
abstract class PlayerModelMixin<T extends LivingEntity> extends HumanoidModel<T> {
    @Shadow @Final public ModelPart leftSleeve;
    @Shadow @Final public ModelPart rightSleeve;
    @Shadow @Final public ModelPart leftPants;
    @Shadow @Final public ModelPart rightPants;
    @Shadow @Final public ModelPart jacket;

    private PlayerModelMixin(ModelPart root) {
        super(root);
    }

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void profets_backpack$headOnly(T entity, float walkPos, float walkSpeed, float age, float yaw, float pitch, CallbackInfo info) {
        BlockPos bed = entity.getSleepingPos().orElse(null);
        if (bed == null || Bedroll.under(entity.level(), bed) == null) return;
        body.visible = leftArm.visible = rightArm.visible = leftLeg.visible = rightLeg.visible = false;
        jacket.visible = leftSleeve.visible = rightSleeve.visible = leftPants.visible = rightPants.visible = false;
    }
}
