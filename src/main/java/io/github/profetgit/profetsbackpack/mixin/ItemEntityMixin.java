package io.github.profetgit.profetsbackpack.mixin;

import io.github.profetgit.profetsbackpack.bag.Bags;
import io.github.profetgit.profetsbackpack.bag.Carry;
import io.github.profetgit.profetsbackpack.bag.Magnet;
import io.github.profetgit.profetsbackpack.bag.Surplus;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Touching an item: what the void gadget is set to is gone once you carry a full stack; what the inventory has no room for goes into the worn bag. */
@Mixin(ItemEntity.class)
abstract class ItemEntityMixin {
    @Shadow
    private int pickupDelay;
    @Shadow
    private UUID target;

    @Inject(method = "playerTouch", at = @At("HEAD"), cancellable = true)
    private void profets_backpack$void(Player player, CallbackInfo info) {
        ItemEntity item = (ItemEntity) (Object) this;
        if (!(player instanceof ServerPlayer server) || pickupDelay != 0 || target != null && !target.equals(player.getUUID())
            || !item.isAlive() || !Surplus.eats(server, item.getItem())) return;
        player.take(item, item.getItem().getCount());
        item.discard();
        info.cancel();
    }

    /** With the one-backpack rule, a second bag stays lying. */
    @Inject(method = "playerTouch", at = @At("HEAD"), cancellable = true)
    private void profets_backpack$oneBackpack(Player player, CallbackInfo info) {
        ItemEntity item = (ItemEntity) (Object) this;
        if (!(player instanceof ServerPlayer server) || !Bags.isBag(item.getItem()) || !Carry.oneTooMany(server)) return;
        if (pickupDelay == 0 && item.isAlive()) Carry.tellOne(server);
        info.cancel();
    }

    /** After the game's own pickup, so the inventory always fills first. */
    @Inject(method = "playerTouch", at = @At("TAIL"))
    private void profets_backpack$overflow(Player player, CallbackInfo info) {
        ItemEntity item = (ItemEntity) (Object) this;
        if (player instanceof ServerPlayer server && pickupDelay == 0 && (target == null || target.equals(player.getUUID())) && item.isAlive()) {
            Magnet.overflow(server, item);
        }
    }
}
