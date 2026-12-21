package io.github.profetgit.profetsbackpack.bag;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Light for a worn lantern: the server tells nearby clients there is a light block in the wearer's cell and takes it back
 * when they move on. Nothing is placed in the world, so nothing is left behind. Dark under water.
 */
public final class WornLight {
    private static final int RESEND = 40;
    private record Cell(ResourceKey<Level> dim, long pos, int level) {}

    private static final Map<UUID, Cell> CELLS = new HashMap<>();
    private static final Map<UUID, Integer> SENT = new HashMap<>();
    private static int ticks;

    private WornLight() {}

    static void register() {
        ServerTickEvents.END_SERVER_TICK.register(WornLight::tick);
    }

    private static void tick(MinecraftServer server) {
        ticks++;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            ItemStack worn = Bags.worn(player);
            int level = !worn.isEmpty() && player.isAlive() && !player.isSpectator() && !player.isUnderWater() ? Bags.light(worn) : 0;
            Cell old = CELLS.get(player.getUUID());
            BlockPos target = level > 0 ? choose(player) : null;
            Cell now = target == null ? null : new Cell(player.level().dimension(), target.asLong(), level);
            boolean resend = ticks - SENT.getOrDefault(player.getUUID(), 0) >= RESEND;
            if (old != null && !old.equals(now)) {
                show(server, old, false);
                CELLS.remove(player.getUUID());
            }
            if (now != null && (!now.equals(old) || resend)) {
                CELLS.put(player.getUUID(), now);
                SENT.put(player.getUUID(), ticks);
                show(server, now, true);
            }
        }
        for (Iterator<Map.Entry<UUID, Cell>> it = CELLS.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<UUID, Cell> e = it.next();
            if (server.getPlayerList().getPlayer(e.getKey()) == null) {
                show(server, e.getValue(), false);
                it.remove();
                SENT.remove(e.getKey());
            }
        }
    }

    private static BlockPos choose(ServerPlayer player) {
        ServerLevel level = player.level();
        BlockPos feet = player.blockPosition();
        BlockPos head = BlockPos.containing(player.getEyePosition());
        for (BlockPos pos : new BlockPos[] {feet.above(), head, feet}) {
            BlockState state = level.getBlockState(pos);
            if (state.isAir()) return pos;
        }
        return null;
    }

    private static void show(MinecraftServer server, Cell cell, boolean on) {
        ServerLevel level = server.getLevel(cell.dim());
        if (level == null) return;
        BlockPos pos = BlockPos.of(cell.pos());
        if (!level.isLoaded(pos)) return;
        ClientboundBlockUpdatePacket packet = on
            ? new ClientboundBlockUpdatePacket(pos, Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, cell.level()))
            : new ClientboundBlockUpdatePacket(level, pos);
        for (ServerPlayer viewer : level.players()) {
            if (viewer.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) < 96 * 96) viewer.connection.send(packet);
        }
    }
}
