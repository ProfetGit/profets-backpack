package io.github.profetgit.profetsbackpack.client;

import io.github.profetgit.profetsbackpack.bag.Tier;
import net.minecraft.util.Mth;

/**
 * What a set-down bag is doing right now: landing, lid and tongue swinging open or shut, the small give of the canvas when
 * the lid hits, and the hung lantern knocked by all of it. One per block entity, client only, stepped by real frame time.
 */
final class BagMotion {
    /** The moments in the clips when the lid or the bag lands (seconds). */
    private static final float OPEN_HIT = 0.5F, CLOSE_HIT = 0.51F, LAND = 0.183F;
    private static final float STEP = 1.0F / 120.0F;

    /** Lid and tongue angles (radians, open is positive), height above the ground (model units), squash (1 = none). */
    float flap, tongue, lift, squash = 1;
    /** The lantern: chain and lamp, each about x (front to back) and z (side to side). */
    float a1, b1, a2, b2;
    private float va1, vb1, va2, vb2;

    /** A heavier bag: the lid takes longer, and the canvas gives less but for longer. */
    private final float pace, give;
    private boolean open;
    private float clip = 10, down = 10, hit = 10, hitSize;
    private float flapOff, tongueOff, off = 1, thump = 1;
    private long time;

    BagMotion(Tier tier) {
        pace = switch (tier) { case LEATHER -> 1.0F; case IRON -> 0.94F; case NETHERITE -> 0.87F; };
        give = switch (tier) { case LEATHER -> 1.0F; case IRON -> 0.85F; case NETHERITE -> 0.7F; };
    }

    /** A carried bag was just put here: it lands now, with its lantern as it arrived. */
    void land(float[] lantern) {
        down = LAND - STEP;
        a1 = lantern[0];
        b1 = lantern[1];
        a2 = lantern[2];
        b2 = lantern[3];
        va1 = lantern[4];
        vb1 = lantern[5];
        va2 = lantern[6];
        vb2 = lantern[7];
        // put down by hand: straight into the ground, so it gives a little more
        thump = 1.45F;
    }

    void update(boolean nowOpen, float age) {
        long now = System.nanoTime();
        if (time == 0) {
            open = nowOpen;
            down = age >= 0 && age < 12 ? age / 20 : 10;
            time = now;
        } else if (age >= 0 && age / 20 < down - 0.2F) {
            // the same block was given a new bag
            down = age / 20;
            thump = 1;
        }
        float dt = Math.min(0.1F, (now - time) / 1.0e9F);
        time = now;

        if (nowOpen != open) {
            float wasFlap = flap, wasTongue = tongue;
            boolean rest = clip >= length();
            open = nowOpen;
            clip = rest ? 0 : nearest(wasFlap);
            flapOff = wasFlap - angle(open ? BagClips.OPEN_FLAP : BagClips.CLOSE_FLAP, clip);
            tongueOff = wasTongue - angle(open ? BagClips.OPEN_TONGUE : BagClips.CLOSE_TONGUE, clip);
            off = 0;
        }
        float hitAt = open ? OPEN_HIT : CLOSE_HIT;
        if (clip < hitAt && clip + dt * pace >= hitAt) {
            hit = 0;
            hitSize = open ? 0.028F : 0.045F;
            va1 += open ? -1.6F : 1.3F;
            vb1 += 0.5F;
        }
        if (down < LAND && down + dt >= LAND) {
            va1 += 2.2F;
            vb1 += 1.7F;
            va2 -= 1.4F;
        }
        clip = Math.min(10, clip + dt * pace);
        down = Math.min(10, down + dt);
        hit = Math.min(10, hit + dt);
        off = Math.min(1, off + dt / 0.15F);

        float ease = (1 - off) * (1 - off);
        flap = angle(open ? BagClips.OPEN_FLAP : BagClips.CLOSE_FLAP, clip) + flapOff * ease;
        tongue = angle(open ? BagClips.OPEN_TONGUE : BagClips.CLOSE_TONGUE, clip) + tongueOff * ease;
        lift = BagClips.DOWN_LIFT.at(down);
        squash = 1 - (1 - BagClips.DOWN_SQUASH.at(down)) * give * thump;
        if (hit < 0.5F) squash -= hitSize * give * (float) Math.exp(-hit * 11 * give) * Mth.sin(hit * 34 * pace);

        // the lantern: two hanging links, the lamp a step behind the chain
        while (dt > 0) {
            float h = Math.min(STEP, dt);
            dt -= h;
            va1 += h * (-62 * a1 - 1.9F * va1 + 14 * (a2 - a1));
            vb1 += h * (-62 * b1 - 1.9F * vb1 + 14 * (b2 - b1));
            va2 += h * (-85 * (a2 - a1 * 0.35F) - 1.6F * va2);
            vb2 += h * (-85 * (b2 - b1 * 0.35F) - 1.6F * vb2);
            a1 += h * va1;
            b1 += h * vb1;
            a2 += h * va2;
            b2 += h * vb2;
        }
    }

    private float length() {
        return (open ? BagClips.OPEN_FLAP : BagClips.CLOSE_FLAP).end();
    }

    private static float angle(Curve curve, float t) {
        return -curve.at(t) * Mth.DEG_TO_RAD;
    }

    /** Turned round half way: the moment in the other clip where the lid is about where it is now. */
    private float nearest(float at) {
        Curve curve = open ? BagClips.OPEN_FLAP : BagClips.CLOSE_FLAP;
        float best = 0, miss = Float.MAX_VALUE;
        for (float t = 0; t < 0.5F; t += 1 / 60.0F) {
            float d = Math.abs(angle(curve, t) - at);
            if (d < miss) {
                miss = d;
                best = t;
            }
        }
        return best;
    }
}
