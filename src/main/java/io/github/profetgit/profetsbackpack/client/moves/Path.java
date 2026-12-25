package io.github.profetgit.profetsbackpack.client.moves;

import io.github.profetgit.profetsbackpack.bag.Tier;
import io.github.profetgit.profetsbackpack.client.CarriedDraw;
import io.github.profetgit.profetsbackpack.client.Curve;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * The bag's way from one frame to another through a few keys. Exactly the first frame before {@code leave} and exactly
 * the last one at {@code end}; in between its middle follows a smooth line and its turn blends over, plus the keys' own.
 */
final class Path {
    private Path() {}

    /**
     * {@code unit}: what one of the keys' position units is in the frames' space. {@code mirror}: -1 for a left-handed
     * player. {@code hard}: it arrives with speed, a hit. {@code down}: +1 where y points up, -1 where it points down.
     */
    static Matrix4f at(float t, float leave, float end, Matrix4f from, Matrix4f to, Tier tier, float[][] keys, float unit, float mirror, boolean hard) {
        Vector3f middle = CarriedDraw.middle(tier);
        Vector3f a = from.transformPosition(middle, new Vector3f()), b = to.transformPosition(middle, new Vector3f());
        float[] at = new float[6];
        int n = keys.length + 2 + (leave > 0 ? 1 : 0);
        for (int axis = 0; axis < 6; axis++) {
            float[] pairs = new float[n * 2];
            int i = 0;
            float first = axis < 3 ? a.get(axis) : 0, last = axis < 3 ? b.get(axis) : 0;
            pairs[i++] = 0;
            pairs[i++] = first;
            if (leave > 0) {
                pairs[i++] = leave;
                pairs[i++] = first;
            }
            for (float[] key : keys) {
                pairs[i++] = key[0];
                float v = key[1 + axis];
                if (axis < 3) v *= unit;
                pairs[i++] = axis == 0 || axis == 3 || axis == 5 ? v * mirror : v;
            }
            pairs[i++] = end;
            pairs[i] = last;
            Curve curve = new Curve(pairs);
            if (hard && axis < 3) curve.hard();
            at[axis] = curve.at(t);
        }
        float s = Math.clamp((t - leave) / (end - leave), 0, 1);
        s = s * s * (3 - 2 * s);
        Quaternionf turn = from.getUnnormalizedRotation(new Quaternionf()).slerp(to.getUnnormalizedRotation(new Quaternionf()), s);
        Quaternionf extra = new Quaternionf().rotationYXZ((float) Math.toRadians(at[3]), (float) Math.toRadians(at[4]), (float) Math.toRadians(at[5]));
        float scale = from.getScale(new Vector3f()).x * (1 - s) + to.getScale(new Vector3f()).x * s;
        return new Matrix4f().translation(at[0], at[1], at[2]).rotate(extra.mul(turn)).scale(scale)
            .translate(-middle.x, -middle.y, -middle.z);
    }
}
