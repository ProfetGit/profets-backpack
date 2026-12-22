package io.github.profetgit.profetsbackpack.bag;

import io.github.profetgit.profetsbackpack.Config;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * The magnet gadget on a worn bag: every few ticks it pulls nearby item drops to the wearer. Vanilla's pickup fills the
 * inventory; when that is full and the item is within reach, the stack goes into the bag instead.
 */
public final class Magnet {
    private static final int INTERVAL = 4;
    private static final int OTHERS_TICKS = 200;
    private static final double WALK_AWAY_SQR = 9.0;
    private static final double SPEED = 0.45;

    /** Items a player threw, with where that player stood when the magnet first saw them. */
    private static final Map<UUID, Vec3> SPOTS = new HashMap<>();
    private static final Set<UUID> FREED = new HashSet<>();

    private Magnet() {}

    static void register() {
        ServerTickEvents.END_SERVER_TICK.register(Magnet::tick);
    }

    private static void tick(MinecraftServer server) {
        int now = server.getTickCount();
        if (now % INTERVAL != 0) return;
        if (now % 1200 == 0) prune(server);
        if (!Config.magnetEnabled()) return;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            ItemStack worn = Bags.worn(player);
            if (worn.isEmpty() || !player.isAlive() || player.isSpectator()
                || !Gadgets.has(worn, Gadgets.MAGNET) || !Gadgets.magnetOn(worn)) continue;
            // an open screen has its own copy of the slots: leave the bag alone while it is looked at
            if (player.containerMenu instanceof BagMenu menu && menu.bag() == worn) continue;
            pull(player, worn);
        }
    }

    private static void pull(ServerPlayer player, ItemStack worn) {
        ServerLevel level = player.level();
        double range = Config.magnetRange();
        Vec3 center = player.position().add(0, player.getBbHeight() * 0.5, 0);
        var reach = player.getBoundingBox().inflate(1.0, 0.5, 1.0);
        BagContainer bag = null;
        ItemStack magnet = Gadgets.find(worn, Gadgets.MAGNET);
        boolean filtered = !Gadgets.list(magnet).isEmpty(), except = magnet.has(Bags.EXCEPT);
        for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(range))) {
            if (item.position().distanceToSqr(player.position()) > range * range || !wanted(player, item)) continue;
            ItemStack stack = item.getItem();
            if (filtered && Gadgets.listed(magnet, stack) == except) continue;
            boolean inventory = Surplus.eats(player, stack) || fits(player.getInventory(), stack);
            if (!inventory) {
                if (!Gadgets.allowed(stack)) continue;
                if (bag == null) {
                    bag = new BagContainer(((BagItem) worn.getItem()).tier(), worn, p -> true, () -> Bags.resync(player, worn));
                }
                if (!bag.canAddItem(stack)) continue;
                if (item.getBoundingBox().intersects(reach)) {
                    store(player, item, bag);
                    continue;
                }
            }
            Vec3 to = center.subtract(item.position());
            double distance = to.length();
            if (distance < 0.4) continue;
            Vec3 v = to.scale(SPEED / distance);
            item.setDeltaMovement(v.x, item.onGround() ? Math.max(v.y, 0.15) : v.y, v.z);
            item.needsSync = true;
        }
    }

    /** Walking over an item with no room left for it in the inventory: it goes into the worn bag, magnet or not. */
    public static void overflow(ServerPlayer player, ItemEntity item) {
        ItemStack stack = item.getItem(), worn = Bags.worn(player);
        if (worn.isEmpty() || stack.isEmpty() || !Gadgets.allowed(stack) || fits(player.getInventory(), stack)) return;
        // an open screen has its own copy of the slots: leave the bag alone while it is looked at
        if (player.containerMenu instanceof BagMenu menu && menu.bag() == worn) return;
        store(player, item, new BagContainer(((BagItem) worn.getItem()).tier(), worn, p -> true, () -> Bags.resync(player, worn)));
    }

    private static void store(ServerPlayer player, ItemEntity item, BagContainer bag) {
        ItemStack stack = item.getItem();
        int before = stack.getCount();
        ItemStack rest = bag.addItem(stack);
        int moved = before - rest.getCount();
        if (moved <= 0) return;
        player.take(item, moved);
        player.awardStat(Stats.ITEM_PICKED_UP.get(stack.getItem()), moved);
        player.onItemPickup(item);
        if (rest.isEmpty()) item.discard();
        else item.setItem(rest);
    }

    private static boolean wanted(ServerPlayer player, ItemEntity item) {
        if (!item.isAlive() || item.hasPickUpDelay()) return false;
        Entity thrower = item.getOwner();
        if (thrower instanceof ServerPlayer other) {
            if (other != player) return item.getAge() >= OTHERS_TICKS;
            return walkedAway(player, item);
        }
        return true;
    }

    /** Your own drop stays put until you have walked a few blocks from where you stood when you let go of it. */
    private static boolean walkedAway(ServerPlayer player, ItemEntity item) {
        UUID id = item.getUUID();
        if (FREED.contains(id)) return true;
        Vec3 spot = SPOTS.computeIfAbsent(id, k -> player.position());
        if (player.position().distanceToSqr(spot) < WALK_AWAY_SQR) return false;
        SPOTS.remove(id);
        FREED.add(id);
        return true;
    }

    private static void prune(MinecraftServer server) {
        SPOTS.keySet().removeIf(id -> !exists(server, id));
        FREED.removeIf(id -> !exists(server, id));
    }

    private static boolean exists(MinecraftServer server, UUID id) {
        for (ServerLevel level : server.getAllLevels()) {
            if (level.getEntity(id) != null) return true;
        }
        return false;
    }

    /** Whether vanilla's pickup would take at least part of this stack. */
    static boolean fits(Inventory inventory, ItemStack stack) {
        if (inventory.player.hasInfiniteMaterials()) return true;
        if (inventory.getFreeSlot() >= 0) return true;
        return !stack.isDamaged() && inventory.getSlotWithRemainingSpace(stack) >= 0;
    }
}
