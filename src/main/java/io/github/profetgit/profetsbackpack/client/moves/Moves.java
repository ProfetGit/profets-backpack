package io.github.profetgit.profetsbackpack.client.moves;

import io.github.profetgit.profetsbackpack.bag.BagBlock;
import io.github.profetgit.profetsbackpack.bag.BagMovePayload;
import io.github.profetgit.profetsbackpack.bag.Bags;
import io.github.profetgit.profetsbackpack.client.CarriedDraw;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;

/** The moves that are being shown right now, one per player, and the clock they run on. */
public final class Moves {
    private static final Map<Integer, Move> ALL = new HashMap<>();
    private static long clock, frame;
    /** Tests: every move stands still at this many seconds, or below 0 they run. */
    public static float frozen = -1;

    private Moves() {}

    public static double now() {
        return clock + Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
    }

    static long frameNumber() {
        return frame;
    }

    /** The end of a drawn frame. */
    public static void frame() {
        frame++;
    }

    public static Move of(int entity) {
        Move move = ALL.get(entity);
        return move != null && move.visual && move.time() < move.length() ? move : null;
    }

    public static void start(BagMovePayload message) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || !(mc.level.getEntity(message.entity()) instanceof Player player)) return;
        boolean visual = CarriedDraw.enabled() && (player.getPose() == Pose.STANDING || player.getPose() == Pose.CROUCHING)
            && !player.isPassenger() && !player.isSpectator() && !player.isInvisible()
            // without the hud the game draws no hands, and the bag would be nowhere
            && !(player == mc.player && mc.options.getCameraType().isFirstPerson() && mc.gui.hud.isHidden());
        Move move = new Move(message, player.getMainArm() == HumanoidArm.LEFT, visual, now());
        if (visual && !move.up) move.hang.from(player);
        ALL.put(message.entity(), move);
        if (!visual) thud(mc, move, player);
    }

    /** Whether the bag standing at {@code pos} is still in somebody's hands. */
    public static boolean hides(BlockPos pos) {
        for (Move move : ALL.values()) {
            // a move nobody draws (its player is out of sight) must not take the bag out of the world
            if (!move.pos.equals(pos) || !move.visual) continue;
            // taking up, the block is gone a moment after the bag is in the hands
            if (move.up ? move.age < 4 : move.carrying() && move.rushed < 0 && (move.time() < 0.1F || frame - move.drawn < 4)) return true;
        }
        return false;
    }

    /** Once, when a carried bag has arrived at {@code pos}: its lantern's angles. */
    public static float[] landing(BlockPos pos) {
        for (Move move : ALL.values()) {
            if (!move.up && move.visual && !move.landed && move.pos.equals(pos) && !move.carrying()) {
                move.landed = true;
                return move.hang.angles();
            }
        }
        return null;
    }

    /** The end of a client tick. */
    public static void tick(Minecraft mc) {
        if (mc.level == null) {
            ALL.clear();
            return;
        }
        if (mc.isPaused()) return;
        clock++;
        if (frozen >= 0) {
            for (Move move : ALL.values()) move.drawn = frame;
            return;
        }
        for (Iterator<Move> all = ALL.values().iterator(); all.hasNext(); ) {
            Move move = all.next();
            move.age++;
            if (!(mc.level.getEntity(move.entity) instanceof Player player) || move.time() >= move.length()) {
                all.remove();
                continue;
            }
            if (!move.visual) continue;
            float t = move.time();
            BlockState state = mc.level.getBlockState(move.pos);
            if (!move.up) {
                boolean there = state.getBlock() instanceof BagBlock;
                if (there && state.getValue(BagBlock.OPEN) && move.rushed < 0) move.rushed = t;
                // broken or taken back at once: the bag is somewhere else now
                if (!there && move.age > 1 && t < move.handOver()) {
                    all.remove();
                    continue;
                }
            } else {
                if (Bags.worn(player).isEmpty() && move.age > 2) {
                    all.remove();
                    continue;
                }
                if (move.rushed < 0 && player == mc.player && mc.gui.screen() != null) move.rushed = t;
            }
            beats(mc, move, player, t);
        }
    }

    private static void beats(Minecraft mc, Move move, Player player, float t) {
        float next = t + 0.5F / 20 / move.slow;
        if (!move.up) {
            if (beat(move, 0, 0.03F, next)) sound(mc, player, SoundEvents.ARMOR_EQUIP_LEATHER.value(), 0.5F, 1.25F / move.slow);
            // what a tick spawns is first seen in the next one
            if (beat(move, 1, move.handOver() - 0.04F, next)) thud(mc, move, player);
            // the pat on the lid; your own hands are elsewhere by then
            boolean own = player == mc.player && mc.options.getCameraType().isFirstPerson();
            if (beat(move, 2, 0.69F, next) && !own) sound(mc, player, SoundEvents.WOOL.hitSound().orElseThrow().value(), 0.5F, 1.1F / move.slow);
        } else {
            if (beat(move, 0, 0.08F, next)) sound(mc, player, SoundEvents.ARMOR_EQUIP_LEATHER.value(), 0.8F, 1.1F / move.slow);
            if (beat(move, 1, move.handOver(), next)) thud(mc, move, player);
            if (beat(move, 2, 0.66F, next)) sound(mc, player, SoundEvents.ARMOR_EQUIP_LEATHER.value(), 0.35F, 1.5F / move.slow);
        }
    }

    private static boolean beat(Move move, int n, float at, float t) {
        if (t < at || (move.beats & 1 << n) != 0) return false;
        move.beats |= 1 << n;
        return true;
    }

    /** The bag arrives: on the ground with a thump and a little dust, on the back with its straps. */
    private static void thud(Minecraft mc, Move move, Player player) {
        float pitch = 1 / move.slow;
        if (move.up) {
            sound(mc, player, SoundEvents.ARMOR_EQUIP_LEATHER.value(), 1.0F, pitch);
            sound(mc, player, SoundEvents.WOOL.stepSound().orElseThrow().value(), 0.6F, 0.8F * pitch);
            return;
        }
        double x = move.pos.getX() + 0.5, y = move.pos.getY(), z = move.pos.getZ() + 0.5;
        mc.level.playLocalSound(x, y, z, SoundEvents.WOOL.placeSound().orElseThrow().value(), SoundSource.BLOCKS, 1.0F, 0.7F * pitch, false);
        mc.level.playLocalSound(x, y, z, SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.PLAYERS, 0.8F, 0.8F * pitch, false);
        BlockState ground = mc.level.getBlockState(move.pos.below());
        if (ground.isAir() || !move.visual) return;
        var dust = new BlockParticleOption(ParticleTypes.BLOCK, ground);
        for (int i = 0; i < 10; i++) {
            double a = i * Math.PI / 5 + mc.level.getRandom().nextFloat() * 0.5, r = 0.34 + mc.level.getRandom().nextFloat() * 0.1;
            mc.level.addParticle(dust, x + Math.cos(a) * r, y + 0.03, z + Math.sin(a) * r, Math.cos(a) * 0.6, 0.15, Math.sin(a) * 0.6);
        }
    }

    private static void sound(Minecraft mc, Player player, SoundEvent sound, float volume, float pitch) {
        mc.level.playLocalSound(player.getX(), player.getY() + 1, player.getZ(), sound, SoundSource.PLAYERS, volume, pitch, false);
    }
}
