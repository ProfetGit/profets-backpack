package io.github.profetgit.profetsbackpack.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.profetgit.profetsbackpack.bag.BagBlock;
import io.github.profetgit.profetsbackpack.bag.Carry;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A click no block and no other mod wanted may set the worn bag down. */
@Mixin(ServerPlayerGameMode.class)
public abstract class ServerPlayerGameModeMixin {
    @ModifyReturnValue(method = "useItemOn", at = @At("RETURN"))
    private InteractionResult profets_backpack$setDown(InteractionResult result, ServerPlayer player, Level level, ItemStack stack, InteractionHand hand, BlockHitResult hit) {
        return result == InteractionResult.PASS && Carry.setDown(player, hand, hit) ? InteractionResult.SUCCESS_SERVER : result;
    }

    @ModifyExpressionValue(method = "useItemOn", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;isSecondaryUseActive()Z"))
    private boolean profets_backpack$reachBag(boolean sneaking, ServerPlayer player, Level level, ItemStack stack, InteractionHand hand, BlockHitResult hit) {
        return sneaking && !BagBlock.takesClick(player, hand, hit);
    }
}
