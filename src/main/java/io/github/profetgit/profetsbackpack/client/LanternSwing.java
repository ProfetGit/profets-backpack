package io.github.profetgit.profetsbackpack.client;

import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * A hung lantern as a real two-link pendulum in world space: the hook moves with the wearer, the chain and the lamp
 * are masses on it that gravity and inertia move, so walking, running, stopping, turning and jumping swing it loosely.
 * Steps by real frame time. Angles come out in the wearer's body frame (x left, y down, z behind).
 */
final class LanternSwing {
    private static final Map<LivingEntity, LanternSwing> ALL = new WeakHashMap<>();
    private static final double STEP = 1.0 / 120.0;
    /** Chain and lamp lengths in blocks (8 and 5.5 model units, half a pixel each). */
    static final double L1 = 8 * 0.5 / 16, L2 = 5.5 * 0.5 / 16;

    float a1, b1, a2, b2;
    private double x1, y1, z1, x2, y2, z2, px1, py1, pz1, px2, py2, pz2;
    private double lax, lay, laz;
    private boolean fresh = true;
    private long time;

    static LanternSwing of(LivingEntity entity) {
        return ALL.computeIfAbsent(entity, e -> new LanternSwing());
    }

    /**
     * Moves the pendulum on: {@code anchor} is the hook now, {@code yawDeg} the body's yaw, {@code minLeft} the least
     * distance to the left of the body's middle (blocks) the lamp may be, so it does not swing into the bag.
     */
    void update(Vec3 anchor, float yawDeg, double minLeft) {
        Tune.reload();
        long now = System.nanoTime();
        double dt = time == 0 ? 0 : Math.min(0.1, (now - time) / 1.0e9);
        time = now;
        if (fresh || anchor.distanceToSqr(lax, lay, laz) > 9) {
            fresh = false;
            x1 = px1 = x2 = px2 = anchor.x;
            z1 = pz1 = z2 = pz2 = anchor.z;
            y1 = py1 = anchor.y - L1;
            y2 = py2 = y1 - L2;
            lax = anchor.x;
            lay = anchor.y;
            laz = anchor.z;
            dt = 0;
        }
        double yaw = Math.toRadians(yawDeg);
        double leftX = Math.cos(yaw), leftZ = Math.sin(yaw);
        int n = (int) Math.ceil(dt / STEP);
        double g = Tune.lanternGravity, damp = Tune.lanternDamping;
        for (int i = 1; i <= n; i++) {
            double t = (double) i / n;
            double ax = lax + (anchor.x - lax) * t, ay = lay + (anchor.y - lay) * t, az = laz + (anchor.z - laz) * t;
            double h = dt / n;
            double k = Math.max(0, 1 - damp * h);
            double nx1 = x1 + (x1 - px1) * k, ny1 = y1 + (y1 - py1) * k - g * h * h, nz1 = z1 + (z1 - pz1) * k;
            double nx2 = x2 + (x2 - px2) * k, ny2 = y2 + (y2 - py2) * k - g * h * h, nz2 = z2 + (z2 - pz2) * k;
            px1 = x1; py1 = y1; pz1 = z1; px2 = x2; py2 = y2; pz2 = z2;
            x1 = nx1; y1 = ny1; z1 = nz1; x2 = nx2; y2 = ny2; z2 = nz2;
            for (int it = 0; it < 6; it++) {
                // chain from the hook
                double dx = x1 - ax, dy = y1 - ay, dz = z1 - az, d = Math.sqrt(dx * dx + dy * dy + dz * dz);
                if (d > 1e-9) {
                    double s = L1 / d;
                    x1 = ax + dx * s; y1 = ay + dy * s; z1 = az + dz * s;
                }
                // lamp from the chain's end, the chain end being the lighter mass
                dx = x2 - x1; dy = y2 - y1; dz = z2 - z1;
                d = Math.sqrt(dx * dx + dy * dy + dz * dz);
                if (d > 1e-9) {
                    double c = (d - L2) / d, w1 = 2.0 / 3.0, w2 = 1.0 / 3.0;
                    x1 += dx * c * w1; y1 += dy * c * w1; z1 += dz * c * w1;
                    x2 -= dx * c * w2; y2 -= dy * c * w2; z2 -= dz * c * w2;
                }
                // not into the bag: keep the lamp out to the left of the body
                double side = (x2 - ax) * leftX + (z2 - az) * leftZ;
                if (side < minLeft) {
                    x2 += (minLeft - side) * leftX;
                    z2 += (minLeft - side) * leftZ;
                }
            }
        }
        lax = anchor.x;
        lay = anchor.y;
        laz = anchor.z;

        double[] first = angles(x1 - lax, y1 - lay, z1 - laz, leftX, leftZ);
        a1 = (float) first[0];
        b1 = (float) first[1];
        double[] second = angles(x2 - x1, y2 - y1, z2 - z1, leftX, leftZ);
        a2 = (float) second[0];
        b2 = (float) second[1];
    }

    /** World vector from a joint to its mass -> (turn about x, turn about z) in the body frame. */
    private static double[] angles(double dx, double dy, double dz, double leftX, double leftZ) {
        double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1e-9) return new double[] {0, 0};
        double lx = (dx * leftX + dz * leftZ) / len;
        double lz = (dx * leftZ - dz * leftX) / len;
        double ly = -dy / len;
        return new double[] {Math.asin(Math.max(-1, Math.min(1, lz))), Math.atan2(-lx, ly)};
    }
}
