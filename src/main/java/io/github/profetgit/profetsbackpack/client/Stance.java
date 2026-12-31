package io.github.profetgit.profetsbackpack.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelPart;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * How a player stands in the picture being drawn: where the drawing of them began, before the game and any animation mod
 * turned the body. Seen from there, the body's pose is in the world's own directions, in the world, the inventory's
 * portrait and a shader pack's shadows alike.
 */
public final class Stance {
    /** A portrait is drawn many times bigger than life. */
    private static final float PORTRAIT = 2;
    private static final Matrix4f BASE = new Matrix4f();
    private static Object who;

    private Stance() {}

    /** The game starts to draw {@code player}, its picture or the player itself. */
    public static void begin(Object player, PoseStack pose) {
        who = player;
        BASE.set(pose.last().pose());
    }

    /** Where the drawing of {@code player} began, or null when something else drew them. */
    public static Matrix4f base(Object player) {
        return who == player ? BASE : null;
    }

    static boolean portrait(Matrix4f base) {
        return base.transformDirection(new Vector3f(0, 1, 0)).length() > PORTRAIT;
    }

    /** An arm's middle line, from shoulder to hand, in the torso's own frame. */
    public static Vector3f[] arm(ModelPart body, ModelPart leftArm) {
        PoseStack torso = new PoseStack(), arm = new PoseStack();
        body.translateAndRotate(torso);
        leftArm.translateAndRotate(arm);
        Matrix4f m = new Matrix4f(torso.last().pose()).invertAffine().mul(arm.last().pose());
        return new Vector3f[] {m.transformPosition(new Vector3f(1, -2, 0).div(16)), m.transformPosition(new Vector3f(1, 10, 0).div(16))};
    }
}
