package io.github.profetgit.profetsbackpack.mixin;

import io.github.profetgit.profetsbackpack.bag.Bedroll;
import io.github.profetgit.profetsbackpack.client.DrawnState;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Avatar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Notes who lies under a bedroll's cover, and leaves the skin's outer layer there out. */
@Mixin(AvatarRenderer.class)
abstract class AvatarRendererMixin {
    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V", at = @At("TAIL"))
    private void profets_backpack$covered(Avatar entity, AvatarRenderState state, float partial, CallbackInfo info) {
        io.github.profetgit.profetsbackpack.client.moves.ThirdPerson.extract(entity, state, partial);
        BlockPos bed = entity.getSleepingPos().orElse(null);
        boolean covered = bed != null && Bedroll.under(entity.level(), bed) != null;
        ((DrawnState) state).profets_backpack$covered(covered);
        if (covered) state.showJacket = state.showLeftPants = state.showRightPants = state.showLeftSleeve = state.showRightSleeve = false;
    }
}
