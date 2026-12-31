package io.github.profetgit.profetsbackpack.client;

import org.joml.Matrix3f;
import org.joml.Vector3f;

/**
 * A lamp on a chain that hangs from a moving, turning hook. It keeps its place in the world while the hook turns under it,
 * falls behind when the hook speeds up, runs on when the hook stops, and trails in the wind of a fast one. A wearer who whips
 * round flings it out, and it twists on its chain.
 * <p>
 * It cannot run wild: whatever the hook does reaches it as a push of limited size, a swing loses more the wider it gets, and
 * a hook that spins faster than a chain can follow takes the lamp along. All of it is worked out in small fixed steps of
 * game time, so the frame rate does not change it.
 * <p>
 * Everything is in the hook's own frame, y down. A swing is one turn from straight down, {@code a} radians about x (towards
 * +z) and {@code b} about z (towards -x) at once: that has no direction in which it flips over, so it also hangs right from
 * a body that lies flat.
 */
final class Pendulum {
    private static final double STEP = 1.0 / 240.0;
    /** Swings a second, times two pi. */
    static final double PACE = 7.0;
    /** How soon a swing dies down (1: without swinging back), and how much sooner a swing of a radian does. */
    private static final double CALM = 0.1, CALM_WIDE = 0.35;
    /** The lamp on the chain's end: quicker than the chain, and calmer, so it follows through without rattling. */
    private static final double LAMP = 1.6, LAMP_CALM = 0.25;
    /** How much of the hook's own speeding up and stopping reaches the lantern: all of it would throw it over the shoulder. */
    private static final double PUSH = 0.42, PUSH_MOST = 40;
    /** The same for the arc the hook makes when the wearer turns round: that is a short way, and it should be felt. */
    private static final double FLING = 1.25;
    /** Bumping into the bag: how hard that throws it back. */
    private static final double BUMP = 8, BUMP_LOSS = 0.25;
    /** Turning on its own chain when the wearer turns: how much of the turn, radians at most, pace, and how soon it dies down. */
    private static final double TWIST = 0.7, TWIST_MOST = 1.3, TWIST_PACE = 6.5, TWIST_CALM = 0.16;
    /** Radians it trails per block a second, and the most it ever does. */
    private static final double WIND = 0.034, WIND_MOST = 0.62;
    /** Under water it streams behind a swimmer, clear of the arms: radians per (block a second) squared; and it hardly swings. */
    private static final double DRAG = 0.2, DRAG_MOST = 3.5, WATER_CALM = 0.75, WATER_EASE = 0.25;
    /** A bag that is thrown up or caught jolts the lantern outward: this many radians at most. A hook that only falls lets it in. */
    private static final double HOP = 0.13;
    /** The hook's speed is eased over this many seconds, twice: the game moves in twenty steps a second, a lantern doesn't. */
    private static final double EASE = 0.05, TURN_EASE = 0.025;
    /** How far a turning hook may leave the lamp behind at once, and how fast that is made up for (radians, a second). */
    private static final double SLIP = 2.2, SLIP_BACK = 14;
    /** Seconds ahead, to carry a speed from one frame to another. */
    private static final double SOON = 1.0e-3;
    private static final double GRAVITY = 32, MOST = 2.0, FLAT = 1.2;

    /** Chain a, b, lamp a, b, and how fast they change. */
    final double[] at = new double[4], speed = new double[4];
    /** The swing of a lantern that hangs still. */
    final double[] rest = new double[2];
    private double vx, vy, vz, ax, ay, az, slip = SLIP, wet;
    /** The part of it that comes from the wearer turning: speed, and how fast that changes. */
    private double tvx, tvz, tax, taz, yaw = Double.NaN;
    /** How far the lamp is turned on its chain, radians, and how fast that changes. */
    double twist, twistSpeed;
    /** The furthest it can swing towards the bag. */
    double wall = 9;
    /** Whether it hangs in water. */
    boolean water;
    private double hookX, hookY, hookZ, last;
    private final Matrix3f frame = new Matrix3f();
    private boolean fresh = true, moved;

    /** What besides the hook moves it, asked at every step. */
    interface Drive {
        /** Adds to {@code lean} (a, b) where the lantern is drawn to; {@code part} is 0 to 1 through this frame. */
        void add(double[] lean, double part, double seconds);
    }

    void take(Pendulum from) {
        System.arraycopy(from.at, 0, at, 0, 4);
        System.arraycopy(from.speed, 0, speed, 0, 4);
        System.arraycopy(from.rest, 0, rest, 0, 2);
        vx = from.vx;
        vy = from.vy;
        vz = from.vz;
        ax = from.ax;
        ay = from.ay;
        az = from.az;
        twist = from.twist;
        twistSpeed = from.twistSpeed;
        yaw = Double.NaN;
        tvx = tvz = tax = taz = 0;
        slip = from.slip;
        wet = from.wet;
        water = from.water;
        hookX = from.hookX;
        hookY = from.hookY;
        hookZ = from.hookZ;
        last = from.last;
        frame.set(from.frame);
        fresh = from.fresh;
        // the new hook may count its time from elsewhere
        moved = true;
    }

    /**
     * Moves on to {@code ticks}. {@code x, y, z}: the hook in the world. {@code now}: a turn from the hook's frame to the
     * world's. {@code facing}: which way the wearer faces (radians, as the game counts), with the hook {@code rx, rz} from the
     * middle they turn around; not a number when nobody turns it. Returns false when no time has passed (drawn twice in a frame, or the game is paused), or when the body has no
     * pose: before 26.1 the game itself now and then draws a glider at "not a number" for one frame, and that would stay in the swing.
     */
    boolean update(double x, double y, double z, Matrix3f now, double ticks, double facing, double rx, double rz, Drive drive) {
        if (!now.isFinite() || !Double.isFinite(x + y + z + ticks)) return false;
        Tune.reload();
        if (moved && !fresh) {
            moved = false;
            last = ticks;
            hookX = x;
            hookY = y;
            hookZ = z;
            turn(now, 0);
            swing(now.transformTranspose(new Vector3f(0, -1, 0)), rest, 0);
            return true;
        }
        moved = false;
        double dt = (ticks - last) / 20;
        if (!fresh && dt >= 0 && dt < 1.0e-5) return false;
        boolean start = fresh || dt < 0 || dt > 1;
        last = ticks;
        Vector3f down = now.transformTranspose(new Vector3f(0, -1, 0));
        rest[0] = at[0];
        rest[1] = at[1];
        swing(down, rest, 0);
        double mx = x - hookX, my = y - hookY, mz = z - hookZ;
        hookX = x;
        hookY = y;
        hookZ = z;
        if (start) {
            fresh = false;
            vx = vy = vz = ax = ay = az = tvx = tvz = tax = taz = twist = twistSpeed = 0;
            yaw = facing;
            slip = SLIP;
            wet = water ? 1 : 0;
            java.util.Arrays.fill(speed, 0);
            at[0] = at[2] = rest[0];
            at[1] = at[3] = rest[1];
            frame.set(now);
            return true;
        }
        // a teleport is not a move
        double far = Math.sqrt(mx * mx + my * my + mz * mz), wx = vx, wy = vy, wz = vz;
        if (far < 8 && far / dt < 120) {
            wx = mx / dt;
            wy = my / dt;
            wz = mz / dt;
        }
        turn(now, dt);
        double round = Math.IEEEremainder(facing - yaw, 2 * Math.PI), ux = 0, uz = 0;
        yaw = facing;
        if (Double.isFinite(round)) {
            double cos = Math.cos(round), sin = Math.sin(round);
            // where the hook was before the turn, around the wearer
            ux = (rx - (rx * cos + rz * sin)) / dt;
            uz = (rz - (rz * cos - rx * sin)) / dt;
            twist = soft(twist - round * TWIST * Tune.lanternAmount, TWIST_MOST, TWIST_MOST);
        }

        int n = Math.max(1, (int) Math.ceil(dt / STEP));
        double h = dt / n, pace = PACE * Tune.lanternSpeed, calm = CALM * Tune.lanternSettle, amount = Tune.lanternAmount;
        double[] lean = {at[0], at[1]};
        Vector3f v = new Vector3f();
        for (int i = 0; i < n; i++) {
            double jx = (wx - vx) / (EASE * EASE) - 2 * ax / EASE, jy = (wy - vy) / (EASE * EASE) - 2 * ay / EASE, jz = (wz - vz) / (EASE * EASE) - 2 * az / EASE;
            ax += jx * h;
            ay += jy * h;
            az += jz * h;
            tax += ((ux - tvx) / (TURN_EASE * TURN_EASE) - 2 * tax / TURN_EASE) * h;
            taz += ((uz - tvz) / (TURN_EASE * TURN_EASE) - 2 * taz / TURN_EASE) * h;
            tvx += tax * h;
            tvz += taz * h;
            vx += ax * h;
            vy += ay * h;
            vz += az * h;

            // it hangs lighter while the hook drops away, and heavier when that is caught
            double weight = pace * pace * Math.clamp(1 + 0.6 * ay / GRAVITY, 0.45, 1.7);
            wet += ((water ? 1 : 0) - wet) * (1 - Math.exp(-h / WATER_EASE));
            double fast = Math.sqrt(vx * vx + vy * vy + vz * vz), wind = WIND * amount, blow = wind / Math.sqrt(1 + square(fast * wind / WIND_MOST));
            blow += (DRAG * fast / Math.sqrt(1 + square(fast * fast * DRAG / DRAG_MOST)) - blow) * wet;
            double ex = PUSH * ax + (FLING - PUSH) * tax, ez = PUSH * az + (FLING - PUSH) * taz;
            double push = amount * (1 - 0.7 * wet) / LanternSwing.LENGTH / Math.sqrt(1 + (ex * ex + ez * ez) / square(PUSH_MOST)) / weight;
            now.transformTranspose(v.set((float) (-vx * blow - ex * push), (float) (-1 - vy * blow), (float) (-vz * blow - ez * push)));
            swing(v, lean, 0);
            lean[1] -= HOP * amount * (1 - wet) * Math.tanh(ay / GRAVITY);
            drive.add(lean, (i + 1.0) / n, h);

            double wide = Math.hypot(at[0] - rest[0], at[1] - rest[1]), lose = 2 * pace * (calm + WATER_CALM * wet + CALM_WIDE * wide * wide * (1 - wet));
            speed[0] += (weight * (lean[0] - at[0]) - lose * speed[0]) * h;
            speed[1] += (weight * (lean[1] - at[1]) - lose * speed[1]) * h;
            for (int k = 1; k < 4; k += 2) {
                double in = at[k] - wall;
                if (in > 0) speed[k] -= pace * pace * BUMP * in * h + (speed[k] > 0 ? speed[k] * BUMP_LOSS * pace * h : 0);
            }
            double spin = TWIST_PACE * Tune.lanternSpeed;
            twistSpeed -= (spin * spin * twist + 2 * spin * (TWIST_CALM * Tune.lanternSettle + wet) * twistSpeed) * h;
            twist += twistSpeed * h;
            double quick = pace * LAMP;
            for (int k = 0; k < 2; k++) {
                speed[k + 2] += (quick * quick * (at[k] - at[k + 2]) - 2 * LAMP_CALM * quick * speed[k + 2]) * h;
                at[k] += speed[k] * h;
                at[k + 2] += speed[k + 2] * h;
            }
        }
        for (int k = 0; k < 4; k += 2) {
            double wide = Math.hypot(at[k], at[k + 1]);
            if (wide <= MOST) continue;
            at[k] *= MOST / wide;
            at[k + 1] *= MOST / wide;
            speed[k] = speed[k + 1] = 0;
        }
        return true;
    }

    /** Chain or lamp ({@code i} 0 or 2) as it is drawn: never lying flat, however hard it is thrown. */
    double[] calm(int i) {
        double a = at[i] - rest[0], b = at[i + 1] - rest[1], wide = Math.hypot(a, b), part = wide < 1.0e-6 ? 1 : soft(wide, FLAT, FLAT) / wide;
        // in water it may stream, and in a body on its head straight down is wherever it falls
        part += (1 - part) * Math.max(wet, Math.clamp((Math.hypot(rest[0], rest[1]) - 1.4) / 0.4, 0, 1));
        return new double[] {rest[0] + a * part, rest[1] + b * part};
    }

    /** The hook has turned: chain and lamp stay where they were in the world, as far as {@link #SLIP} lets them. */
    private void turn(Matrix3f now, double dt) {
        slip = Math.min(SLIP, slip + SLIP_BACK * dt);
        double used = 0;
        for (int k = 0; k < 4; k += 2) {
            double a = at[k], b = at[k + 1];
            double[] to = {a, b}, next = {a, b};
            swing(now.transformTranspose(frame.transform(way(a, b))), to, 0);
            swing(now.transformTranspose(frame.transform(way(a + speed[k] * SOON, b + speed[k + 1] * SOON))), next, 0);
            double way = Math.hypot(to[0] - a, to[1] - b), part = way <= slip || way == 0 ? 1 : slip / way;
            at[k] = a + (to[0] - a) * part;
            at[k + 1] = b + (to[1] - b) * part;
            used = Math.max(used, way * part);
            speed[k] = (next[0] - to[0]) / SOON;
            speed[k + 1] = (next[1] - to[1]) / SOON;
        }
        slip -= used;
        frame.set(now);
    }

    /** Which way a swing points. */
    static Vector3f way(double a, double b) {
        double wide = Math.hypot(a, b), part = wide < 1.0e-6 ? 1 : Math.sin(wide) / wide;
        return new Vector3f((float) (-b * part), (float) Math.cos(wide), (float) (a * part));
    }

    /** The swing that points along {@code v}, into {@code out} from {@code i}; straight up it leaves the side as it was. */
    static void swing(Vector3f v, double[] out, int i) {
        double side = Math.hypot(v.x, v.z), wide = Math.atan2(side, v.y), x = -v.x, z = v.z;
        if (side < 0.02 * Math.abs(v.y)) {
            if (v.y > 0) {
                out[i] = z / v.y;
                out[i + 1] = x / v.y;
                return;
            }
            z = out[i];
            x = out[i + 1];
            side = Math.hypot(x, z);
            if (side == 0) z = side = 1;
        }
        wide = Math.min(wide, MOST);
        out[i] = z / side * wide;
        out[i + 1] = x / side * wide;
    }

    private static double square(double x) {
        return x * x;
    }

    /** x while small, and never past {@code -low} or {@code high}. */
    static double soft(double x, double low, double high) {
        double limit = x < 0 ? low : high, free = limit * 0.4, over = Math.abs(x) - free;
        return over <= 0 ? x : Math.copySign(free + (limit - free) * Math.tanh(over / (limit - free)), x);
    }
}
