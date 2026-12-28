package io.github.profetgit.profetsbackpack.client.moves;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.profetgit.profetsbackpack.client.CarriedDraw;
import io.github.profetgit.profetsbackpack.client.StrapDraw;
import io.github.profetgit.profetsbackpack.platform.Platform;
import io.github.profetgit.profetsbackpack.platform.compat.FirstPersonBody;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState.HandRenderSelection;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.SwingAnimationType;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * A move seen through the player's own eyes. An empty hand of the game's becomes ours where it is and goes back there; hands
 * with something in them, or animated by another mod, sink and come back. Where another mod shows your own body, the move
 * is the body's alone: nothing is drawn over the view and the game's hands only sink.
 */
public final class FirstPerson {
    private static final float HAND = 9 / 16.0F;
    /** Where the strap comes from, on the right, and where its lower end waits; both out of the picture. */
    private static final Vector3f SHOULDER = new Vector3f(1.22F, 0.62F, -0.40F), LOOSE = new Vector3f(1.32F, 0.12F, -0.72F);
    private static final boolean ANIMATED = Platform.get().isModLoaded("punchy");
    /** Tests: the carried bag's middle before the eye, as it was drawn last. */
    public static final Vector3f lastCarried = new Vector3f();
    /** Tests: how far a hand was held back from where it is keyed; how much an arm was stretched; how big the bag was drawn. */
    public static float held, stretch, size;
    /** Tests: how often an arm of ours was drawn over the view. */
    public static int armDraws;
    private static long drawn = -1;

    private FirstPerson() {}

    /** How far the game's own hands are down, 0 to 1. */
    public static float sink() {
        Move move = move();
        if (move == null) return 0;
        float t = move.time();
        float sink = (move.up ? Clips.UP_SINK : Clips.DOWN_SINK).at(t);
        if (move.rushed >= 0) sink *= Math.clamp(1 - (t - move.rushed - Clips.RUSH) / 0.1F, 0, 1);
        return sink;
    }

    /** The game's own empty hand is drawn by us for as long as the move lasts. */
    public static boolean ours(PlayerRenderState player, FirstPersonHandsAndItemsRenderState hands) {
        return !ANIMATED && !FirstPersonBody.shown() && move() != null && player.avatarRenderState != null && !player.avatarRenderState.isInvisible
            && hands.mainHandItem.isEmpty() && hands.handRenderSelection != null && hands.handRenderSelection.renderMainHand;
    }

    private static Move move() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player == null || mc.getCameraEntity() != mc.player ? null : Moves.of(mc.player.getId());
    }

    public static void draw(PoseStack pose, SubmitNodeCollector out, PlayerRenderState player, FirstPersonHandsAndItemsRenderState hands, float partial) {
        Move move = move();
        AvatarRenderState state = player.avatarRenderState;
        // a shader pack has the hands drawn more than once a frame
        if (move == null || state == null || drawn == Moves.frameNumber() || FirstPersonBody.shown()) return;
        drawn = Moves.frameNumber();
        Minecraft mc = Minecraft.getInstance();
        Camera camera = mc.gameRenderer.mainCamera();
        float t = move.time(), mirror = move.left ? -1 : 1;
        float hold = move.rushed < 0 ? 1 : Math.clamp(1 - (t - move.rushed) / (Clips.RUSH * 2), 0, 1);
        float end = move.handOver();

        // the block's bag seen from the eye
        Matrix4f view = new Matrix4f().rotation(camera.rotation().conjugate(new org.joml.Quaternionf()));
        Vec3 eye = camera.position();
        Matrix4f ground = new Matrix4f(view).translate((float) (move.pos.getX() - eye.x), (float) (move.pos.getY() - eye.y), (float) (move.pos.getZ() - eye.z))
            .mul(CarriedDraw.ground(move.tier, move.yaw));
        Matrix4f behind = hand(move, Clips.BEHIND, mirror);
        Matrix4f from = move.up ? ground : behind, to = move.up ? behind : ground;

        // a wider bag is held further off
        float wide = 1 + ((move.tier.dims.x1 - move.tier.dims.x0) - 14) / 60;
        float[][] keys = move.up ? Clips.UP_VIEW : Clips.DOWN_VIEW;
        float[][] scaled = new float[keys.length][];
        for (int i = 0; i < keys.length; i++) {
            scaled[i] = keys[i].clone();
            scaled[i][3] *= wide;
        }
        Vector3f spot = ground.transformPosition(CarriedDraw.middle(move.tier));
        if (move.flies == null) move.flies = spot.length() > 1.9F;
        if (move.flies) scaled = far(move, spot, scaled);
        float leave = move.up ? 0.12F : 0;
        Matrix4f bag = Path.at(Math.min(t, end), leave, end, from, to, move.tier, scaled, 1, mirror, true);
        size = bag.getScale(new Vector3f()).x;
        float tilt = Clips.WRIST * tilt(Path.at(Math.clamp(t - Clips.WRIST_LATE, 0, end), leave, end, from, to, move.tier, scaled, 1, mirror, true));
        move.blend(bag, to, t);

        // the hand pass looks with its own field of view: near the ground, make the bag cover what the world's bag covers
        float match = (move.up ? Clips.UP_MATCH : Clips.DOWN_MATCH).at(t);
        if (!move.up && move.rushed >= 0) match = 1;
        float k = (float) (Math.tan(Math.toRadians(70) / 2) / Math.tan(Math.toRadians(camera.getFov()) / 2));
        float scale = 1 + (k - 1) * match;
        Matrix4f bob = new Matrix4f(view).mul(pose.last().pose());
        Matrix4f fit = new Matrix4f(bob).invert().scale(scale, scale, 1).mul(bob);
        bag.mulLocal(fit);

        int light = state.lightCoords;
        boolean carrying = t < end && (move.rushed < 0 || t < move.rushed + Clips.RUSH);
        if (carrying) {
            move.drawn = Moves.frameNumber();
            Vector3f hook = bag.transformPosition(CarriedDraw.hook(move.tier));
            Matrix4f back = new Matrix4f(view).invert();
            back.transformPosition(hook);
            move.hang.update(eye.add(hook.x, hook.y, hook.z), back.transformDirection(bag.transformDirection(new Vector3f(1, 0, 0))), Moves.now());
            bag.transformPosition(CarriedDraw.middle(move.tier), lastCarried);
            pose.pushPose();
            pose.mulPose(bag);
            CarriedDraw.carriedDraws++;
            CarriedDraw.draw(out, pose, move.bag, move.tier, (move.up ? Clips.UP_SHAPE : Clips.DOWN_SHAPE).at(t),
                (move.up ? Clips.UP_TONGUE : Clips.DOWN_TONGUE).at(t), move.hang, light, 0);
            pose.popPose();
        } else if (move.up && !move.handedOver) {
            move.handedOver = true;
            move.hang.onto(mc.player);
        }

        boolean ours = ours(player, hands);
        float aspect = (float) mc.getWindow().getWidth() / mc.getWindow().getHeight();
        AvatarRenderer<?> renderer = mc.getEntityRenderDispatcher().getRenderer(state);
        held = 0;
        stretch = 1;
        for (boolean right : new boolean[] {true, false}) {
            boolean lead = right != move.left;
            float side = right ? 1 : -1;
            float[][] track = move.up ? lead ? Clips.VIEW_UP_LEAD : Clips.VIEW_UP_OFF
                : move.flies ? lead ? Clips.VIEW_TOSS_LEAD : Clips.VIEW_TOSS_OFF : lead ? Clips.VIEW_DOWN_LEAD : Clips.VIEW_DOWN_OFF;
            float in = hold * (lead ? (move.up ? Clips.UP_LEAD_IN : Clips.DOWN_LEAD_IN).at(t) : 1);
            boolean game = lead && ours;
            if (in <= 0.001F && !game) continue;
            Fist fist = game ? resting(hands, state, partial, side) : hidden(side);
            fist.blend(Fist.at(track, t, bag, move.tier, side, tilt, move.flies ? Clips.FOLLOW : Clips.REACH), in);
            fist.reach(aspect);
            held = Math.max(held, fist.held);
            stretch = Math.max(stretch, fist.length);
            arm(out, pose, renderer, state, light, right, fist);
            float s = lead ? t : t - Clips.OFF_LATE;
            float strap = move.up ? Clips.UP_STRAPS.at(s) * hold : 0;
            if (strap > 0.001F) strap(out, pose, move, fist, strap, Clips.UP_SLACK.at(s), side, light);
        }
    }

    /** How far the bag leans to the left. */
    private static float tilt(Matrix4f bag) {
        Vector3f right = bag.transformDirection(new Vector3f(-1, 0, 0));
        return (float) Math.atan2(right.y, Math.hypot(right.x, right.z));
    }

    /** Where the game itself holds the empty main hand at this moment, with its swing and its lag behind the view. */
    private static Fist resting(FirstPersonHandsAndItemsRenderState hands, AvatarRenderState state, float partial, float side) {
        PoseStack pose = new PoseStack();
        pose.rotateDegrees(Axis.XP, (hands.viewXRot - hands.xBob) * 0.1F);
        pose.rotateDegrees(Axis.YP, (hands.viewYRot - hands.yBob) * 0.1F);
        float down = hands.mainHandSwapScale * (1 - Mth.lerp(partial, hands.oldMainHandHeight, hands.mainHandHeight));
        LivingEntity.SwingDescription swing = state.currentSwing;
        float hit = swing != null && swing.hand() == InteractionHand.MAIN_HAND && hands.attackHand == InteractionHand.MAIN_HAND
            && swing.animation().type() == SwingAnimationType.WHACK ? state.swingAnimation : 0;
        float root = Mth.sqrt(hit), pi = (float) Math.PI;
        pose.translate(side * (0.64F - 0.3F * Mth.sin(root * pi)), 0.4F * Mth.sin(root * pi * 2) - 0.6F - down * 0.6F, -0.4F * Mth.sin(hit * pi) - 0.72F);
        pose.rotateDegrees(Axis.YP, side * (45 + Mth.sin(root * pi) * 70));
        pose.rotateDegrees(Axis.ZP, side * Mth.sin(hit * hit * pi) * -20);
        pose.translate(-side, 3.6F, 3.5F);
        pose.rotateDegrees(Axis.ZP, side * 120);
        pose.rotateDegrees(Axis.XP, 200);
        pose.rotateDegrees(Axis.YP, side * -135);
        pose.translate(side * 5.6F, 0, 0);
        pose.translate(side * -5 / 16, 2 / 16.0F, 0);
        Matrix4f arm = new Matrix4f(pose.last().pose()).rotateZ(0.1F * side);
        Fist fist = new Fist();
        arm.transformPosition(handX(state, side), HAND, 0, fist.at);
        arm.getNormalizedRotation(fist.turn);
        return fist;
    }

    private static Fist hidden(float side) {
        Fist fist = new Fist();
        fist.at.set(0.68F * side, -1.0F, -0.85F);
        Fist.turn(50, 0, 40, side, fist.turn);
        return fist;
    }

    /** The middle of the fist, left or right of the arm's pivot. */
    private static float handX(AvatarRenderState state, float side) {
        return -side * (state.skin.model() == net.minecraft.world.entity.player.PlayerModelType.SLIM ? 0.5F : 1) / 16.0F;
    }

    private static void arm(SubmitNodeCollector out, PoseStack pose, AvatarRenderer<?> renderer, AvatarRenderState state, int light, boolean right, Fist fist) {
        float side = right ? 1 : -1;
        Matrix4f at = new Matrix4f().translation(fist.at).rotate(fist.turn)
            .scale(1, fist.length, 1)
            .translate(-handX(state, side), -HAND, 0)
            .rotateZ(-0.1F * side)
            .translate(5 * side / 16.0F, -2 / 16.0F, 0);
        armDraws++;
        pose.pushPose();
        pose.mulPose(at);
        var skin = state.skin.body().texturePath();
        if (right) renderer.submitRightHand(pose, out, light, skin, state.showRightSleeve);
        else renderer.submitLeftHand(pose, out, light, skin, state.showLeftSleeve);
        pose.popPose();
    }

    /** A shoulder strap from the fist up over the shoulder. {@code in}: 1 in the fist, 0 let go; {@code slack}: 0 pulled tight. */
    private static void strap(SubmitNodeCollector out, PoseStack pose, Move move, Fist fist, float in, float slack, float side, int light) {
        Vector3f high = new Vector3f(SHOULDER.x * side, SHOULDER.y, SHOULDER.z);
        Vector3f low = new Vector3f(LOOSE.x * side, LOOSE.y, LOOSE.z).lerp(fist.at, in);
        Vector3f bend = low.lerp(high, 0.45F, new Vector3f()).add(0.10F * slack * side, -0.22F * slack, 0);
        StrapDraw.draw(out, pose, move.bag, move.tier, low, bend, high, light);
    }

    private static Matrix4f hand(Move move, float[] key, float mirror) {
        Vector3f middle = CarriedDraw.middle(move.tier);
        float size = 0.5F * io.github.profetgit.profetsbackpack.bag.Tier.SIZE;
        return new Matrix4f().translation(key[1] * mirror, key[2], key[3])
            .rotateY((float) Math.toRadians(key[4] * mirror)).rotateX((float) Math.toRadians(key[5])).rotateZ((float) Math.toRadians(key[6] * mirror))
            .rotateZ((float) Math.PI).scale(size).translate(-middle.x, -middle.y, -middle.z);
    }

    /** A spot out of reach: the bag is tossed there, or comes flying, in an arc. */
    private static float[][] far(Move move, Vector3f spot, float[][] near) {
        float[] arc = {move.up ? 0.20F : 0.45F, spot.x * 0.55F, spot.y * 0.5F - 0.05F, spot.z * 0.6F, 0, move.up ? 14 : 27, 0};
        if (move.up) return new float[][] {arc, near[0], near[1], near[2]};
        return new float[][] {near[0], near[1], near[2], {0.35F, 0, -0.48F, -1.16F, 0, 4, 0}, arc};
    }
}
