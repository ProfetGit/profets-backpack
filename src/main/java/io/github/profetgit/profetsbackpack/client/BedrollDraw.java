package io.github.profetgit.profetsbackpack.client;

import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.profetgit.profetsbackpack.bag.BagBlock;
import io.github.profetgit.profetsbackpack.bag.BagBlockEntity;
import io.github.profetgit.profetsbackpack.bag.Bedroll;
import io.github.profetgit.profetsbackpack.bag.Tier;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.util.Mth;

/**
 * The bedroll on the ground beside a bag: the bundle hops down, rolls out into a mat with a cover, and the cover fills
 * when someone lies in it. All in pixels, +z away from the bag. Texture areas: dev/art/bedroll.
 */
public final class BedrollDraw {
    /** On a player's render state: lies under a cover, so only the head shows. */
    public static final RenderStateDataKey<Boolean> COVERED = RenderStateDataKey.create(() -> "profets_backpack:covered");
    /** The cover is a little wider than the mat when someone is in it, so arms stay inside. */
    private static final float WIDER = 0.5F;
    private static final float LONG = 33, HALF = 8, MAT = 2, COVER = 10, FLAT = 1.5F, FULL = 5;
    private static final float THICK = 3.2F, THIN = 1.3F;
    /** Ticks: the hop down, rolled out flat, and the whole way back. */
    private static final float HOP = 3, FLAT_AT = Bedroll.OUT_TICKS - 1, BACK = 11;

    private BedrollDraw() {}

    static final class Look {
        boolean shown;
        /** How far out (0 to 1), how far down the bundle has hopped, how full the cover is. */
        float out, hop, full, yaw, start, top;
        Tier tier = Tier.LEATHER;
    }

    static void read(BagBlockEntity bag, Look look, float partial) {
        look.shown = false;
        if (bag.mat() == null) return;
        float t = bag.getLevel().getGameTime() - bag.matAt() + partial;
        look.full = 0;
        if (bag.matOut()) {
            look.hop = Math.clamp(t / HOP, 0.0F, 1.0F);
            float u = Math.clamp((t - HOP) / (FLAT_AT - HOP), 0.0F, 1.0F);
            look.out = 1 - (1 - u) * (1 - u);
            if (bag.getBlockState().getValue(BagBlock.OCCUPIED)) {
                // at once over the body, then it puffs up and settles
                float in = Math.max(0, t - Bedroll.OUT_TICKS);
                look.full = 1 + 0.35F * (float) Math.exp(-in * 0.35F) * Mth.cos(in * 0.8F + 1.2F) + 0.05F * Mth.sin(t * 0.08F);
            }
        } else {
            if (t < 0 || t >= BACK) return;
            float u = Math.clamp(t / (BACK - HOP), 0.0F, 1.0F);
            look.out = 1 - u * u;
            look.hop = 1 - Math.clamp((t - BACK + HOP) / HOP, 0.0F, 1.0F);
        }
        look.shown = true;
        look.tier = bag.tier();
        look.yaw = bag.mat().toYRot();
        look.start = bag.matStart();
        look.top = bag.tier().dims.top / 2 * Tier.SIZE - 2 * THICK;
    }

    static void draw(SubmitNodeCollector out, PoseStack pose, Look look, int light) {
        pose.pushPose();
        pose.translate(0.5F, 0, 0.5F);
        pose.rotateDegrees(Axis.YP, -look.yaw);
        pose.scale(1 / 16.0F, 1 / 16.0F, 1 / 16.0F);
        // copied: the look may be read again before this is drawn
        float reach = look.out * LONG, a = look.start, hop = look.hop, full = look.full, top = look.top;
        boolean flat = look.out > 0.999F;
        BagDraw.quads(out, pose, BagDraw.bedroll(look.tier), light, q -> {
            if (reach > 0.01F) mat(q, a, reach);
            if (reach > COVER) cover(q, a, reach, FLAT + (FULL - FLAT) * full, HALF + WIDER * Math.min(1, full));
            if (!flat) bundle(q, a * hop + reach, (1 - hop * hop) * top, THIN + (THICK - THIN) * Mth.sqrt(1 - reach / LONG), reach);
        });
        pose.popPose();
    }

    private static void mat(BagDraw.Quads q, float a, float reach) {
        float b = a + reach;
        q.quad(-HALF, MAT, a, 0, 0, HALF, MAT, a, 16, 0, HALF, MAT, b, 16, reach, -HALF, MAT, b, 0, reach, 0, 1, 0);
        side(q, HALF, a, b, 0, MAT, 16, 18, 0, reach);
        end(q, HALF, b, 0, MAT, 0, 34, 1);
        end(q, HALF, a, 0, MAT, 0, 36, -1);
    }

    private static void cover(BagDraw.Quads q, float a, float reach, float high, float half) {
        float c = a + COVER, b = a + reach, top = MAT + high, v = reach - COVER;
        q.quad(-half, top, c, 20, 0, half, top, c, 36, 0, half, top, b, 36, v, -half, top, b, 20, v, 0, 1, 0);
        side(q, half, c, b, MAT, high, 36, 41, 0, v);
        end(q, half, b, MAT, high, 16, 34, 1);
        end(q, half, c, MAT, high, 16, 39, -1);
    }

    /** Both long sides, {@code high} pixels of their texture from its upper edge down. */
    private static void side(BagDraw.Quads q, float half, float a, float b, float y, float high, float left, float right, float v0, float v1) {
        q.quad(-half, y + high, a, left, v0, -half, y + high, b, left, v1, -half, y, b, left + high, v1, -half, y, a, left + high, v0, -1, 0, 0);
        q.quad(half, y + high, b, right, v1, half, y + high, a, right, v0, half, y, a, right + high, v0, half, y, b, right + high, v1, 1, 0, 0);
    }

    private static void end(BagDraw.Quads q, float half, float z, float y, float high, float u, float v, int way) {
        float w = half * way;
        q.quad(-w, y + high, z, u, v, w, y + high, z, u + 16, v, w, y, z, u + 16, v + high, -w, y, z, u, v + high, 0, 0, way);
    }

    /** The rolled part: eight flat sides that turn as it runs out. */
    private static void bundle(BagDraw.Quads q, float z, float y, float r, float gone) {
        float turn = gone / r, cy = y + r;
        for (int i = 0; i < 8; i++) {
            float p = turn + i * Mth.PI / 4, n = p + Mth.PI / 4, m = p + Mth.PI / 8;
            float py = cy + r * Mth.cos(p), pz = z + r * Mth.sin(p), ny = cy + r * Mth.cos(n), nz = z + r * Mth.sin(n);
            float v = 44 + i % 2 * 3;
            q.quad(-HALF, py, pz, 0, v, HALF, py, pz, 16, v, HALF, ny, nz, 16, v + 3, -HALF, ny, nz, 0, v + 3, 0, Mth.cos(m), Mth.sin(m));
            float pu = 19 + 3 * Mth.sin(p), pv = 47 - 3 * Mth.cos(p), nu = 19 + 3 * Mth.sin(n), nv = 47 - 3 * Mth.cos(n);
            q.quad(HALF, cy, z, 19, 47, HALF, ny, nz, nu, nv, HALF, py, pz, pu, pv, HALF, cy, z, 19, 47, 1, 0, 0);
            q.quad(-HALF, cy, z, 19, 47, -HALF, py, pz, pu, pv, -HALF, ny, nz, nu, nv, -HALF, cy, z, 19, 47, -1, 0, 0);
        }
    }
}
