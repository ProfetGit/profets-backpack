package io.github.profetgit.profetsbackpack.bag;

import io.github.profetgit.profetsbackpack.ProfetsBackpack;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;

/**
 * Moving a bag between hand, back, ground and world. Server only. Each move takes the stack from one place and puts the
 * same stack in the next in one go, after closing anyone's view of it, so it is never in two places.
 */
public final class Carry {
    private Carry() {}

    public static void register() {
        PayloadTypeRegistry.serverboundPlay().register(BagKeyPayload.TYPE, BagKeyPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(BagKeyPayload.TYPE, (payload, context) ->
            context.server().execute(() -> key(context.player(), payload.setDown())));

        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (!(entity instanceof ServerPlayer player) || Bags.worn(player).isEmpty()) return;
            ServerLevel level = player.level();
            // kept: keepInventory, and the void, where a dropped bag would be gone for good
            if (level.getGameRules().get(GameRules.KEEP_INVENTORY) || source.is(DamageTypes.FELL_OUT_OF_WORLD)
                || player.getY() < level.getMinY()) return;
            close(level, Bags.worn(player));
            ItemStack stack = player.removeAttached(Bags.BACK);
            ItemEntity item = new ItemEntity(level, player.getX(), player.getY() + 0.5, player.getZ(), stack);
            item.setDefaultPickUpDelay();
            level.addFreshEntity(item);
        });
        ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
            if (entity instanceof ItemEntity item && item.getItem().is(Bags.ITEM)) {
                item.setUnlimitedLifetime();
                item.setPermanentlyInvulnerable(true);
            }
        });
    }

    static void say(Player player, String key) {
        if (player instanceof ServerPlayer server) {
            server.sendOverlayMessage(Component.translatable("message." + ProfetsBackpack.ID + "." + key));
        }
    }

    private static void sound(ServerLevel level, BlockPos pos, float pitch) {
        level.playSound(null, pos, SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.PLAYERS, 1.0F, pitch);
    }

    static void wear(Player player, ItemStack hand) {
        if (!Bags.worn(player).isEmpty() || hand.isEmpty()) return;
        close((ServerLevel) player.level(), hand);
        // split empties the hand even in creative, so there is never a second bag
        player.setAttached(Bags.BACK, hand.split(1));
        sound((ServerLevel) player.level(), player.blockPosition(), 1.0F);
    }

    /** Stands {@code from} (a hand stack or the worn one) at {@code pos}; false leaves it where it was. */
    static boolean place(Player player, BlockPos pos, ItemStack from) {
        ServerLevel level = (ServerLevel) player.level();
        Direction facing = player.getDirection().getOpposite();
        BlockState state = Bags.BLOCK.defaultBlockState().setValue(BagBlock.FACING, facing);
        if (!level.getBlockState(pos).canBeReplaced() || !level.getBlockState(pos).getFluidState().isEmpty()
            || !state.canSurvive(level, pos) || !level.mayInteract(player, pos)
            || !player.mayUseItemAt(pos, Direction.UP, from)
            || !level.isUnobstructed(state, pos, net.minecraft.world.phys.shapes.CollisionContext.empty())) return false;
        close(level, from);
        if (!level.setBlockAndUpdate(pos, state) || !(level.getBlockEntity(pos) instanceof BagBlockEntity bag)) return false;
        bag.put(from.split(1), level.getGameTime());
        level.playSound(null, pos, SoundEvents.WOOL.placeSound().orElseThrow().value(), SoundSource.BLOCKS, 1.0F, 0.7F);
        sound(level, pos, 0.8F);
        return true;
    }

    static void pickUp(ServerPlayer player, BagBlockEntity bag) {
        if (!player.mayBuild() || bag.bag().isEmpty()) return;
        if (!Bags.worn(player).isEmpty()) {
            say(player, "back_full");
            return;
        }
        ServerLevel level = player.level();
        BlockPos pos = bag.getBlockPos();
        if (!level.mayInteract(player, pos)) return;
        close(level, bag.bag());
        player.setAttached(Bags.BACK, bag.take());
        level.removeBlock(pos, false);
        sound(level, pos, 1.0F);
    }

    static void openPlaced(ServerPlayer player, BagBlockEntity bag) {
        if (bag.bag().isEmpty()) return;
        BagContainer contents = bag.contents();
        player.openMenu(new SimpleMenuProvider((id, inventory, p) -> new BagMenu(id, inventory, contents),
            bag.bag().getHoverName()));
    }

    /** The open key, or sneak + open key to set the bag down. */
    private static void key(ServerPlayer player, boolean setDown) {
        ItemStack worn = Bags.worn(player);
        if (worn.isEmpty() || !player.isAlive() || player.isSpectator()) return;
        if (!setDown) {
            BagContainer contents = new BagContainer(worn, p -> p == player && p.isAlive() && Bags.worn(p) == worn, () -> {});
            player.openMenu(new SimpleMenuProvider((id, inventory, p) -> new BagMenu(id, inventory, contents), worn.getHoverName()));
            return;
        }
        if (!player.mayBuild()) return;
        BlockPos front = player.blockPosition().relative(player.getDirection());
        for (BlockPos pos : new BlockPos[] {front, front.above(), front.below()}) {
            if (place(player, pos, worn)) {
                player.removeAttached(Bags.BACK);
                return;
            }
        }
        say(player, "no_room");
    }

    private static void close(ServerLevel level, ItemStack bag) {
        for (ServerPlayer player : level.getServer().getPlayerList().getPlayers()) {
            if (player.containerMenu instanceof BagMenu menu && menu.bag() == bag) player.closeContainer();
        }
    }
}
