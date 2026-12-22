package io.github.profetgit.profetsbackpack.mixin;

import io.github.profetgit.profetsbackpack.client.StandBagLayer;
import net.minecraft.client.model.object.armorstand.ArmorStandArmorModel;
import net.minecraft.client.renderer.entity.ArmorStandRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.ArmorStandRenderState;
import net.minecraft.world.entity.decoration.ArmorStand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Armour stands are drawn with the bag on their back. */
@Mixin(ArmorStandRenderer.class)
abstract class ArmorStandRendererLayerMixin extends LivingEntityRenderer<ArmorStand, ArmorStandRenderState, ArmorStandArmorModel> {
    private ArmorStandRendererLayerMixin(EntityRendererProvider.Context context, ArmorStandArmorModel model, float shadow) {
        super(context, model, shadow);
    }

    @Inject(method = "<init>", at = @At("TAIL"))
    private void profets_backpack$bagLayer(EntityRendererProvider.Context context, CallbackInfo info) {
        addLayer(new StandBagLayer(this));
    }
}
