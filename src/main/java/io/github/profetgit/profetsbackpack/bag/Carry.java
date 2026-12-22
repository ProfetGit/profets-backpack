package io.github.profetgit.profetsbackpack.bag;

import io.github.profetgit.profetsbackpack.Config;
import io.github.profetgit.profetsbackpack.ProfetsBackpack;
import java.util.List;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.Vec3;

/**
 * Moving a bag between hand, back, ground and world. Server only. Each move takes the stack from one place and puts the
 * same stack in the next in one go, after closing anyone's view of it, so it is never in two places.
 */
public final class Carry {
    private Carry() {}

    public static void register() {
        PayloadTypeRegistry.serverboundPlay().register(BagKeyPayload.TYPE, BagKeyPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(MagnetPayload.TYPE, MagnetPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(LightModePayload.TYPE, LightModePayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(FilterPayload.TYPE, FilterPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(SwapToolPayload.TYPE, SwapToolPayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(SettingsPayload.TYPE, SettingsPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(FilterPayload.TYPE, (payload, context) ->
            context.server().execute(() -> {
                if (context.player().containerMenu instanceof BagMenu menu) menu.setFilter(payload.magnet(), payload.index());
            }));
        ServerPlayNetworking.registerGlobalReceiver(SwapToolPayload.TYPE, (payload, context) ->
            context.server().execute(() -> swapTool(context.player())));
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            if (ServerPlayNetworking.canSend(handler.player, SettingsPayload.TYPE)) sender.sendPacket(new SettingsPayload(Config.shared()));
            // Trinkets came later: the bag moves over to its slot
            ItemStack own = handler.player.getAttached(Bags.BACK);
            if (own != null && !own.isEmpty() && Bags.slotElsewhere(handler.player)) Bags.wear(handler.player, handler.player.removeAttached(Bags.BACK));
        });
        ServerPlayNetworking.registerGlobalReceiver(LightModePayload.TYPE, (payload, context) ->
            context.server().execute(() -> WornLight.mode(context.player(), payload.blocks())));
        ServerPlayNetworking.registerGlobalReceiver(MagnetPayload.TYPE, (payload, context) ->
            context.server().execute(() -> {
                if (context.player().containerMenu instanceof BagMenu menu) menu.toggleMagnet();
            }));
        ServerPlayNetworking.registerGlobalReceiver(BagKeyPayload.TYPE, (payload, context) ->
            context.server().execute(() -> key(context.player(), payload.setDown())));

        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (!(entity instanceof ServerPlayer player) || Bags.worn(player).isEmpty()) return;
            ServerLevel level = player.level();
            // kept: keepInventory, and the void, where a dropped bag would be gone for good
            if (level.getGameRules().get(GameRules.KEEP_INVENTORY) || source.is(DamageTypes.FELL_OUT_OF_WORLD)
                || player.getY() < level.getMinY()) return;
            close(level, Bags.worn(player));
            ItemStack stack = Bags.takeOff(player);
            ItemEntity item = new ItemEntity(level, player.getX(), player.getY() + 0.5, player.getZ(), stack);
            item.setDefaultPickUpDelay();
            level.addFreshEntity(item);
        });
        WornLight.register();
        Magnet.register();
        Refill.register();
        Snack.register();
        ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
            if (entity instanceof ItemEntity item && Bags.isBag(item.getItem())) {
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

    static void sound(ServerLevel level, BlockPos pos, float pitch) {
        level.playSound(null, pos, SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.PLAYERS, 1.0F, pitch);
    }

    static void wear(Player player, ItemStack hand) {
        if (!Bags.worn(player).isEmpty() || hand.isEmpty()) return;
        close((ServerLevel) player.level(), hand);
        // split empties the hand even in creative, so there is never a second bag
        Bags.wear(player, hand.split(1));
        sound((ServerLevel) player.level(), player.blockPosition(), 1.0F);
    }

    /**
     * A click on an armour stand: a held bag changes places with the stand's, an empty hand takes the bag from behind or
     * where no armour was clicked, and a sneaking empty hand moves it between the stand and your own back.
     */
    public static boolean stand(ServerPlayer player, ArmorStand stand, InteractionHand hand, Vec3 at, boolean armour) {
        ItemStack held = player.getItemInHand(hand), there = Bags.worn(stand);
        ServerLevel level = player.level();
        if (Bags.isBag(held)) {
            close(level, held);
            // the stack itself moves, never a copy, also in creative
            player.setItemInHand(hand, there);
            back(stand, held);
        } else if (!held.isEmpty()) {
            return false;
        } else if (player.isShiftKeyDown()) {
            ItemStack mine = Bags.worn(player);
            if (mine.isEmpty() && there.isEmpty()) return false;
            close(level, mine);
            back(stand, mine);
            back(player, there);
        } else {
            double yaw = Math.toRadians(stand.getYRot());
            boolean behind = at.x * Math.sin(yaw) - at.z * Math.cos(yaw) > 0.1;
            if (there.isEmpty() || armour && !behind) return false;
            back(stand, ItemStack.EMPTY);
            player.setItemInHand(hand, there);
        }
        sound(level, stand.blockPosition(), 1.0F);
        return true;
    }

    private static void back(LivingEntity wearer, ItemStack bag) {
        Bags.takeOff(wearer);
        if (!bag.isEmpty()) Bags.wear(wearer, bag);
    }

    /** A stand that goes, however it goes, leaves its bag. */
    public static void dropFrom(ServerLevel level, ArmorStand stand) {
        ItemStack bag = stand.removeAttached(Bags.BACK);
        if (bag != null && !bag.isEmpty()) Block.popResource(level, stand.blockPosition().above(), bag);
    }

    /** Stands {@code from} (a hand stack or the worn one) at {@code pos}; false leaves it where it was. */
    static boolean place(Player player, BlockPos pos, ItemStack from) {
        ServerLevel level = (ServerLevel) player.level();
        Direction facing = player.getDirection().getOpposite();
        BlockState state = ((BagItem) from.getItem()).block().defaultBlockState().setValue(BagBlock.FACING, facing);
        if (!level.getBlockState(pos).canBeReplaced() || !level.getBlockState(pos).getFluidState().isEmpty()
            || !state.canSurvive(level, pos) || !level.mayInteract(player, pos)
            || !player.mayUseItemAt(pos, Direction.UP, from)
            || !level.isUnobstructed(state, pos, net.minecraft.world.phys.shapes.CollisionContext.empty())) return false;
        close(level, from);
        if (!level.setBlockAndUpdate(pos, state) || !(level.getBlockEntity(pos) instanceof BagBlockEntity bag)) return false;
        bag.put(from.split(1), level.getGameTime());
        bag.setOwner(player.getUUID());
        level.playSound(null, pos, SoundEvents.WOOL.placeSound().orElseThrow().value(), SoundSource.BLOCKS, 1.0F, 0.7F);
        sound(level, pos, 0.8F);
        return true;
    }

    /** When each player last set a bag down or took it back with sneak and an empty hand. */
    private static final java.util.Map<java.util.UUID, Integer> GESTURES = new java.util.HashMap<>();

    /** Whether the button is still down from the last such click: held, it must not flip the bag up and down. */
    private static boolean stillHeld(ServerPlayer player) {
        int now = player.level().getServer().getTickCount();
        Integer last = GESTURES.put(player.getUUID(), now);
        return last != null && now - last >= 0 && now - last < 7;
    }

    /** Sneak and right-click the top of a block with empty hands: the worn bag stands there. Only when the block itself had no use for the click. */
    public static boolean setDown(ServerPlayer player, InteractionHand hand, net.minecraft.world.phys.BlockHitResult hit) {
        if (!io.github.profetgit.profetsbackpack.Config.sneakSetDown() || hand != InteractionHand.MAIN_HAND || hit.getDirection() != Direction.UP
            || !player.isSecondaryUseActive() || !player.getMainHandItem().isEmpty() || !player.getOffhandItem().isEmpty()
            || !player.mayBuild() || !player.isAlive() || player.isSpectator()) return false;
        ItemStack worn = Bags.worn(player);
        if (worn.isEmpty() || stillHeld(player)) return false;
        var spot = new net.minecraft.world.item.context.BlockPlaceContext(player, hand, worn, hit);
        if (!spot.canPlace() || !place(player, spot.getClickedPos(), worn)) return false;
        Bags.takeOff(player);
        return true;
    }

    private static boolean allowed(ServerPlayer player, BagBlockEntity bag) {
        if (bag.mayUse(player)) return true;
        say(player, "not_yours");
        return false;
    }

    static void pickUp(ServerPlayer player, BagBlockEntity bag) {
        if (stillHeld(player) || !player.mayBuild() || bag.bag().isEmpty() || !allowed(player, bag)) return;
        if (!Bags.worn(player).isEmpty()) {
            say(player, "back_full");
            return;
        }
        ServerLevel level = player.level();
        BlockPos pos = bag.getBlockPos();
        if (!level.mayInteract(player, pos)) return;
        close(level, bag.bag());
        Bags.wear(player, bag.take());
        level.removeBlock(pos, false);
        sound(level, pos, 1.0F);
    }

    /** The menu for one bag: its tier goes to the client, which builds the empty screen and is filled by slot updates. */
    private static ExtendedMenuProvider<Integer> menu(Tier tier, Component title, BagContainer contents, HookContainer lantern, HookContainer tool, GadgetContainer gadgets) {
        return new ExtendedMenuProvider<>() {
            @Override
            public Integer getScreenOpeningData(ServerPlayer player) {
                return BagMenu.opening(tier, contents.getContainerSize() / 9);
            }

            @Override
            public Component getDisplayName() {
                return title;
            }

            @Override
            public net.minecraft.world.inventory.AbstractContainerMenu createMenu(int id, net.minecraft.world.entity.player.Inventory inventory, Player p) {
                return new BagMenu(id, inventory, tier, contents, lantern, tool, gadgets, contents.bag());
            }
        };
    }

    static void openPlaced(ServerPlayer player, BagBlockEntity bag) {
        if (bag.bag().isEmpty() || !allowed(player, bag)) return;
        player.openMenu(menu(bag.tier(), bag.bag().getHoverName(), bag.contents(), bag.lanternSlot(), bag.toolSlot(), bag.gadgetSlots()));
    }

    private static void openWorn(ServerPlayer player, ItemStack worn) {
        Tier tier = ((BagItem) worn.getItem()).tier();
        BagContainer contents = new BagContainer(tier, worn, p -> p == player && p.isAlive() && Bags.worn(p) == worn, () -> Bags.resync(player, worn));
        HookContainer lantern = HookContainer.lantern(worn, () -> Bags.resync(player, worn));
        HookContainer tool = HookContainer.tool(worn, () -> Bags.resync(player, worn));
        GadgetContainer gadgets = new GadgetContainer(tier.gadgetSlots, worn, () -> Bags.resync(player, worn));
        player.openMenu(menu(tier, worn.getHoverName(), contents, lantern, tool, gadgets));
    }

    /** The open key or a right-click on the back slot, or sneak + open key to set the bag down. */
    private static void key(ServerPlayer player, boolean setDown) {
        ItemStack worn = Bags.worn(player);
        if (worn.isEmpty() || !player.isAlive() || player.isSpectator()) return;
        if (!setDown) {
            openWorn(player, worn);
            return;
        }
        if (!player.mayBuild()) return;
        BlockPos front = player.blockPosition().relative(player.getDirection());
        for (BlockPos pos : new BlockPos[] {front, front.above(), front.below()}) {
            if (place(player, pos, worn)) {
                Bags.takeOff(player);
                return;
            }
        }
        say(player, "no_room");
    }

    /** The held tool and the strapped one change places; an empty hand takes the tool, an empty strap takes what is held. */
    private static void swapTool(ServerPlayer player) {
        ItemStack worn = Bags.worn(player), held = player.getMainHandItem(), strapped = Bags.tool(worn);
        if (worn.isEmpty() || !player.isAlive() || player.isSpectator() || player.containerMenu != player.inventoryMenu) return;
        if (held.isEmpty() && strapped.isEmpty()) return;
        if (!held.isEmpty() && (!Bags.isTool(held) || held.getCount() > 1)) {
            say(player, "not_a_tool");
            return;
        }
        Refill.moved(player);
        if (held.isEmpty()) worn.remove(Bags.TOOL);
        else worn.set(Bags.TOOL, ItemContainerContents.fromItems(List.of(held)));
        player.setItemInHand(InteractionHand.MAIN_HAND, strapped);
        Bags.resync(player, worn);
        sound(player.level(), player.blockPosition(), 1.2F);
    }

    static void close(ServerLevel level, ItemStack bag) {
        for (ServerPlayer player : level.getServer().getPlayerList().getPlayers()) {
            if (player.containerMenu instanceof BagMenu menu && menu.bag() == bag) player.closeContainer();
        }
    }
}
