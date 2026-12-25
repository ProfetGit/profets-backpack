package io.github.profetgit.profetsbackpack.client.moves;

import io.github.profetgit.profetsbackpack.bag.BagItem;
import io.github.profetgit.profetsbackpack.bag.BagMovePayload;
import io.github.profetgit.profetsbackpack.bag.Tier;
import io.github.profetgit.profetsbackpack.client.CarriedDraw;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;

/** One player setting a bag down or taking it up, as it is shown. The bag itself has moved already. */
public final class Move {
    public final boolean up;
    public final int entity;
    public final BlockPos pos;
    public final float yaw;
    public final ItemStack bag;
    public final Tier tier;
    /** A left-handed player does it the other way round. */
    final boolean left;
    /** False: only its sounds. */
    final boolean visual;
    final double start;
    /** Bigger bags are heavier: everything takes this much longer. */
    final float slow;
    final CarriedDraw.Hang hang = new CarriedDraw.Hang();
    /** When something else happened to the bag (it was opened, say): it gets to its place at once. */
    float rushed = -1;
    int beats;
    boolean landed, handedOver;
    /** In your own view: the spot was out of reach when it began, so the bag flies. */
    Boolean flies;
    long drawn = -1, age;

    Move(BagMovePayload message, boolean left, boolean visual, double start) {
        up = message.up();
        entity = message.entity();
        pos = message.pos();
        yaw = message.yaw();
        bag = message.bag();
        tier = bag.getItem() instanceof BagItem item ? item.tier() : Tier.LEATHER;
        this.left = left;
        this.visual = visual;
        this.start = start;
        slow = switch (tier) { case LEATHER -> 1.0F; case IRON -> 1.08F; case NETHERITE -> 1.18F; };
    }

    /** When the carried bag becomes the one on the ground or the one on the back. */
    float handOver() {
        return up ? Clips.UP_END : Clips.DOWN_END;
    }

    float length() {
        return up ? Clips.UP_LENGTH : Clips.DOWN_LENGTH;
    }

    /** Seconds into the move, on a leather bag's clock. */
    float time() {
        return Moves.frozen >= 0 ? Moves.frozen : (float) ((Moves.now() - start) / 20 / slow);
    }

    boolean carrying() {
        float t = time();
        return visual && t < handOver() && (rushed < 0 || t < rushed + Clips.RUSH);
    }

    /** 1 while nothing cuts it short, falling to 0 as it is cut. */
    float hold(float t) {
        return rushed < 0 ? 1 : Math.clamp(1 - (t - rushed) / Clips.RUSH, 0, 1);
    }

    /** A cut move: the bag runs from where it is to where it ends. */
    void blend(Matrix4f bag, Matrix4f end, float t) {
        float k = 1 - hold(t);
        if (k > 0) bag.lerp(end, k);
    }
}
