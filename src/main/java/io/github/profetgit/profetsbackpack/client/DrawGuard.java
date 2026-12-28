package io.github.profetgit.profetsbackpack.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.profetgit.profetsbackpack.ProfetsBackpack;
import java.util.HashSet;
import java.util.Set;

/**
 * A bag that cannot be drawn must not take the screen or the game down. A pose left behind (something threw, or was cut
 * short, and somebody further out swallowed it) empties the inventory and ends in "Pose stack not empty", so whatever
 * happens inside, the pose goes back to where it was and the cause is logged once.
 */
public final class DrawGuard {
    private static final Set<String> SEEN = new HashSet<>();

    private DrawGuard() {}

    public static void draw(PoseStack pose, String what, Runnable drawing) {
        PoseStack.Pose mark = pose.last();
        Throwable failed = null;
        try {
            drawing.run();
        } catch (RuntimeException | LinkageError e) {
            failed = e;
        }
        boolean left = pose.last() != mark;
        for (int i = 0; i < 64 && pose.last() != mark; i++) pose.popPose();
        if (failed == null && !left) return;
        StackTraceElement[] trace = failed == null ? new StackTraceElement[0] : failed.getStackTrace();
        String cause = what + (failed == null ? "" : failed.getClass().getName() + (trace.length == 0 ? "" : trace[0]));
        if (!SEEN.add(cause)) return;
        if (failed == null) ProfetsBackpack.LOG.error("could not draw the backpack: {} left the drawing position changed", what);
        else ProfetsBackpack.LOG.error("could not draw the backpack: {} failed", what, failed);
    }
}
