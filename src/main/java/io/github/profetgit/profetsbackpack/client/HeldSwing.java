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
 * The lantern of a bag in the hand: it hangs straight down in the world however the hand turns the bag, by the same
 * {@link Pendulum} as the worn one. The hook's place comes from what is being drawn, so arm, view and steps all move it.
 * Both views draw in the world's own directions, relative to the camera.
 */
public final class HeldSwing {
    private static final Map<Player, HeldSwing> ALL = new WeakHashMap<>();
    private static final double MOST = 1.3;

    private final Pendulum hang = new Pendulum();
    private final float[] drawn = new float[5];
    private double gait, wave;

    /** Tests: the drawn angles (chain a, b, lamp a, b, twist), or null when this player's held lantern was never drawn. */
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
        HeldSwing s = ALL.computeIfAbsent(holder, p -> new HeldSwing());
        // the inventory's portrait has directions of its own: as it hangs in the world
        if (Stance.portrait(at)) return s.drawn;
        float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        double unit = 0.5 * Tier.SIZE / 16;
        double inward = -model.lanternX() * unit - (tier.dims.x1 + 3) * unit - 0.01;
        double yaw = Math.toRadians(Mth.rotLerp(partial, holder.yBodyRotO, holder.yBodyRot) + 50);
        // through its own eyes a player turns all of the view, arm and all
        boolean eyes = holder == mc.getCameraEntity() && mc.options.getCameraType().isFirstPerson();
        double facing = Math.toRadians(eyes ? holder.getViewYRot(partial) : Mth.rotLerp(partial, holder.yBodyRotO, holder.yBodyRot));
        s.hang.water = holder.isInWater();
        s.update(at, mc.gameRenderer.mainCamera().position(), holder.tickCount + partial, Math.min(1.0F, holder.walkAnimation.speed(partial)),
            holder.walkAnimation.position(partial) * 0.6662 * 0.5, yaw, facing, Math.asin(Math.clamp(inward / LanternSwing.LENGTH, 0.05, 0.95)));
        return s.drawn;
    }

    private void update(Matrix4f at, Vec3 eye, double ticks, double walking, double step, double yaw, double facing, double in) {
        hang.wall = in;
        Matrix3f frame = LanternSwing.frame(at);
        // across the view as well as along it: straight ahead it can't be seen from behind the hand
        Vector3f way = frame.transformTranspose(new Vector3f((float) Math.sin(yaw), 0, (float) -Math.cos(yaw)));
        double from = Math.abs(step - wave) > 1.5 ? step : wave;
        double[] now = {gait};
        if (!hang.update(eye.x + at.m30(), eye.y + at.m31(), eye.z + at.m32(), frame, ticks, facing, at.m30(), at.m32(), (lean, part, h) -> {
            now[0] += (walking - now[0]) * (1 - Math.exp(-h / 0.18));
            double pump = Math.sin(from + (step - from) * part) * now[0] * LanternSwing.STRIDE * Tune.lanternAmount;
            lean[0] += way.z * pump;
            lean[1] -= way.x * pump;
        })) return;
        gait = now[0];
        wave = step;
        for (int i = 0; i < 4; i += 2) {
            drawn[i] = (float) Pendulum.soft(hang.at[i], MOST, MOST);
            drawn[i + 1] = (float) Pendulum.soft(hang.at[i + 1], MOST, in);
        }
        drawn[4] = (float) hang.twist;
    }
}
