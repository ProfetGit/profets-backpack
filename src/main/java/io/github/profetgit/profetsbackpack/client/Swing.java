package io.github.profetgit.profetsbackpack.client;

import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

/**
 * One wearer's bag: damped springs for pitch (away from the back), roll (side to side), drop (down the back) and the
 * flap, stepped by real frame time and pushed by how the wearer speeds up, stops, turns, walks and lands.
 */
public final class Swing {
    private static final Map<LivingEntity, Swing> ALL = new WeakHashMap<>();
    private static final float STEP = 1.0F / 120.0F;

    public float pitch, roll, drop, flap;
    private float vPitch, vRoll, vDrop, vFlap;
    private float forward, side, up, aForward, aSide, aUp, turn, lastYaw;
    private int tick = -1;
    private long time;

    public static Swing of(LivingEntity entity) {
        Swing swing = ALL.computeIfAbsent(entity, e -> new Swing());
        swing.update(entity);
        return swing;
    }

    private void update(LivingEntity entity) {
        Tune.reload();
        if (entity.tickCount != tick) {
            boolean fresh = tick < 0 || entity.tickCount - tick > 5;
            tick = entity.tickCount;
            double dx = entity.getX() - entity.xo, dz = entity.getZ() - entity.zo;
            float yaw = entity.yBodyRot * Mth.DEG_TO_RAD;
            float f = (float) (-Mth.sin(yaw) * dx + Mth.cos(yaw) * dz);
            float s = (float) (-Mth.cos(yaw) * dx - Mth.sin(yaw) * dz);
            float u = entity.onGround() ? 0.0F : (float) (entity.getY() - entity.yo);
            // a teleport is not a push
            if (fresh || dx * dx + dz * dz > 16) {
                forward = f;
                side = s;
                up = u;
                lastYaw = entity.yBodyRot;
            }
            aForward = f - forward;
            aSide = s - side;
            aUp = u - up;
            turn = Mth.wrapDegrees(entity.yBodyRot - lastYaw) * Mth.DEG_TO_RAD;
            forward = f;
            side = s;
            up = u;
            lastYaw = entity.yBodyRot;
        }

        long now = System.nanoTime();
        float dt = time == 0 ? 0 : Math.min(0.1F, (now - time) / 1.0e9F);
        time = now;

        float gait = Math.min(1.0F, entity.walkAnimation.speed());
        float step = entity.walkAnimation.position() * 0.6662F;
        // at rest it hangs a touch off the back, so a sudden stop has room to slap it in
        float trail = 0.05F + Math.clamp(forward * 2.0F, 0.0F, 0.55F) * Tune.swing;
        float stepDrop = Math.abs(Mth.sin(step)) * gait * 1.6F * Tune.bounce;
        float stepRoll = Mth.sin(step) * gait * 0.17F * Tune.swing;

        while (dt > 0) {
            float h = Math.min(STEP, dt);
            dt -= h;
            // the accelerations are per tick, so they act for a tick's worth of time (x 20)
            vPitch += h * (-Tune.stiffness * (pitch - trail) - Tune.damping * vPitch + (aForward * 24 + Math.abs(aUp) * 7) * 20 * Tune.swing);
            vRoll += h * (-Tune.stiffness * (roll - stepRoll) - Tune.damping * vRoll + (aSide * 24 + turn * 10) * 20 * Tune.swing);
            vDrop += h * (-Tune.stiffness * 1.5F * (drop - stepDrop) - Tune.damping * 1.2F * vDrop + aUp * 20 * 80 * Tune.bounce);
            vFlap += h * (-Tune.stiffness * 1.8F * flap - Tune.damping * vFlap + Math.max(0, aUp) * 20 * 45 * Tune.bounce
                + Math.max(0, -vDrop) * 1.5F * Tune.bounce);
            pitch += h * vPitch;
            roll += h * vRoll;
            drop += h * vDrop;
            flap += h * vFlap;
            // the back stops it going in, the straps stop it flying off
            if (pitch < 0) {
                pitch = 0;
                vPitch = -vPitch * 0.55F;
            }
            if (pitch > 0.85F) {
                pitch = 0.85F;
                vPitch = 0;
            }
            roll = Math.clamp(roll, -0.45F, 0.45F);
            drop = Math.clamp(drop, -3.0F, 2.5F);
            if (flap < 0) {
                flap = 0;
                vFlap = -vFlap * 0.4F;
            }
            flap = Math.min(flap, 0.9F);
        }
    }
}
