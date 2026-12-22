package io.github.profetgit.profetsbackpack.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.profetgit.profetsbackpack.bag.Tier;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * The lantern of a bag in the hand: it hangs straight down in the world however the hand turns the bag, and trails behind
 * the hook with the same calm springs as the worn one ({@link LanternSwing}). The hook's place comes from what is being
 * drawn, so arm, view and steps all move it. Both views draw in the world's own directions, relative to the camera.
 */
public final class HeldSwing {
    private static final Map<Player, HeldSwing> ALL = new WeakHashMap<>();
    private static final double STEP = 1.0 / 240.0, EASE = 0.12, TRAIL = 0.06, LAMP = 1.5;
    /** Blocks a second: faster is a changed view or a teleport, not a move. */
    private static final double JUMP = 45;
    private static final double MOST = 0.8;
    /** The inventory's portrait draws the player many times bigger, in directions of its own. */
    private static final float PORTRAIT = 2;

    private double vx, vz, gait, lax, laz, last;
    private boolean fresh = true;
    /** Lean of chain x, z and lamp x, z in the world, as sideways per down. */
    private final double[] lean = new double[4], speed = new double[4];
    private final float[] drawn = new float[4];

    /** Tests: the drawn angles (chain a, b, lamp a, b), or null when this player's held lantern was never drawn. */
    public static float[] probe(Player player) {
        HeldSwing s = ALL.get(player);
        return s == null ? null : s.drawn.clone();
    }

    /** Angles for {@link LanternDraw#draw}, for a pose standing at the hook. */
    static float[] angles(Player holder, PoseStack pose, Tier tier, BagModel model) {
        Minecraft mc = Minecraft.getInstance();
//? if >=1.21 {
        Matrix4f at = new Matrix4f(pose.last().pose());
//?} else {
/*        // here the pose is seen from the camera: turned back into the world's own directions
        var view = mc.gameRenderer.getMainCamera();
        Matrix4f at = new Matrix4f().rotationX((float) Math.toRadians(view.getXRot())).rotateY((float) Math.toRadians(view.getYRot() + 180)).invert().mul(pose.last().pose());
*///?}
        if (at.transformDirection(new Vector3f(0, 1, 0)).length() > PORTRAIT) return new float[4];
        HeldSwing s = ALL.computeIfAbsent(holder, p -> new HeldSwing());
        Vector3f hook = at.transformPosition(new Vector3f());
        Vec3 eye = mc.gameRenderer.mainCamera().position();
        s.update(eye.x + hook.x, eye.z + hook.z, holder.tickCount + mc.getDeltaTracker().getGameTimeDeltaPartialTick(false),
            Math.min(1.0F, holder.walkAnimation.speed(mc.getDeltaTracker().getGameTimeDeltaPartialTick(false))));
        double unit = 0.5 * Tier.SIZE / 16;
        double inward = -model.lanternX() * unit - (tier.dims.x1 + 3) * unit - 0.01;
        double in = Math.asin(Math.clamp(inward / LanternSwing.LENGTH, 0.05, 0.95));
        Matrix3f local = new Matrix3f(at).invert();
        float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        double wave = holder.walkAnimation.position(partial) * 0.6662 * 0.5, walk = s.gait * Tune.lanternSway;
        // across the view as well as along it: straight ahead it can't be seen from behind the hand
        double yaw = Math.toRadians(Mth.rotLerp(partial, holder.yBodyRotO, holder.yBodyRot) + 50);
        s.turn(local, 0, in, yaw, Math.sin(wave) * LanternSwing.STRIDE * walk);
        s.turn(local, 2, in, yaw, Math.sin(wave - LanternSwing.LATE) * LanternSwing.LAMP_STRIDE * walk);
        return s.drawn;
    }

    private void update(double x, double z, double ticks, double walking) {
        Tune.reload();
        double dt = (ticks - last) / 20;
        if (fresh || dt < 0 || dt > 1) {
            fresh = false;
            vx = vz = 0;
            gait = walking;
            java.util.Arrays.fill(lean, 0);
            java.util.Arrays.fill(speed, 0);
            dt = 0;
        } else if (dt < 1.0e-5) return; // drawn twice in this frame, or the game is paused
        double hx = dt == 0 ? 0 : (x - lax) / dt, hz = dt == 0 ? 0 : (z - laz) / dt;
        if (hx * hx + hz * hz > JUMP * JUMP) {
            hx = vx;
            hz = vz;
        }
        last = ticks;
        lax = x;
        laz = z;
        int n = (int) Math.ceil(dt / STEP);
        double h = n == 0 ? 0 : dt / n, ease = 1 - Math.exp(-h / EASE), gaitEase = 1 - Math.exp(-h / 0.18);
        double trail = TRAIL * Tune.lanternSway, pace = Tune.lanternPace, calm = Tune.lanternCalm;
        for (int i = 0; i < n; i++) {
            vx += (hx - vx) * ease;
            vz += (hz - vz) * ease;
            gait += (walking - gait) * gaitEase;
            spring(0, -vx * trail, pace, calm, h);
            spring(1, -vz * trail, pace, calm, h);
            spring(2, lean[0], pace * LAMP, calm, h);
            spring(3, lean[1], pace * LAMP, calm, h);
        }
    }

    private void spring(int i, double to, double pace, double calm, double h) {
        speed[i] += (pace * pace * (to - lean[i]) - 2 * calm * pace * speed[i]) * h;
        lean[i] += speed[i] * h;
    }

    /** From a lean in the world to the bag's own two angles, never through the bag. */
    private void turn(Matrix3f local, int i, double in, double yaw, double walk) {
        Vector3f down = local.transform(new Vector3f((float) (lean[i] + Math.sin(yaw) * walk), -1, (float) (lean[i + 1] - Math.cos(yaw) * walk))).normalize();
        drawn[i] = (float) LanternSwing.soft(Math.asin(Math.clamp(down.z, -1.0F, 1.0F)), MOST, MOST);
        drawn[i + 1] = (float) LanternSwing.soft(Math.atan2(-down.x, down.y), MOST, in);
    }
}
