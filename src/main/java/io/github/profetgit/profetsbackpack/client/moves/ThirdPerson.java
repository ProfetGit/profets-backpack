package io.github.profetgit.profetsbackpack.client.moves;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.profetgit.profetsbackpack.client.CarriedDraw;
import io.github.profetgit.profetsbackpack.client.DrawnState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** A move seen from outside: the body leans and turns, the arms reach for the bag, the bag goes between back and ground. */
public final class ThirdPerson {
    /** The player renderer draws its model this much smaller. */
    private static final float SIZE = 0.9375F;

    private ThirdPerson() {}

    /** Notes on the picture of a player what move it is in. */
    public static void extract(Avatar entity, AvatarRenderState state, float partial) {
        DrawnState drawn = (DrawnState) state;
        drawn.profets_backpack$move(null);
        // the inventory's portrait is taken at exactly 1 and stands somewhere else than the world
        Move move = partial == 1.0F ? null : Moves.of(entity.getId());
        if (move == null) return;
        float t = move.time();
        Vec3 feet = entity.getPosition(partial);
        if (state.isCrouching) feet = feet.add(0, state.scale * -2.0 / 16, 0);
        Matrix4f model = new Matrix4f().scale(state.scale).rotateY((float) Math.toRadians(180 - state.bodyRot)).scale(-1, -1, 1)
            .scale(SIZE).translate(0, -1.501F, 0);
        Matrix4f ground = new Matrix4f(model).invert()
            .translate((float) (move.pos.getX() - feet.x), (float) (move.pos.getY() - feet.y), (float) (move.pos.getZ() - feet.z))
            .mul(CarriedDraw.ground(move.tier, move.yaw));
        Vector3f spot = ground.transformPosition(CarriedDraw.middle(move.tier));
        drawn.profets_backpack$move(new Shown(move, t, model, feet, ground, Math.hypot(spot.x, spot.z) > 1.9, state.walkAnimationSpeed));
    }

    /** After the game has posed a humanoid: the body, then the bag, then the arms to it. */
    public static void pose(HumanoidModel<?> model, HumanoidRenderState state) {
        if (!(state instanceof AvatarRenderState avatar) || !(((DrawnState) state).profets_backpack$move() instanceof Shown shown)) return;
        Move move = shown.move;
        float t = shown.t, mirror = move.left ? -1 : 1;
        if (t >= move.length()) return;
        float bend = (move.up ? Clips.UP_BEND : shown.far ? Clips.DOWN_BEND_FAR : Clips.DOWN_BEND).at(t);
        float twist = (move.up ? Clips.UP_TWIST : Clips.DOWN_TWIST).at(t) * mirror;
        float dip = (move.up ? Clips.UP_DIP : Clips.DOWN_DIP).at(t);
        float hold = move.rushed < 0 ? 1 : Math.clamp(1 - (t - move.rushed) / (Clips.RUSH * 2), 0, 1);
        bend *= hold;
        twist *= hold;
        dip *= hold;

        // the hips stay over the feet, so leaning moves the neck ahead and down, and on down until no corner of the
        // tilted chest lifts off the legs; a hop takes the legs along
        Vector3f neck = new Vector3f(model.body.x, model.body.y, model.body.z);
        Vector3f shift = new Vector3f(0, 12 * (1 - (float) Math.cos(bend)) + 2 * Math.abs((float) Math.sin(bend)) + dip, -4.5F * (float) Math.sin(bend));
        Quaternionf lean = new Quaternionf().rotationZYX(0, twist, bend);
        for (ModelPart arm : new ModelPart[] {model.rightArm, model.leftArm}) {
            Vector3f at = lean.transform(new Vector3f(arm.x, arm.y, arm.z).sub(neck)).add(neck).add(shift);
            arm.setPos(at.x, at.y, at.z);
            turn(arm, new Quaternionf(lean).mul(rotation(arm)));
        }
        model.body.x += shift.x;
        model.body.y += shift.y;
        model.body.z += shift.z;
        model.body.xRot += bend;
        model.body.yRot += twist;
        model.head.y += shift.y;
        model.head.z += shift.z;

        float still = Math.clamp(1 - shown.walking * 2.5F, 0, 1);
        float step = (Math.max(0, bend) / 0.75F + Math.max(0, dip) * 0.3F) * still;
        model.rightLeg.z += 7.5F * (float) Math.sin(bend) * (state.isCrouching ? 0.3F : 1);
        model.leftLeg.z += 7.5F * (float) Math.sin(bend) * (state.isCrouching ? 0.3F : 1);
        model.rightLeg.y += Math.min(0, dip);
        model.leftLeg.y += Math.min(0, dip);
        model.rightLeg.xRot += -0.22F * step * mirror;
        model.leftLeg.xRot += 0.18F * step * mirror;
        model.rightLeg.zRot += 0.05F * step;
        model.leftLeg.zRot -= 0.05F * step;

        // the bag
        PoseStack at = new PoseStack();
        model.body.translateAndRotate(at);
        CarriedDraw.seat(at, avatar.chestEquipment);
        Matrix4f worn = new Matrix4f(at.last().pose());
        float end = move.handOver();
        float[][] path = move.up ? Clips.UP_PATH : Clips.DOWN_PATH;
        Matrix4f ground = shown.ground;
        if (shown.far) path = far(move, ground, path);
        Matrix4f from = move.up ? ground : worn, to = move.up ? worn : ground;
        shown.bag.set(Path.at(Math.min(t, end), move.up ? 0.12F : 0, end, from, to, move.tier, path, 1 / 16.0F, mirror, true));
        move.blend(shown.bag, to, t);
        shown.posed = true;
        if (t < end) {
            float size = shown.bag.getScale(new Vector3f()).x, a = from.getScale(new Vector3f()).x, b = to.getScale(new Vector3f()).x;
            Shown.sizeError = Math.max(Shown.sizeError, Math.max(Math.min(a, b) / size, size / Math.max(a, b)) - 1);
        }

        // the head follows the bag
        float look = (move.up ? Clips.UP_LOOK : Clips.DOWN_LOOK).at(t) * hold;
        Vector3f target = (move.up ? ground : shown.bag).transformPosition(CarriedDraw.middle(move.tier)).mul(16);
        float dx = target.x - model.head.x, dy = target.y - (model.head.y - 4), dz = target.z - model.head.z;
        float pitch = (float) Math.clamp(Math.atan2(dy, Math.hypot(dx, dz)), -0.4, 0.95);
        float yaw = (float) Math.clamp(Math.atan2(-dx, -dz), -0.9, 0.9);
        model.head.xRot += (pitch - model.head.xRot) * look;
        model.head.yRot += (yaw - model.head.yRot) * look;

        // the arms
        boolean slim = avatar.skin.model() == PlayerModelType.SLIM;
        Matrix4f torso = new Matrix4f().translation(model.body.x, model.body.y, model.body.z).rotateZYX(0, twist, bend);
        for (boolean right : new boolean[] {true, false}) {
            ModelPart arm = right ? model.rightArm : model.leftArm;
            boolean lead = right != move.left;
            float side = right ? -1 : 1;
            float[][] track = move.up ? lead ? Clips.UP_LEAD : Clips.UP_OFF : lead ? Clips.DOWN_LEAD : Clips.DOWN_OFF;
            Hands.Aim aim = Hands.aim(track, t, shown.bag, move.tier, side,
                (key, kind) -> torso.transformPosition(new Vector3f(side * key[3], key[4], key[5])).div(16));
            float weight = aim.weight * hold;
            if (weight <= 0) continue;
            Vector3f grip = aim.at.mul(16, new Vector3f());
            Vector3f hand = new Vector3f(side * (slim ? 0.5F : 1), 9, 0);
            Vector3f pivot = new Vector3f(arm.x, arm.y, arm.z);
            Vector3f way = grip.sub(pivot, new Vector3f());
            float far = way.length();
            way.normalize();
            // the arm is rigid: the shoulder gives a little so the hand lands on the grip
            float give = Math.clamp(far - hand.length(), -3.0F, 5.5F);
            pivot.fma(give * weight, way);
            Quaternionf reach = new Quaternionf().rotationTo(0, 1, 0, way.x, way.y, way.z)
                .mul(new Quaternionf().rotationTo(hand.x, hand.y, hand.z, 0, 1, 0));
            Quaternionf q = rotation(arm).slerp(reach, weight);
            arm.setPos(pivot.x, pivot.y, pivot.z);
            turn(arm, q);
            // a tossed bag has left the hands
            boolean tossed = shown.far && (move.up ? t < 0.3F : t > 0.32F);
            if (aim.holding && weight >= 1 && !tossed) {
float off = q.transform(new Vector3f(hand)).add(pivot).distance(grip);
                if (off > Shown.handError) {
                    Shown.handError = off;
                    Shown.handErrorAt = t;
                }
            }
        }
    }

    /** A spot out of reach: the bag is tossed there, or comes flying, in an arc. */
    private static float[][] far(Move move, Matrix4f ground, float[][] near) {
        Vector3f spot = ground.transformPosition(CarriedDraw.middle(move.tier)).mul(16);
        if (move.up) {
            float[] arc = {0.20F, spot.x * 0.55F, Math.min(spot.y, 10) - 9, spot.z * 0.55F, 0, -20, 0};
            return new float[][] {arc, {0.29F, 0, 9, -11, -5, 8, 0}, near[1], near[2]};
        }
        float[] arc = {0.45F, spot.x * 0.55F, Math.min(spot.y, 12) - 10, spot.z * 0.55F, 0, -18, 0};
        return new float[][] {near[0], near[1], {0.30F, -4, 9.5F, -9, -28, 6, 4}, {0.35F, -1, 9, -11, -5, -8, 0}, arc};
    }

    private static Quaternionf rotation(ModelPart part) {
        return new Quaternionf().rotationZYX(part.zRot, part.yRot, part.xRot);
    }

    private static void turn(ModelPart part, Quaternionf q) {
        Vector3f angles = q.getEulerAnglesZYX(new Vector3f());
        part.xRot = angles.x;
        part.yRot = angles.y;
        part.zRot = angles.z;
    }

    /** Draws the carried bag, from the bag layer's place. False when this picture carries none. */
    public static boolean bag(SubmitNodeCollector out, PoseStack pose, AvatarRenderState state, int light) {
        if (!(((DrawnState) state).profets_backpack$move() instanceof Shown shown) || !shown.posed) return false;
        Move move = shown.move;
        if (!(Minecraft.getInstance().level.getEntity(state.id) instanceof Player player)) return false;
        float t = shown.t;
        boolean carrying = t < move.handOver() && (move.rushed < 0 || t < move.rushed + Clips.RUSH);
        if (!carrying) {
            if (move.up && !move.handedOver) {
                move.handedOver = true;
                move.hang.onto(player);
            }
            return false;
        }
        move.drawn = Moves.frameNumber();
        Matrix4f whole = new Matrix4f(shown.model).mul(shown.bag);
        Vector3f hook = whole.transformPosition(CarriedDraw.hook(move.tier));
        move.hang.update(shown.feet.add(hook.x, hook.y, hook.z), whole.transformDirection(new Vector3f(1, 0, 0)), Moves.now());
        whole.transformPosition(CarriedDraw.middle(move.tier), Shown.lastCarried);
        pose.pushPose();
        pose.mulPose(shown.bag);
        CarriedDraw.carriedDraws++;
        CarriedDraw.draw(out, pose, move.bag, move.tier, (move.up ? Clips.UP_SHAPE : Clips.DOWN_SHAPE).at(t),
            (move.up ? Clips.UP_TONGUE : Clips.DOWN_TONGUE).at(t), move.hang, light, state.outlineColor);
        pose.popPose();
        return true;
    }
}
