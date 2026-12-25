package io.github.profetgit.profetsbackpack.client.moves;

import io.github.profetgit.profetsbackpack.bag.BagDims;
import io.github.profetgit.profetsbackpack.bag.Tier;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** One of the player's own hands before the eye: where the fist is, and which way the arm runs into it. */
final class Fist {
    /** From the middle of the fist back to the arm's end, and the farthest it may stretch. */
    static final float ARM = 11 / 16.0F, STRETCH = 1.08F;
    private static final float THICK = 0.15F, KNEE = 0.15F;

    final Vector3f at = new Vector3f();
    /** The arm model's own axes: y runs out through the fist, -z is the thumb's side. */
    final Quaternionf turn = new Quaternionf();
    float length = 1;
    /** For the tests: how far the fist was held back because the arm is no longer. */
    float held;

    /**
     * The keyed hand; between keys it flows on, it does not stop at each one. {@code side}: 1 right, -1 left. {@code tilt}: how
     * far a hand on the bag leans with it, radians. {@code far}: no hand goes farther from the eye.
     */
    static Fist at(float[][] keys, float t, Matrix4f bag, Tier tier, float side, float tilt, float far) {
        int n = keys.length, i = 1;
        while (i < n - 1 && keys[i][0] < t) i++;
        float[][] near = {keys[Math.max(i - 2, 0)], keys[i - 1], keys[i], keys[Math.min(i + 1, n - 1)]};
        float[][] v = new float[4][6];
        for (int k = 0; k < 4; k++) {
            Vector3f p = place(near[k], bag, tier, side);
            float d = p.length();
            if (d > far - KNEE) p.mul((far - KNEE * (float) Math.exp((far - KNEE - d) / KNEE)) / d);
            v[k][0] = p.x;
            v[k][1] = p.y;
            v[k][2] = p.z;
            System.arraycopy(near[k], 5, v[k], 3, 3);
        }
        float[] now = new float[6];
        float h = near[2][0] - near[1][0], s = Math.clamp((t - near[1][0]) / h, 0, 1), s2 = s * s, s3 = s2 * s;
        for (int axis = 0; axis < 6; axis++) {
            float slope = (v[2][axis] - v[1][axis]) / h;
            float in = tangent((v[1][axis] - v[0][axis]) / Math.max(near[1][0] - near[0][0], 1E-4F), slope);
            float out = tangent(slope, (v[3][axis] - v[2][axis]) / Math.max(near[3][0] - near[2][0], 1E-4F));
            now[axis] = v[1][axis] * (2 * s3 - 3 * s2 + 1) + h * in * (s3 - 2 * s2 + s) + v[2][axis] * (3 * s2 - 2 * s3) + h * out * (s3 - s2);
        }
        Fist fist = new Fist();
        fist.at.set(now[0], now[1], now[2]);
        turn(now[3], now[4], now[5], side, fist.turn);
        float on = (near[1][1] == Clips.BAG ? 1 - s : 0) + (near[2][1] == Clips.BAG ? s : 0);
        fist.turn.rotateLocalZ(tilt * on);
        return fist;
    }

    private static float tangent(float a, float b) {
        return a * b <= 0 ? 0 : 2 * a * b / (a + b);
    }

    /** Past an edge of the bag the numbers count in a leather bag's sizes, so a fist sits as close on every bag. */
    private static Vector3f place(float[] key, Matrix4f bag, Tier tier, float side) {
        if (key[1] == Clips.VIEW) return new Vector3f(side * key[2], key[3], key[4]);
        BagDims d = tier.dims, l = BagDims.LEATHER;
        float x = key[2] <= 1 ? key[2] * d.x1 : d.x1 + (key[2] - 1) * l.x1;
        float y = key[3] <= 1 ? key[3] * d.top : d.top + (key[3] - 1) * l.top;
        return bag.transformPosition(new Vector3f(-side * x / 16, -y / 16, (d.z0 + (d.z1 - d.z0) * key[4]) / 16));
    }

    /** An arm that points {@code up} and {@code in} (to the middle), its wrist rolled by {@code roll}; degrees. */
    static Quaternionf turn(float up, float in, float roll, float side, Quaternionf to) {
        double u = Math.toRadians(up), i = Math.toRadians(in), r = Math.toRadians(roll);
        Vector3f y = new Vector3f((float) (-side * Math.sin(i) * Math.cos(u)), (float) Math.sin(u), (float) (-Math.cos(i) * Math.cos(u)));
        Vector3f top = new Vector3f(0, 1, 0).fma(-y.y, y).normalize();
        Vector3f inner = top.cross(y, new Vector3f()).mul(side);
        Vector3f z = top.mul((float) -Math.cos(r)).fma((float) -Math.sin(r), inner);
        Vector3f x = y.cross(z, new Vector3f());
        return new Matrix3f(x, y, z).getNormalizedRotation(to);
    }

    /** From here to a hand that is {@code in} (0 to 1) in the move. */
    Fist blend(Fist move, float in) {
        at.lerp(move.at, in);
        turn.slerp(move.turn, in);
        return this;
    }

    /**
     * An arm ends somewhere, and its end must stay out of the picture: past the lower or the outer edge, whichever is nearer. It
     * stretches a hair for that; what is still too far away the hand only reaches towards.
     */
    void reach(float aspect) {
        Vector3f y = turn.transform(new Vector3f(0, 1, 0));
        double tan = Math.tan(Math.toRadians(35)), wide = Math.atan(tan * aspect);
        Vector3f low = new Vector3f(0, (float) Math.cos(Math.toRadians(35)), (float) -Math.sin(Math.toRadians(35)));
        Vector3f edge = new Vector3f((float) (-Math.signum(at.x) * Math.cos(wide)), 0, (float) -Math.sin(wide));
        float a = missing(low, y), b = missing(edge, y), least = Math.min(a, b);
        length = 1 + (STRETCH - 1) * Math.clamp((least + ARM * (STRETCH - 1) + 0.05F) / (ARM * (STRETCH - 1) + 0.05F), 0, 1);
        held = soft(least);
        if (held <= 0) return;
        float share = Math.clamp(0.5F + (b - a) / 0.1F, 0, 1);
        Vector3f back = low.mul(share).fma(1 - share, edge).normalize();
        at.fma(-held, back);
    }

    /** How far the arm's end is still inside the picture at full stretch, seen past the edge with this inward normal. */
    private float missing(Vector3f inward, Vector3f y) {
        return at.dot(inward) + THICK - ARM * STRETCH * y.dot(inward);
    }

    private static float soft(float x) {
        float k = 0.04F;
        return x < -k ? 0 : x > k ? x : (x + k) * (x + k) / (4 * k);
    }
}
