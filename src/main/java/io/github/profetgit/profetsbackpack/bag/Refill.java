package io.github.profetgit.profetsbackpack.bag;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/**
 * The refill gadget on a worn bag: when a held hotbar or off-hand stack is used up, the same item comes from the bag.
 * Dropping it, moving it, or having a screen open never counts as using it up.
 */
public final class Refill {
    private static final int HELD = 10;
    private static final int OFFHAND = 9;
    private static final int DROP_TICKS = 2;

    private static final class State {
        final ItemStack[] stacks = new ItemStack[HELD];
        final int[] totals = new int[HELD];
        long lastDrop = -1000;
    }

    private static final Map<UUID, State> STATES = new HashMap<>();

    private Refill() {}

    static void register() {
        ServerTickEvents.END_SERVER_TICK.register(Refill::tick);
        ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
            if (entity instanceof ItemEntity item && item.getOwner() instanceof ServerPlayer player) {
                STATES.computeIfAbsent(player.getUUID(), k -> new State()).lastDrop = level.getServer().getTickCount();
            }
        });
    }

    /** A tool went from the hand to the bag's strap: that is not using it up. */
    static void moved(ServerPlayer player) {
        STATES.computeIfAbsent(player.getUUID(), k -> new State()).lastDrop = player.level().getServer().getTickCount();
    }

    private static void tick(MinecraftServer server) {
        long now = server.getTickCount();
        if (now % 1200 == 0) STATES.keySet().removeIf(id -> server.getPlayerList().getPlayer(id) == null);
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            ItemStack worn = Bags.worn(player);
            if (worn.isEmpty() || !player.isAlive() || player.isSpectator() || !Gadgets.has(worn, Gadgets.REFILL)) {
                STATES.remove(player.getUUID());
                continue;
            }
            State state = STATES.computeIfAbsent(player.getUUID(), k -> new State());
            boolean quiet = player.containerMenu == player.inventoryMenu && now - state.lastDrop > DROP_TICKS;
            for (int i = 0; i < HELD; i++) {
                ItemStack before = state.stacks[i];
                if (quiet && before != null && !before.isEmpty() && held(player, i).isEmpty() && count(player, before) < state.totals[i]) {
                    refill(player, worn, i, before);
                }
                ItemStack current = held(player, i);
                state.stacks[i] = current.isEmpty() ? ItemStack.EMPTY : current.copy();
                state.totals[i] = current.isEmpty() ? 0 : count(player, current);
            }
        }
    }

    private static ItemStack held(ServerPlayer player, int i) {
        return i == OFFHAND ? player.getOffhandItem() : player.getInventory().getItem(i);
    }

    private static void refill(ServerPlayer player, ItemStack worn, int i, ItemStack used) {
        BagContainer bag = new BagContainer(((BagItem) worn.getItem()).tier(), worn, p -> true, () -> Bags.resync(player, worn));
        for (int slot = 0; slot < bag.getContainerSize(); slot++) {
            ItemStack candidate = bag.getItem(slot);
            if (candidate.isEmpty() || !same(used, candidate)) continue;
            ItemStack taken = bag.removeItem(slot, candidate.getMaxStackSize());
            if (i == OFFHAND) player.setItemInHand(InteractionHand.OFF_HAND, taken);
            else player.getInventory().setItem(i, taken);
            return;
        }
    }

    /** Same item and components; a worn-down tool matches a fresh one. */
    private static boolean same(ItemStack a, ItemStack b) {
        if (!a.is(b.getItem())) return false;
        ItemStack x = a.copyWithCount(1);
        ItemStack y = b.copyWithCount(1);
        x.remove(DataComponents.DAMAGE);
        y.remove(DataComponents.DAMAGE);
        return ItemStack.isSameItemSameComponents(x, y);
    }

    /** All of this item the player has: inventory, the stack on the cursor, and the crafting grid. */
    private static int count(ServerPlayer player, ItemStack like) {
        int total = 0;
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (same(like, stack)) total += stack.getCount();
        }
        ItemStack carried = player.containerMenu.getCarried();
        if (same(like, carried)) total += carried.getCount();
        for (int i = 1; i <= 4; i++) {
            ItemStack stack = player.inventoryMenu.getSlot(i).getItem();
            if (same(like, stack)) total += stack.getCount();
        }
        return total;
    }
}
