package io.github.profetgit.profetsbackpack.bag;

import io.github.profetgit.profetsbackpack.platform.Platform;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * The back slot: a field on every living thing ({@code LivingEntityBackMixin}) and a message of our own. Fabric 1.21 and
 * newer keeps the server's side in an attachment instead, and uses the field on the client only.
 */
public class OwnBackStore implements BackStore {
    /** What the mixin adds to a living thing. */
    public interface Wearer {
        ItemStack profets_backpack$back();

        void profets_backpack$back(ItemStack bag);
    }

    private record Seen(ServerPlayer player, ServerLevel level) {}

    /** The body and world each player was last told about their own bag in: a new one of either starts with an empty back. */
    private static final Map<UUID, Seen> TOLD = new HashMap<>();

    @Override
    public ItemStack get(LivingEntity wearer) {
        return ((Wearer) wearer).profets_backpack$back();
    }

    @Override
    public void set(LivingEntity wearer, ItemStack bag) {
        keep(wearer, bag);
        if (!(wearer.level() instanceof ServerLevel level)) return;
        BackPayload payload = new BackPayload(wearer.getId(), bag.copy());
        // everyone in the world: a client that doesn't know the wearer ignores it, one that is about to is told again then
        for (ServerPlayer viewer : level.players()) Platform.get().toPlayer(viewer, payload);
    }

    protected void keep(LivingEntity wearer, ItemStack bag) {
        ((Wearer) wearer).profets_backpack$back(bag);
    }

    /** Someone starts to see an entity. */
    public static void seen(ServerPlayer viewer, Entity entity) {
        if (!(Platform.get().back() instanceof OwnBackStore store) || !(entity instanceof LivingEntity wearer)) return;
        ItemStack bag = store.get(wearer);
        if (!bag.isEmpty()) Platform.get().toPlayer(viewer, new BackPayload(entity.getId(), bag.copy()));
    }

    static void tick(MinecraftServer server) {
        if (!(Platform.get().back() instanceof OwnBackStore store)) return;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            Seen now = new Seen(player, (ServerLevel) player.level()), before = TOLD.put(player.getUUID(), now);
            if (before != null && before.player == now.player && before.level == now.level) continue;
            ItemStack bag = store.get(player);
            if (!bag.isEmpty()) Platform.get().toPlayer(player, new BackPayload(player.getId(), bag.copy()));
        }
    }

    static void left(ServerPlayer player) {
        TOLD.remove(player.getUUID());
    }

    /** Client: the server says what someone wears. */
    public static void told(Entity entity, ItemStack bag) {
        if (entity instanceof Wearer wearer) wearer.profets_backpack$back(bag);
    }
}
