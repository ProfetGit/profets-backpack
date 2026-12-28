package io.github.profetgit.profetsbackpack.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.github.profetgit.profetsbackpack.bag.BagBlock;
import io.github.profetgit.profetsbackpack.client.ProfetsBackpackClient;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The client's half of the sneaking click on a set-down bag; see {@link BagBlock#takesClick}. */
@Mixin(MultiPlayerGameMode.class)
public abstract class MultiPlayerGameModeMixin {
    @ModifyExpressionValue(method = "performUseItemOn", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;isSecondaryUseActive()Z"))
    private boolean profets_backpack$reachBag(boolean sneaking, LocalPlayer player, InteractionHand hand, BlockHitResult hit) {
        if (!sneaking || !BagBlock.takesClick(player, hand, hit)) return sneaking;
        ProfetsBackpackClient.useSpent = true;
        return false;
    }
}
