package io.github.profetgit.profetsbackpack.client;

/** A keyed curve: (time, value) pairs joined by a smooth line that never overshoots a key. */
public final class Curve {
    private final float[] t, v, m;

    public Curve(float... pairs) {
        int n = pairs.length / 2;
        t = new float[n];
        v = new float[n];
        m = new float[n];
        for (int i = 0; i < n; i++) {
            t[i] = pairs[2 * i];
            v[i] = pairs[2 * i + 1];
        }
        for (int i = 1; i < n - 1; i++) {
            float a = (v[i] - v[i - 1]) / (t[i] - t[i - 1]), b = (v[i + 1] - v[i]) / (t[i + 1] - t[i]);
            m[i] = a * b <= 0 ? 0 : 2 * a * b / (a + b);
        }
    }

    float end() {
        return t[t.length - 1];
    }

    /** Arrives at the last key at speed, a hit instead of an ease. */
    public Curve hard() {
        int n = t.length;
        m[n - 1] = 1.5F * (v[n - 1] - v[n - 2]) / (t[n - 1] - t[n - 2]);
        return this;
    }

    public float at(float time) {
        int n = t.length;
        if (time <= t[0]) return v[0];
        if (time >= t[n - 1]) return v[n - 1];
        int i = 1;
        while (t[i] < time) i++;
        float h = t[i] - t[i - 1], s = (time - t[i - 1]) / h, s2 = s * s, s3 = s2 * s;
        return v[i - 1] * (2 * s3 - 3 * s2 + 1) + h * m[i - 1] * (s3 - 2 * s2 + s) + v[i] * (3 * s2 - 2 * s3) + h * m[i] * (s3 - s2);
    }
}
