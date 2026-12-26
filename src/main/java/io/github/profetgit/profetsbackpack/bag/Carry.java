package io.github.profetgit.profetsbackpack.bag;

import io.github.profetgit.profetsbackpack.Config;
import io.github.profetgit.profetsbackpack.ProfetsBackpack;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import io.github.profetgit.profetsbackpack.platform.Platform;
import net.minecraft.network.chat.Component;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.damagesource.DamageSource;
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
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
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

    /** A player died: the bag drops with everything else, unless it is kept. */
    public static void died(ServerPlayer player, DamageSource source) {
        if (Bags.worn(player).isEmpty()) return;
        ServerLevel level = player.level();
        // kept: keepInventory, and the void, where a dropped bag would be gone for good
        if (level.getGameRules().get(GameRules.KEEP_INVENTORY) || source.is(DamageTypes.FELL_OUT_OF_WORLD)
            || player.getY() < level.getMinY()) return;
        close(level, Bags.worn(player));
        ItemStack stack = Bags.takeOff(player);
        ItemEntity item = new ItemEntity(level, player.getX(), player.getY() + 0.5, player.getZ(), stack);
        item.setDefaultPickUpDelay();
        level.addFreshEntity(item);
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
        ItemStack bag = Platform.get().back().get(stand);
        Bags.put(stand, ItemStack.EMPTY);
        if (!bag.isEmpty()) Block.popResource(level, stand.blockPosition().above(), bag);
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
        boolean worn = from == Bags.worn(player);
        if (!level.setBlockAndUpdate(pos, state) || !(level.getBlockEntity(pos) instanceof BagBlockEntity bag)) return false;
        bag.put(from.split(1), level.getGameTime());
        bag.setOwner(player.getUUID());
        if (worn) {
            Moves.show(player, pos, facing.toYRot(), bag.bag(), false);
        } else {
            level.playSound(null, pos, SoundEvents.WOOL.placeSound().orElseThrow().value(), SoundSource.BLOCKS, 1.0F, 0.7F);
            sound(level, pos, 0.8F);
        }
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

    /** Players who set a bag down and have not let go of sneak since. */
    private static final java.util.Set<java.util.UUID> SAME_SNEAK = new java.util.HashSet<>();

    static void tick(net.minecraft.server.MinecraftServer server) {
        SAME_SNEAK.removeIf(id -> {
            ServerPlayer player = server.getPlayerList().getPlayer(id);
            return player == null || !player.isShiftKeyDown();
        });
        for (ServerPlayer player : server.getPlayerList().getPlayers()) dropExtras(player);
    }

    static void left(ServerPlayer player) {
        SAME_SNEAK.remove(player.getUUID());
        TOLD.remove(player.getUUID());
    }

    /** Whether the server's one-backpack rule holds this player: creative and spectators are free of it. */
    private static boolean limited(ServerPlayer player) {
        return Config.oneBackpack() && !player.hasInfiniteMaterials() && !player.isSpectator();
    }

    /** Whether the player may not take another bag: one is on the back, in the inventory or on the cursor already. */
    public static boolean oneTooMany(ServerPlayer player) {
        if (!limited(player)) return false;
        if (!Bags.worn(player).isEmpty() || Bags.isBag(player.containerMenu.getCarried())) return true;
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) if (Bags.isBag(inventory.getItem(i))) return true;
        return false;
    }

    /** When each player last ran into the one-backpack rule. */
    private static final java.util.Map<java.util.UUID, Integer> TOLD = new java.util.HashMap<>();

    /** Says why a bag stays where it is, once for as long as they keep touching it. */
    public static void tellOne(ServerPlayer player) {
        int now = player.level().getServer().getTickCount();
        Integer last = TOLD.put(player.getUUID(), now);
        if (last == null || now - last < 0 || now - last > 40) say(player, "one_backpack");
    }

    /**
     * However a second bag got in (a chest, a command, a craft), it lands at the player's feet. The worn one stays, else
     * the first in the inventory.
     */
    private static void dropExtras(ServerPlayer player) {
        if (!limited(player) || !player.isAlive()) return;
        ServerLevel level = player.level();
        // under the world a dropped bag would be gone for good
        if (player.getY() < level.getMinY()) return;
        boolean kept = !Bags.worn(player).isEmpty(), dropped = false;
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (!Bags.isBag(stack)) continue;
            if (kept && drop(player, stack)) {
                inventory.setItem(i, ItemStack.EMPTY);
                dropped = true;
            }
            kept = true;
        }
        ItemStack cursor = player.containerMenu.getCarried();
        if (kept && Bags.isBag(cursor) && drop(player, cursor)) {
            player.containerMenu.setCarried(ItemStack.EMPTY);
            dropped = true;
        }
        if (!dropped) return;
        player.containerMenu.broadcastChanges();
        tellOne(player);
    }

    /** Puts the stack itself into the world; on true the caller empties the place it came from. */
    private static boolean drop(ServerPlayer player, ItemStack bag) {
        ServerLevel level = player.level();
        close(level, bag);
        ItemEntity item = new ItemEntity(level, player.getX(), player.getY() + 0.25, player.getZ(), bag);
        item.setDeltaMovement(Vec3.ZERO);
        item.setDefaultPickUpDelay();
        return level.addFreshEntity(item);
    }

    /** A sneaking click on a placed bag: it takes the bag back, but in the sneak that set it down it opens it. */
    static void sneakClick(ServerPlayer player, BagBlockEntity bag) {
        if (!SAME_SNEAK.contains(player.getUUID())) pickUp(player, bag);
        else if (!stillHeld(player)) openPlaced(player, bag);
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
        SAME_SNEAK.add(player.getUUID());
        return true;
    }

    private static boolean allowed(ServerPlayer player, BagBlockEntity bag) {
        if (bag.mayUse(player)) return true;
        say(player, "not_yours");
        return false;
    }

    static void pickUp(ServerPlayer player, BagBlockEntity bag) {
        if (stillHeld(player) || !player.mayBuild() || bag.bag().isEmpty() || !allowed(player, bag)) return;
        if (oneTooMany(player)) {
            tellOne(player);
            return;
        }
        if (!Bags.worn(player).isEmpty()) {
            say(player, "back_full");
            return;
        }
        ServerLevel level = player.level();
        BlockPos pos = bag.getBlockPos();
        if (!level.mayInteract(player, pos)) return;
        close(level, bag.bag());
        Moves.show(player, pos, bag.getBlockState().getValue(BagBlock.FACING).toYRot(), bag.bag(), true);
        Bags.wear(player, bag.take());
        level.removeBlock(pos, false);
    }

    /** The menu for one bag: its tier goes to the client, which builds the empty screen and is filled by slot updates. */
    private static void open(ServerPlayer player, Tier tier, Component title, BagContainer contents, HookContainer lantern, HookContainer tool, GadgetContainer gadgets) {
        Platform.get().openMenu(player, new SimpleMenuProvider((id, inventory, p) -> new BagMenu(id, inventory, tier, contents, lantern, tool, gadgets, contents.bag()), title),
            BagMenu.opening(tier, contents.getContainerSize() / 9));
    }

    static void openPlaced(ServerPlayer player, BagBlockEntity bag) {
        if (bag.bag().isEmpty() || !allowed(player, bag)) return;
        open(player, bag.tier(), bag.bag().getHoverName(), bag.contents(), bag.lanternSlot(), bag.toolSlot(), bag.gadgetSlots());
    }

    private static void openWorn(ServerPlayer player, ItemStack worn) {
        Tier tier = ((BagItem) worn.getItem()).tier();
        BagContainer contents = new BagContainer(tier, worn, p -> p == player && p.isAlive() && Bags.worn(p) == worn, () -> Bags.resync(player, worn));
        HookContainer lantern = HookContainer.lantern(worn, () -> Bags.resync(player, worn));
        HookContainer tool = HookContainer.tool(worn, () -> Bags.resync(player, worn));
        GadgetContainer gadgets = new GadgetContainer(tier.gadgetSlots, worn, () -> Bags.resync(player, worn));
        open(player, tier, worn.getHoverName(), contents, lantern, tool, gadgets);
    }

    /** The open key or a right-click on the back slot, or sneak + open key to set the bag down. */
    static void key(ServerPlayer player, boolean setDown) {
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
                SAME_SNEAK.add(player.getUUID());
                return;
            }
        }
        say(player, "no_room");
    }

    /** The held tool and the strapped one change places; an empty hand takes the tool, an empty strap takes what is held. */
    static void swapTool(ServerPlayer player) {
        ItemStack worn = Bags.worn(player), held = player.getMainHandItem(), strapped = Bags.tool(worn);
        if (worn.isEmpty() || !player.isAlive() || player.isSpectator() || player.containerMenu != player.inventoryMenu) return;
        if (held.isEmpty() && strapped.isEmpty()) return;
        if (!held.isEmpty() && (!Bags.isTool(held) || held.getCount() > 1)) {
            say(player, "not_a_tool");
            return;
        }
        Refill.moved(player);
        if (held.isEmpty()) Bags.TOOL.remove(worn);
        else Bags.TOOL.set(worn, List.of(held));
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
