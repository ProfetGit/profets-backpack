package io.github.profetgit.profetsbackpack.bag;

import io.github.profetgit.profetsbackpack.Config;
import io.github.profetgit.profetsbackpack.platform.Platform;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;

/** The moments the loader entries tell the server side about. */
public final class Life {
    private Life() {}

    public static void starting() {
        Config.load();
    }

    /** The end of a server tick. */
    public static void tick(MinecraftServer server) {
        OwnBackStore.tick(server);
        WornLight.tick(server);
        Magnet.tick(server);
        Refill.tick(server);
        Snack.tick(server);
        Carry.tick(server);
    }

    public static void joined(ServerPlayer player) {
        Platform.get().toPlayer(player, new SettingsPayload(Config.shared()));
        // Trinkets came later: the bag moves over to its slot
        ItemStack own = Platform.get().back().get(player);
        if (!own.isEmpty() && Bags.slotElsewhere(player)) {
            Bags.put(player, ItemStack.EMPTY);
            Bags.wear(player, own);
        }
    }

    public static void left(ServerPlayer player) {
        WornLight.left(player);
        OwnBackStore.left(player);
        Carry.left(player);
    }

    /** An entity came into a server world. */
    public static void loaded(Entity entity, ServerLevel level) {
        if (!(entity instanceof ItemEntity item)) return;
        Refill.dropped(item, level);
        if (!Bags.isBag(item.getItem())) return;
        item.setUnlimitedLifetime();
//? if >=26.3 {
        item.setPermanentlyInvulnerable(true);
//?} else {
/*        item.setInvulnerable(true);
*///?}
    }
}
