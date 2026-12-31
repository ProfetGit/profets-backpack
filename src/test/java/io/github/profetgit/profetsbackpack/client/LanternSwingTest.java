package io.github.profetgit.profetsbackpack.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

/** The worn lantern under every abuse a body, a server or an animation mod can give it: never wild, never stuck. */
class LanternSwingTest {
    private static final Vector3f SHOULDER = new Vector3f(-0.3F, -0.55F, -0.55F), HAND = new Vector3f(-0.3F, 0.6F, -0.55F);

    /** What the body does at a moment (seconds). */
    private static final class Body {
        double x, y = 64, z, walking, step;
        float yaw, pitch, roll;
    }

    private interface Motion {
        void at(double t, Body body);
    }

    private static final class Run {
        double fastest, widest, world, end, jerk;
        double[] path;
        String why;
    }

    private static Matrix4f hook(Body b) {
        return new Matrix4f().rotateY((float) Math.toRadians(180 - b.yaw)).rotateX(b.pitch).rotateZ(b.roll).scale(-0.61F, -0.61F, 0.61F)
            .translate(0.875F, -1.6F, 0.56F);
    }

    private static Run run(Motion motion, double seconds, double fps) {
        LanternSwing swing = new LanternSwing();
        Run r = new Run();
        r.path = new double[(int) (seconds * 20) + 1];
        double[] was = null, wasSpeed = null;
        Vector3f wasWay = null;
        int n = (int) (seconds * fps);
        for (int i = 0; i <= n; i++) {
            double t = i / fps;
            Body b = new Body();
            motion.at(t, b);
            swing.worn(hook(b), new Vec3(b.x, b.y, b.z), 100 + t * 20, b.walking, b.step, new Vector3f(SHOULDER), new Vector3f(HAND), 0.03, 0, b.yaw);
            double[] now = {swing.a1, swing.b1, swing.a2, swing.b2};
            for (double v : now) {
                assertTrue(Double.isFinite(v), "not a number at " + t);
                r.widest = Math.max(r.widest, Math.abs(v));
            }
            if (was != null) {
                double[] speed = new double[4];
                for (int k = 0; k < 4; k++) speed[k] = (now[k] - was[k]) * fps;
                double f = Math.max(Math.hypot(speed[0], speed[1]), Math.hypot(speed[2], speed[3]));
                if (f > r.fastest) r.why = String.format("t %.2f drawn %.2f,%.2f %.2f,%.2f was %.2f,%.2f %.2f,%.2f raw %.2f,%.2f %.2f,%.2f", t, now[0], now[1], now[2], now[3], was[0], was[1], was[2], was[3], swing.hang.at[0], swing.hang.at[1], swing.hang.at[2], swing.hang.at[3]);
                r.fastest = Math.max(r.fastest, Math.max(Math.hypot(speed[0], speed[1]), Math.hypot(speed[2], speed[3])));
                if (wasSpeed != null) for (int k = 0; k < 4; k++) r.jerk = Math.max(r.jerk, Math.abs(speed[k] - wasSpeed[k]) * fps);
                wasSpeed = speed;
            }
            Vector3f way = LanternSwing.frame(hook(b)).transform(Pendulum.way(swing.a2, swing.b2));
            if (wasWay != null) r.world = Math.max(r.world, way.angle(wasWay) * fps);
            wasWay = way;
            was = now;
            int slot = (int) Math.round(t * 20);
            if (slot < r.path.length && Math.abs(slot / 20.0 - t) < 0.01 / fps) r.path[slot] = swing.a2;
        }
        r.end = Math.hypot(was[2], was[3]);
        return r;
    }

    /** The game moves a body from tick to tick in straight lines. */
    private static double ticked(java.util.function.DoubleUnaryOperator f, double t) {
        double k = Math.floor(t * 20 + 1e-6), part = t * 20 - k;
        return f.applyAsDouble(k / 20) * (1 - part) + f.applyAsDouble((k + 1) / 20) * part;
    }

    private static final Motion SPRINT_AND_STOP = (t, b) -> {
        b.z = ticked(s -> Math.min(s, 4) * 5.6, t);
        b.walking = t < 4 ? 1 : Math.max(0, 1 - (t - 4) * 4);
        b.step = Math.min(t, 4.2) * 13.3;
    };

    @Test
    void sprintAndStop() {
        Run r = run(SPRINT_AND_STOP, 9, 60);
        System.out.printf("sprint and stop: fastest %.0f deg/s, widest %.0f deg, five seconds later %.2f deg, jerk %.0f%n",
            Math.toDegrees(r.fastest), Math.toDegrees(r.widest), Math.toDegrees(r.end), r.jerk);
        assertTrue(r.widest > 0.2, "hardly moves: " + r.widest);
        assertTrue(r.fastest < 6, "too fast: " + r.fastest);
        assertTrue(r.end < 0.03, "does not come to rest: " + r.end);
    }

    @Test
    void sameAtEveryFrameRate() {
        Run a = run(SPRINT_AND_STOP, 7, 240);
        for (double fps : new double[] {20, 40, 60, 120}) {
            Run b = run(SPRINT_AND_STOP, 7, fps);
            double off = 0;
            for (int i = 0; i < a.path.length; i++) if (b.path[i] != 0) off = Math.max(off, Math.abs(a.path[i] - b.path[i]));
            System.out.printf("%.0f fps: %.2f deg off 240 fps%n", fps, Math.toDegrees(off));
            assertTrue(off < 0.06, fps + " fps is " + off + " off");
        }
    }

    /** A frame without a pose is left out: the swing goes on as if it had not been drawn. */
    @Test
    void survivesABrokenFrame() {
        LanternSwing hit = new LanternSwing(), well = new LanternSwing();
        for (int i = 0; i < 300; i++) {
            Body b = new Body();
            SPRINT_AND_STOP.at(i / 60.0, b);
            Matrix4f hook = hook(b);
            Vector3f shoulder = new Vector3f(SHOULDER), hand = new Vector3f(HAND);
            boolean broken = i % 50 == 20;
            if (broken && i % 100 == 20) hook.scale(Float.NaN);
            else if (broken) hook.scale(0);
            if (broken) hand.set(Float.NaN);
            hit.worn(hook, new Vec3(b.x, b.y, b.z), 100 + i / 3.0, b.walking, b.step, shoulder, hand, 0.03, 0, b.yaw);
            if (!broken) well.worn(hook, new Vec3(b.x, b.y, b.z), 100 + i / 3.0, b.walking, b.step, shoulder, hand, 0.03, 0, b.yaw);
            assertTrue(Float.isFinite(hit.a1 + hit.b1 + hit.a2 + hit.b2), "lost at frame " + i);
            assertEquals(well.a2, hit.a2, 0.02, "frame " + i);
            assertEquals(well.b2, hit.b2, 0.02, "frame " + i);
        }
    }

    @Test
    void neverWild() {
        // turning no faster than a player can, then as fast as nothing ever should
        for (double most : new double[] {8, 40}) {
            double world = 0, tumbling = 0, widest = 0;
            for (int seed = 0; seed < 400; seed++) {
                Run r = run(abuse(seed, most), 8, seed % 4 == 0 ? 25 : 60);
                if (seed % 3 == 0) tumbling = Math.max(tumbling, r.world);
                else world = Math.max(world, r.world);
                if (most < 10 && r.world > 13) System.out.printf("  seed %d: %.0f rad/s %s%n", seed, r.world, r.why);
                widest = Math.max(widest, r.widest);
            }
            System.out.printf("abuse up to %.0f rad/s: lamp in the world %.0f deg/s, head over heels %.0f deg/s, widest %.0f deg%n", most,
                Math.toDegrees(world), Math.toDegrees(tumbling), Math.toDegrees(widest));
            assertTrue(widest < 2, "widest " + widest);
            // never much faster than the body that swings it round
            assertTrue(world < most * 1.42 + 20 && (most > 10 || tumbling < 40), "fastest " + world + ", " + tumbling);
        }
    }

    private static Motion abuse(int seed, double most) {
        Random random = new Random(seed);
        double spin = random.nextDouble() * most, tumble = random.nextDouble() * most, hop = random.nextDouble() * 12, speed = random.nextDouble() * 60;
        double[] jumps = random.doubles(8, 0, 8).toArray();
        return (t, b) -> {
            b.yaw = (float) (t * spin * 57);
            b.pitch = (float) Math.sin(t * tumble);
            b.roll = (float) (seed % 3 == 0 ? t * tumble : 0.6 * Math.cos(t * spin));
            b.x = ticked(s -> Math.sin(s * 3) * speed / 3, t);
            b.y = 64 + ticked(s -> Math.abs(Math.sin(s * hop)) * 2, t);
            // thrown about by the server: near, far, and very far
            for (int i = 0; i < jumps.length; i++) if (t > jumps[i]) b.z += i % 3 == 0 ? 2 : i % 3 == 1 ? 7 : 5000;
            b.walking = seed % 2;
            b.step = t * 13;
        };
    }

    @Test
    void hangsDownWhenTheBodyLeans() {
        LanternSwing swing = new LanternSwing();
        Body b = new Body();
        for (int i = 0; i < 600; i++) {
            b.pitch = -Math.min(0.5F, i / 100F);
            swing.worn(hook(b), new Vec3(0, 64, 0), 100 + i / 3.0, 0, 0, null, null, 0.1, 0, b.yaw);
        }
        assertEquals(0.5, Math.abs(swing.hang.at[0]), 0.02);
    }

    @Test
    void lagAndPauses() {
        LanternSwing swing = new LanternSwing();
        Body b = new Body();
        double ticks = 0;
        float last = 0;
        Random random = new Random(3);
        for (int i = 0; i < 3000; i++) {
            double dt = i % 50 == 0 ? random.nextDouble() * 1.4 : i % 7 == 0 ? 0 : 1 / 60.0;
            ticks += dt * 20;
            b.z += dt * 5.6;
            b.step += dt * 13;
            swing.worn(hook(b), new Vec3(b.x, b.y, b.z), ticks, 1, b.step, SHOULDER, HAND, 0.03, 0, b.yaw);
            assertTrue(Float.isFinite(swing.a2) && Math.abs(swing.a2) < 1, "at " + i + ": " + swing.a2);
            if (dt == 0) assertEquals(last, swing.a2, "a paused game moves it");
            last = swing.a2;
        }
    }

    /** Works out a recorded sway.csv anew, for tuning without the game: PB_REPLAY=in.csv,out.csv. */
    @Test
    void replay() throws java.io.IOException {
        String files = System.getenv("PB_REPLAY");
        if (files == null) return;
        for (String pair : files.split(";")) {
            String[] io = pair.split(",");
            StringBuilder out = new StringBuilder();
            LanternSwing swing = null;
            String part = "";
            double least = 99, wasLeast = 99;
            int in = 0, wasIn = 0, frames = 0;
            for (String line : java.util.stream.Stream.concat(java.nio.file.Files.lines(java.nio.file.Path.of(io[0])), java.util.stream.Stream.of("end" + ",0".repeat(26))).toList()) {
                String[] q = line.split(",");
                if (q.length < 27) continue;
                float[] v = new float[q.length];
                for (int i = 1; i < q.length; i++) v[i] = Float.parseFloat(q[i]);
                if (!q[0].equals(part)) {
                    if (frames > 0) System.out.printf("  %-11s air %5.1f, in the arm %3.0f%%, was %5.1f, %3.0f%%%n", part, least, 100.0 * in / frames, wasLeast, 100.0 * wasIn / frames);
                    swing = new LanternSwing();
                    least = wasLeast = 99;
                    in = wasIn = frames = 0;
                }
                part = q[0];
                swing.in(part.equals("swim"));
                // lines are numbered from the name: ticks at 6
                Matrix4f m = new Matrix4f(new org.joml.Matrix3f(v[10], v[11], v[12], v[13], v[14], v[15], v[16], v[17], v[18]));
                Vector3f shoulder = new Vector3f(v[21], v[22], v[23]), hand = new Vector3f(v[24], v[25], v[26]);
                boolean arm = hand.lengthSquared() > 0;
                boolean turns = v.length > 30;
                Vec3 feet = turns ? new Vec3(v[27], v[28], v[29]) : new Vec3(v[7], v[8], v[9]);
                if (turns) m.setTranslation(v[7] - v[27], v[8] - v[28], v[9] - v[29]);
                swing.worn(m, feet, v[6], v[20], v[19], arm ? shoulder : null, arm ? hand : null, 0.126, 0, turns ? v[30] : Float.NaN);
                if (arm) {
                    double air = LanternSwing.air(swing.a1, swing.b1, swing.a2, swing.b2, shoulder, hand), was = LanternSwing.air(v[2], v[3], v[4], v[5], shoulder, hand);
                    least = Math.min(least, air);
                    wasLeast = Math.min(wasLeast, was);
                    frames++;
                    if (air < 0) in++;
                    if (was < 0) wasIn++;
                }
                q[2] = "" + swing.a1;
                q[3] = "" + swing.b1;
                q[4] = "" + swing.a2;
                q[5] = "" + swing.b2;
                out.append(String.join(",", q)).append('\n');
            }
            java.nio.file.Files.writeString(java.nio.file.Path.of(io[1]), out);
        }
    }
}
