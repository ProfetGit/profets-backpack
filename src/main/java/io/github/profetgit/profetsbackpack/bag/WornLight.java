package io.github.profetgit.profetsbackpack.bag;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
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
 * Light for a worn or held bag's lantern where the client can't draw it itself ({@code client/light/LanternLight}; each client says
 * which it needs, {@link LightModePayload}): the server tells those nearby there is a light block in the wearer's cell and takes it back
 * when they move on. Nothing is placed in the world, so nothing is left behind. Dark once your head is under water.
 */
public final class WornLight {
    private static final int RESEND = 40;
    /** How far up or down a ladder shaft the light block may be. */
    private static final int SHAFT = 8;
    private record Cell(ResourceKey<Level> dim, long pos, int level) {}

    private static final Map<UUID, Cell> CELLS = new HashMap<>();
    private static final Map<UUID, Integer> SENT = new HashMap<>();
    /** What each player asked to have lit with blocks; nothing until they have said. */
    private static final Map<UUID, Integer> MODES = new HashMap<>();
    private static int ticks;

    private WornLight() {}

    static void left(ServerPlayer player) {
        MODES.remove(player.getUUID());
    }

    static void tick(MinecraftServer server) {
        ticks++;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            ItemStack bag = Bags.shining(player);
            int level = !bag.isEmpty() && player.isAlive() && !player.isSpectator() && !player.isUnderWater() ? Bags.light(bag) : 0;
            Cell old = CELLS.get(player.getUUID());
            BlockPos target = level > 0 ? choose(player, old) : null;
            Cell now = target == null ? null : new Cell(player.level().dimension(), target.asLong(), level);
            boolean resend = ticks - SENT.getOrDefault(player.getUUID(), 0) >= RESEND;
            if (old != null && !old.equals(now)) {
                show(server, player.getUUID(), old, false);
                CELLS.remove(player.getUUID());
            }
            if (now != null && (!now.equals(old) || resend)) {
                CELLS.put(player.getUUID(), now);
                SENT.put(player.getUUID(), ticks);
                show(server, player.getUUID(), now, true);
            }
        }
        for (Iterator<Map.Entry<UUID, Cell>> it = CELLS.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<UUID, Cell> e = it.next();
            if (server.getPlayerList().getPlayer(e.getKey()) == null) {
                show(server, e.getKey(), e.getValue(), false);
                it.remove();
                SENT.remove(e.getKey());
            }
        }
    }

    /** The wearer's own cells first. On a ladder, in vines or a tight cave those are taken: the free one nearest the bag, where it was if that will do. */
    private static BlockPos choose(ServerPlayer player, Cell old) {
        ServerLevel level = player.level();
        BlockPos feet = player.blockPosition();
        BlockPos head = BlockPos.containing(player.getEyePosition());
        for (BlockPos pos : new BlockPos[] {feet.above(), head, feet}) if (free(level, pos)) return pos;
        int top = head.getY() + 1;
        if (old != null && old.dim() == level.dimension()) {
            BlockPos pos = BlockPos.of(old.pos());
            if (Math.abs(pos.getX() - feet.getX()) <= 1 && Math.abs(pos.getZ() - feet.getZ()) <= 1 && pos.getY() >= feet.getY() && pos.getY() <= top && free(level, pos)) return pos;
        }
        BlockPos best = null;
        double nearest = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.betweenClosed(feet.getX() - 1, feet.getY(), feet.getZ() - 1, feet.getX() + 1, top, feet.getZ() + 1)) {
            double far = pos.distToCenterSqr(player.getX(), player.getY() + 1.2, player.getZ());
            if (far >= nearest || !free(level, pos)) continue;
            nearest = far;
            best = pos.immutable();
        }
        if (best != null) return best;
        for (int k = 0; k < SHAFT; k++) {
            BlockPos up = feet.atY(top + k), down = feet.below(k + 1);
            if (free(level, up) && open(level, feet, top, up.getY())) return up;
            if (free(level, down) && open(level, feet, down.getY(), feet.getY())) return down;
        }
        return null;
    }

    private static boolean free(ServerLevel level, BlockPos pos) {
        if (!level.isLoaded(pos)) return false;
        BlockState state = level.getBlockState(pos);
        return state.isAir() || state.is(Blocks.WATER) && state.getFluidState().isSource();
    }

    /** Whether light gets along a shaft between two heights. */
    private static boolean open(ServerLevel level, BlockPos shaft, int from, int to) {
        for (int y = from; y <= to; y++) if (level.getBlockState(shaft.atY(y)).canOcclude()) return false;
        return true;
    }

    /** Shows a player the light blocks again after the game sent the real ones over them. */
    public static void resend(ServerPlayer viewer) {
        CELLS.forEach((wearer, cell) -> {
            if (viewer.level().dimension() == cell.dim() && wants(viewer, wearer)) send(viewer, viewer.level(), cell, true);
        });
    }

    /** A client says which lanterns it needs blocks for: what it no longer needs goes, what it newly needs appears. */
    static void mode(ServerPlayer viewer, int blocks) {
        CELLS.forEach((wearer, cell) -> {
            boolean before = wants(viewer, wearer), after = wants(blocks, viewer, wearer);
            if (before != after && viewer.level().dimension() == cell.dim()) send(viewer, viewer.level(), cell, after);
        });
        MODES.put(viewer.getUUID(), blocks);
    }

    private static boolean wants(ServerPlayer viewer, UUID wearer) {
        return wants(MODES.getOrDefault(viewer.getUUID(), 0), viewer, wearer);
    }

    private static boolean wants(int blocks, ServerPlayer viewer, UUID wearer) {
        return (blocks & (viewer.getUUID().equals(wearer) ? LightModePayload.OWN : LightModePayload.OTHERS)) != 0;
    }

    private static void show(MinecraftServer server, UUID wearer, Cell cell, boolean on) {
        ServerLevel level = server.getLevel(cell.dim());
        if (level == null) return;
        for (ServerPlayer viewer : level.players()) if (wants(viewer, wearer)) send(viewer, level, cell, on);
    }

    private static void send(ServerPlayer viewer, ServerLevel level, Cell cell, boolean on) {
        BlockPos pos = BlockPos.of(cell.pos());
        if (!level.isLoaded(pos) || viewer.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) >= 96 * 96) return;
        viewer.connection.send(on
            ? new ClientboundBlockUpdatePacket(pos, Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, cell.level())
                .setValue(LightBlock.WATERLOGGED, level.getBlockState(pos).is(Blocks.WATER)))
            : new ClientboundBlockUpdatePacket(level, pos));
    }
}
