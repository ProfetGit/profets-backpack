package io.github.profetgit.profetsbackpack.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.profetgit.profetsbackpack.bag.Tier;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * The lantern on a bag that is worn or carried. The hook is taken from the body as it is drawn, so whatever moves the body
 * (sneaking, swimming, an animation mod) moves the lantern, and it always hangs down in the world. On top of that the walk
 * pumps it a little, and an arm that swings back is given room. Angles in the bag's frame: a leans it back, b towards the bag.
 */
public final class LanternSwing {
    private static final Map<LivingEntity, LanternSwing> ALL = new WeakHashMap<>();
    /** Chain and lamp to the lamp's middle: model units, blocks. */
    static final double REACH = 13.5, LENGTH = REACH * 0.5 / 16 * Tier.SIZE;
    /**
     * How hard walking pumps it, back and forth and sideways, once in two strides: near its own pace, so it takes a few
     * steps to get going and swings on after the last one.
     */
    static final double STRIDE = 0.06, SIDE = 0.04;
    private static final double GAIT_EASE = 0.18;
    /** Half of an arm, of the chain and of the lamp, and the air between them, in model units. */
    private static final double ARM = 3.5, LINK = 1.3, LAMP = 3.2, AIR = 0.4;
    /** Points down chain and lamp that must miss the arm; the chain ends at the third. */
    private static final double[] POINTS = {3, 5.5, 8, 10, 13.5, 16.5};
    /** The furthest it leans out for an arm, and how many seconds ahead it sees one coming. */
    private static final double MOST_AWAY = 0.55, AHEAD = 0.18;
    /** How quickly it gets out of the arm's way, and back again: soon once the arm hangs still, later while it swings. */
    private static final double AWAY = 10, BACK_AGAIN = 2, BACK_STILL = 6;
    /** Blocks a second: a hand slower than the first hangs, one faster than the second swings; seconds it is eased over. */
    private static final double HANGS = 1.5, SWINGS = 4.5, HAND_EASE = 0.3;
    /** Ahead and behind there is nothing in its way but the arm, and that it goes around. */
    private static final double ALONG = 1.9, OUT = 1.3;

    /** What is drawn: chain and lamp. */
    float a1, b1, a2, b2, twist;
    final Pendulum hang = new Pendulum();
    private double gait, away, awaySpeed, stride, armTicks, busy;
    private Vector3f lastShoulder, lastHand;
    /** The wearer's age in ticks when it last hung in the world, not in a portrait. */
    double seen = -99;

    /** Tests: the drawn angles now (chain a, b, lamp a, b), or null when this wearer's lantern was never drawn. */
    public static float[] probe(LivingEntity entity) {
        LanternSwing s = ALL.get(entity);
        return s == null ? null : new float[] {s.a1, s.b1, s.a2, s.b2};
    }

    /** Tests: what the last frame's swing was worked out from: ticks, hook, frame, stride, walking, arm. */
    public static float[] cause;
    public static boolean noting;

    /** Goes on from where another lantern was: one that changed hooks keeps its momentum. */
    void take(LanternSwing from) {
        hang.take(from.hang);
        a1 = from.a1;
        b1 = from.b1;
        a2 = from.a2;
        b2 = from.b2;
        twist = from.twist;
        gait = from.gait;
        away = from.away;
        awaySpeed = from.awaySpeed;
        busy = from.busy;
        stride = from.stride;
    }

    /** Whether it hangs in water from now on. */
    LanternSwing in(boolean water) {
        hang.water = water;
        return this;
    }

    static LanternSwing of(LivingEntity entity) {
        return ALL.computeIfAbsent(entity, e -> new LanternSwing());
    }

    /**
     * The worn lantern, on to {@code ticks}. {@code hook}: from the lantern's frame to around the wearer's feet, in the
     * world's directions. {@code walking}: 0 to 1, how hard the wearer walks; {@code step}: the angle the arms swing by.
     * {@code shoulder} and {@code hand}: the middle line of the arm beside it, in the lantern's frame. {@code inward}:
     * blocks the lamp may move towards the bag. {@code least}: how far it leans out in any case. {@code yaw}: which way the
     * wearer's body faces, degrees.
     */
    void worn(Matrix4f hook, Vec3 feet, double ticks, double walking, double step, Vector3f shoulder, Vector3f hand, double inward, double least, float yaw) {
        if (!Double.isFinite(walking + step)) return;
        double was = stride, wasGait = gait, wanted = Math.max(least, clear(shoulder, hand, ticks));
        // the walk's own clock starts over now and then
        if (Math.abs(step - was) > 3) was = step;
        double from = was;
        if (noting) note(hook, feet, ticks, walking, step, shoulder, hand, yaw);
        double back = BACK_STILL + (BACK_AGAIN - BACK_STILL) * Math.clamp((busy - HANGS) / (SWINGS - HANGS), 0, 1);
        double[] now = {wasGait, away, awaySpeed};
        double in = Math.asin(Math.clamp(inward / LENGTH, 0.05, 0.95));
        // the arm that props it out also keeps it from swinging in
        in *= 1 - 0.8 * Math.min(1, Math.abs(away) / 0.35);
        hang.wall = in - away;
        boolean moved = hang.update(feet.x + hook.m30(), feet.y + hook.m31(), feet.z + hook.m32(), frame(hook), ticks,
            Math.toRadians(yaw), hook.m30(), hook.m32(), (lean, part, h) -> {
            now[0] += (walking - now[0]) * (1 - Math.exp(-h / GAIT_EASE));
            double quick = wanted > now[1] ? AWAY : back;
            now[2] += (quick * quick * (wanted - now[1]) - 2 * quick * now[2]) * h;
            now[1] += now[2] * h;
            double wave = (from + (step - from) * part) * 0.5, pump = now[0] * Tune.lanternAmount;
            lean[0] += Math.sin(wave) * STRIDE * pump;
            lean[1] += Math.cos(wave) * SIDE * pump - now[1];
        });
        if (!moved) return;
        gait = now[0];
        away = now[1];
        awaySpeed = now[2];
        stride = step;
        double[] chain = hang.calm(0), lamp = hang.calm(2);
        b1 = (float) (Pendulum.soft(chain[1] + away, OUT, in) - away);
        b2 = (float) (Pendulum.soft(lamp[1] + away, OUT, in) - away);
        a1 = (float) Pendulum.soft(chain[0], ALONG, ALONG);
        a2 = (float) Pendulum.soft(lamp[0], ALONG, ALONG);
        twist = (float) hang.twist;
    }

    /** A lantern on a bag that nobody wears: nothing beside it but the bag. */
    void carried(Matrix4f hook, Vec3 around, double ticks) {
        hang.wall = 0.35;
        if (!hang.update(around.x + hook.m30(), around.y + hook.m31(), around.z + hook.m32(), frame(hook), ticks, Double.NaN, 0, 0, (lean, part, h) -> {})) return;
        gait = away = awaySpeed = 0;
        twist = (float) hang.twist;
        a1 = (float) Pendulum.soft(hang.at[0], ALONG, ALONG);
        b1 = (float) Pendulum.soft(hang.at[1], OUT, 0.35);
        a2 = (float) Pendulum.soft(hang.at[2], ALONG, ALONG);
        b2 = (float) Pendulum.soft(hang.at[3], OUT, 0.35);
    }

    /** How far out it must lean to miss the arm where that is now and where it is about to be. */
    private double clear(Vector3f shoulder, Vector3f hand, double ticks) {
        if (shoulder == null || !shoulder.isFinite() || !hand.isFinite()) {
            lastShoulder = lastHand = null;
            return 0;
        }
        double seconds = (ticks - armTicks) / 20, out = lean(shoulder, hand);
        if (lastHand != null && seconds > 1.0e-3 && seconds < 0.2) {
            float on = (float) (AHEAD / seconds);
            Vector3f s = new Vector3f(shoulder).sub(lastShoulder).mul(on).add(shoulder), h = new Vector3f(hand).sub(lastHand).mul(on);
            busy += (h.length() / AHEAD - busy) * (1 - Math.exp(-seconds / HAND_EASE));
            // a hand that jumps to a new pose says nothing about where it goes
            if (h.length() < 1.2F) out = Math.max(out, lean(s, h.add(hand)));
        }
        if (lastHand == null || seconds > 1.0e-3 || seconds < 0) {
            lastShoulder = new Vector3f(shoulder);
            lastHand = new Vector3f(hand);
            armTicks = ticks;
        }
        return out;
    }

    /** The smallest lean that leaves air beside the arm, or the one that leaves the most. */
    private double lean(Vector3f shoulder, Vector3f hand) {
        double a = hang.at[2], best = 0, most = -99;
        for (double out = 0; out <= MOST_AWAY; out += 0.035) {
            double air = air(a, -out, a, -out, shoulder, hand);
            if (air >= AIR) return out == 0 ? 0 : Math.max(0, out - 0.035 * Math.min(1, (air - AIR) / Math.max(0.01, air - most)));
            if (air > most) {
                most = air;
                best = out;
            }
        }
        // no way round: a little aside is enough
        return Math.min(best, 0.12);
    }

    /** Model units between the arm and a lantern that hangs so; below 0 they are in each other. */
    static double air(double a1, double b1, double a2, double b2, Vector3f shoulder, Vector3f hand) {
        Vector3f chain = Pendulum.way(a1, b1), lamp = Pendulum.way(a2, b2), along = new Vector3f(hand).sub(shoulder), p = new Vector3f();
        double least = 99, length = Math.max(1.0e-4, along.lengthSquared());
        for (double d : POINTS) {
            float down = (float) d / 16;
            if (d <= POINTS[2]) p.set(chain).mul(down);
            else p.set(chain).mul((float) POINTS[2] / 16).fma(down - (float) POINTS[2] / 16, lamp);
            p.sub(shoulder);
            float t = Math.clamp((float) (p.dot(along) / length), 0.0F, 1.0F);
            least = Math.min(least, p.fma(-t, along).length() * 16 - ARM - (d <= POINTS[2] ? LINK : LAMP));
        }
        return least;
    }

    /** The turn in a pose, without its size. */
    static Matrix3f frame(Matrix4f pose) {
        Matrix3f m = new Matrix3f(pose);
        Vector3f x = m.getColumn(0, new Vector3f()).normalize(), y = m.getColumn(1, new Vector3f()).normalize();
        // a stretched body: y stays, the others are made square to it
        x.fma(-x.dot(y), y).normalize();
        return m.set(x, y, x.cross(y, new Vector3f()));
    }

    /** {@code hook} seen from where the wearer's drawing began: the world's directions, whatever the view. */
    static Matrix4f around(Matrix4f base, PoseStack pose) {
        return new Matrix4f(base).invertAffine().mul(pose.last().pose());
    }

    private static void note(Matrix4f m, Vec3 feet, double ticks, double walking, double step, Vector3f s, Vector3f h, float yaw) {
        Matrix3f r = frame(m);
        cause = new float[] {(float) ticks, (float) feet.x + m.m30(), (float) feet.y + m.m31(), (float) feet.z + m.m32(),
            r.m00, r.m01, r.m02, r.m10, r.m11, r.m12, r.m20, r.m21, r.m22, (float) step, (float) walking,
            s == null ? 0 : s.x, s == null ? 0 : s.y, s == null ? 0 : s.z, h == null ? 0 : h.x, h == null ? 0 : h.y, h == null ? 0 : h.z,
            (float) feet.x, (float) feet.y, (float) feet.z, yaw};
    }
}
