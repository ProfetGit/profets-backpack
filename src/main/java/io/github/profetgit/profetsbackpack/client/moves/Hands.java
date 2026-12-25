package io.github.profetgit.profetsbackpack.client.moves;

import io.github.profetgit.profetsbackpack.bag.BagDims;
import io.github.profetgit.profetsbackpack.bag.Tier;
import java.util.function.BiFunction;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Where a hand wants to be, and how much. */
final class Hands {
    private Hands() {}

    static final class Aim {
        final Vector3f at = new Vector3f();
        /** 0: the arm does what it would have done; 1: the hand is there. */
        float weight;
        /** On the bag, not on the way to or from it. */
        boolean holding;
    }

    /**
     * {@code side}: the sign of this hand's side along the space's x. {@code bagSide}: the same along the bag's own x.
     * {@code place} turns a torso or view key into a point.
     */
    static Aim aim(float[][] track, float t, Matrix4f bag, Tier tier, float bagSide, BiFunction<float[], Integer, Vector3f> place) {
        int i = 1;
        while (i < track.length - 1 && track[i][0] < t) i++;
        float[] from = track[i - 1], to = track[i];
        float s = Math.clamp((t - from[0]) / (to[0] - from[0]), 0, 1);
        s = s * s * (3 - 2 * s);
        Aim aim = new Aim();
        aim.weight = from[1] + (to[1] - from[1]) * s;
        aim.holding = from[2] == Clips.BAG && to[2] == Clips.BAG && from[1] == 1 && to[1] == 1;
        point(from, bag, tier, bagSide, place).lerp(point(to, bag, tier, bagSide, place), s, aim.at);
        return aim;
    }

    private static Vector3f point(float[] key, Matrix4f bag, Tier tier, float bagSide, BiFunction<float[], Integer, Vector3f> place) {
        if (key[2] != Clips.BAG) return place.apply(key, (int) key[2]);
        BagDims d = tier.dims;
        return bag.transformPosition(new Vector3f(bagSide * key[3] * (d.x1 - d.x0) / 2 / 16.0F, -key[4] * d.top / 16.0F,
            (d.z0 + (d.z1 - d.z0) * key[5]) / 16.0F));
    }
}
