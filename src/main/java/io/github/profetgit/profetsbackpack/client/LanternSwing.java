package io.github.profetgit.profetsbackpack.client;

import io.github.profetgit.profetsbackpack.bag.Tier;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * How a hung lantern leans: it trails behind the hook's own speed, and the lamp follows the chain. The speed is eased
 * first and two damped springs do the rest, so nothing can jerk it: no hard stop at the arm or the bag, only a limit it
 * gets closer to ever slower. Runs on game time, not on the clock, so uneven frames don't show and a paused game holds it.
 * Angles are in the wearer's body frame: a leans it back, b towards the bag (radians).
 */
public final class LanternSwing {
    private static final Map<LivingEntity, LanternSwing> ALL = new WeakHashMap<>();
    private static final double STEP = 1.0 / 240.0;
    /** Chain and lamp together, in blocks. */
    static final double LENGTH = (8 + 5.5) * 0.5 / 16 * Tier.SIZE;
    /** Seconds the hook's speed is eased over: longer than a tick, so the 20 steps a second don't show. */
    private static final double EASE = 0.12, GAIT_EASE = 0.18;
    /** Radians the lantern trails per block a second, and is lifted outwards by a fall or a jump. */
    private static final double TRAIL = 0.045, LIFT = 0.018;
    /** While running it hangs this much further out, clear of the arm, and rocks this much with the arm's swing. */
    private static final double LEAN = 0.32, ROCK = 0.07;
    /** The lamp answers the chain a little faster than the chain answers the hook. */
    private static final double LAMP = 1.5;
    /**
     * Walking swings it back and forth, once in two strides: near its own pace, so it looks heavy and not shaken. Drawn on
     * top of the springs as a plain wave, so no jump or turn can build it up. The lamp swings further and a little later.
     */
    static final double STRIDE = 0.2, LAMP_STRIDE = 0.27, LATE = 0.55;
    /** The same wave sideways, so it also shows from behind: the lantern goes round in a flat oval. */
    private static final double SIDE = 0.14, LAMP_SIDE = 0.19;
    private static final double BACK = 0.8, OUT = 0.8;

    /** What is drawn: chain and lamp. */
    float a1, b1, a2, b2;
    private double vx, vy, vz, gait;
    private double lax, lay, laz, last;
    private boolean fresh = true;
    private final double[] angle = new double[4], speed = new double[4];

    /** Tests: the drawn angles now (chain a, b, lamp a, b), or null when this wearer's lantern was never drawn. */
    public static float[] probe(LivingEntity entity) {
        LanternSwing s = ALL.get(entity);
        return s == null ? null : new float[] {s.a1, s.b1, s.a2, s.b2};
    }

    /** Goes on from where another lantern was: one that changed hooks keeps its momentum. */
    void take(LanternSwing from) {
        System.arraycopy(from.angle, 0, angle, 0, 4);
        System.arraycopy(from.speed, 0, speed, 0, 4);
        a1 = from.a1;
        b1 = from.b1;
        a2 = from.a2;
        b2 = from.b2;
        vx = from.vx;
        vy = from.vy;
        vz = from.vz;
        lax = from.lax;
        lay = from.lay;
        laz = from.laz;
        last = from.last;
        fresh = false;
    }

    static LanternSwing of(LivingEntity entity) {
        return ALL.computeIfAbsent(entity, e -> new LanternSwing());
    }

    /**
     * Moves the lantern on to {@code ticks}, the wearer's age with the part of the tick. {@code anchor} is the hook now,
     * {@code yawDeg} the body's yaw, {@code walking} 0 to 1 how hard the wearer walks, {@code stride} the angle the arms
     * swing by. {@code inward} and {@code ahead}: blocks the lamp may move towards the bag and in front of the hook.
     */
    void update(Vec3 anchor, float yawDeg, double ticks, double walking, double stride, double inward, double ahead) {
        Tune.reload();
        double dt = (ticks - last) / 20;
        if (fresh || dt < 0 || dt > 1 || anchor.distanceToSqr(lax, lay, laz) > 100) {
            fresh = false;
            vx = vy = vz = 0;
            gait = walking;
            java.util.Arrays.fill(angle, 0);
            java.util.Arrays.fill(speed, 0);
            dt = 0;
        } else if (dt < 1.0e-5) return; // drawn twice in this frame, or the game is paused
        double hx = dt == 0 ? 0 : (anchor.x - lax) / dt, hy = dt == 0 ? 0 : (anchor.y - lay) / dt, hz = dt == 0 ? 0 : (anchor.z - laz) / dt;
        last = ticks;
        lax = anchor.x;
        lay = anchor.y;
        laz = anchor.z;

        double yaw = Math.toRadians(yawDeg), leftX = Math.cos(yaw), leftZ = Math.sin(yaw);
        int n = (int) Math.ceil(dt / STEP);
        double h = n == 0 ? 0 : dt / n, ease = 1 - Math.exp(-h / EASE), gaitEase = 1 - Math.exp(-h / GAIT_EASE);
        double sway = Tune.lanternSway, pace = Tune.lanternPace, calm = Tune.lanternCalm;
        for (int i = 0; i < n; i++) {
            vx += (hx - vx) * ease;
            vy += (hy - vy) * ease;
            vz += (hz - vz) * ease;
            gait += (walking - gait) * gaitEase;
            double forward = vz * leftX - vx * leftZ, left = vx * leftX + vz * leftZ;
            spring(0, forward * TRAIL * sway, pace, calm, h);
            spring(1, left * TRAIL * sway - Math.abs(vy) * LIFT * sway - gait * LEAN, pace, calm, h);
            spring(2, angle[0], pace * LAMP, calm, h);
            spring(3, angle[1], pace * LAMP, calm, h);
        }
        double rock = Math.cos(stride) * gait * ROCK * sway, wave = stride * 0.5;
        double walk = Math.sin(wave) * gait * STRIDE * sway, lampWalk = Math.sin(wave - LATE) * gait * LAMP_STRIDE * sway;
        double side = Math.cos(wave) * gait * SIDE * sway, lampSide = Math.cos(wave - LATE) * gait * LAMP_SIDE * sway;
        double front = Math.asin(Math.clamp(ahead / LENGTH, 0.05, 0.95)), in = Math.asin(Math.clamp(inward / LENGTH, 0.05, 0.95));
        a1 = (float) soft(angle[0] + walk, front, BACK);
        a2 = (float) soft(angle[2] + lampWalk, front, BACK);
        b1 = (float) soft(angle[1] - rock + side, OUT, in);
        b2 = (float) soft(angle[3] - rock + lampSide, OUT, in);
    }

    private void spring(int i, double to, double pace, double calm, double h) {
        speed[i] += (pace * pace * (to - angle[i]) - 2 * calm * pace * speed[i]) * h;
        angle[i] += speed[i] * h;
    }

    /** Nearly x while small, and never past {@code -low} or {@code high}. */
    static double soft(double x, double low, double high) {
        double limit = x < 0 ? low : high;
        return limit * Math.tanh(x / limit);
    }
}
