package io.github.profetgit.profetsbackpack.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.PoseStack;
import io.github.profetgit.profetsbackpack.client.DrawGuard;
import io.github.profetgit.profetsbackpack.client.moves.FirstPerson;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState.HandRenderSelection;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import org.spongepowered.asm.mixin.Mixin;

/** While a bag moves, the game's hands (and whatever else draws them) make way for ours. */
@Mixin(value = FirstPersonHandsAndItemsRenderer.class, priority = 500)
abstract class MoveHandsMixin {
    @WrapMethod(method = "submitHandsWithItems")
    private void profets_backpack$moveHands(float partial, PoseStack pose, SubmitNodeCollector out, PlayerRenderState player,
                                            FirstPersonHandsAndItemsRenderState state, Operation<Void> original) {
        float sink = FirstPerson.sink();
        var shown = state.handRenderSelection;
        boolean ours = FirstPerson.ours(player, state);
        if (sink < 1 && !(ours && !shown.renderOffHand)) {
            if (ours) state.handRenderSelection = HandRenderSelection.RENDER_OFF_HAND_ONLY;
            pose.pushPose();
            pose.translate(0.0F, -0.85F * sink, 0.0F);
            original.call(partial, pose, out, player, state);
            pose.popPose();
            state.handRenderSelection = shown;
        }
        DrawGuard.draw(pose, "the bag in your hands", () -> FirstPerson.draw(pose, out, player, state, partial));
    }
}
