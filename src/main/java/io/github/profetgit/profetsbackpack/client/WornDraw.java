package io.github.profetgit.profetsbackpack.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.profetgit.profetsbackpack.bag.Bags;
import io.github.profetgit.profetsbackpack.bag.Tier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
//? if >=1.21 {
import net.minecraft.core.component.DataComponents;
//?}
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** A bag on somebody's back, the same on every version: the layers that hang it on players and armour stands call this. */
public final class WornDraw {
    /** The torso's back face sits at z = 2; the jacket layer at 2.25 and chestplate at 3 (pixels). A hair of air beyond. */
    private static final float BACK_JACKET = 2.3F, BACK_ARMOUR = 3.05F, FRONT_JACKET = 2.5F, FRONT_ARMOUR = 3.25F;
    /** Half the torso's width that the straps must clear at the sides, in the same pixels. */
    private static final float SIDE_JACKET = 4.3F, SIDE_ARMOUR = 4.9F;
    /** The models are drawn for a shoulder 23 units above the ground: with this anchor it is the wearer's shoulder. */
    private static final float ANCHOR = 11.25F;
    /** The shoulder above the anchor, in model units. */
    private static final float SHOULDER = 23;
    /** Pixels the bag sits above hanging from the shoulders, so a running leg passes under it. */
    private static final float RAISE = 2;
    /** How far from the middle of the roll a parrot stands, in model units. */
    private static final float PERCH = 4;
    /** Blocks the lantern may swing ahead of its hook before it meets the back of the arm. */
    private static final double ARM_GAP = 0.09;

    /** The shoulder bar is thinner than a torso: pixels to its back and front. */
    private static final float BACK_WOOD = 1.6F, FRONT_WOOD = 1.8F;

    private WornDraw() {}

    /** The bag on an armour stand, everything on it hanging still. */
    public static void stand(SubmitNodeCollector out, PoseStack pose, ItemStack worn, Tier tier, ItemStack chest, int light, int outline) {
        RenderType type = BagDraw.type(tier, Bags.color(worn));
        BagModel model = BagDraw.model(tier);
        Fit fit = fit(chest, BACK_WOOD, FRONT_WOOD);
        seat(out, pose, model, type, fit, light, outline);
        ItemStack lantern = Bags.lantern(worn);
        if (!lantern.isEmpty()) {
            pose.pushPose();
            pose.translate(-model.lanternX() / 16.0F, -model.lanternY() / 16.0F, model.lanternZ() / 16.0F);
            LanternDraw.draw(out, pose, lantern, 0.0F, 0.0F, 0.0F, 0.0F, light, outline);
            pose.popPose();
        }
        ToolDraw.draw(out, pose, tier, type, Bags.tool(worn), light, outline);
        BagDraw.body(out, pose, tier, type, !lantern.isEmpty(), false, true, 0.0F, 0.0F, light, outline);
    }

    /** The bag with straps, lantern and tool, for a pose that stands at the torso. Leaves the pose where the bag is drawn. */
    public static void player(SubmitNodeCollector out, PoseStack pose, Player player, ItemStack worn, Tier tier, ItemStack chest,
                              float walkSpeed, float walkPos, int light, int outline) {
        RenderType type = BagDraw.type(tier, Bags.color(worn));
        ItemStack lantern = Bags.lantern(worn);
        BagModel model = BagDraw.model(tier);
        Fit fit = fit(chest, BACK_JACKET, FRONT_JACKET);
        float back = fit.back, anchorY = fit.anchorY, size = Tier.SIZE;

        seat(out, pose, model, type, fit, light, outline);
//? if >=26.1 {
        CarriedDraw.wornDrawn(pose);
//?}

        if (!lantern.isEmpty()) {
            // the hook tip in the world: left of the body, behind it, at the bag's height; asked of the player, not of the
            // state, which the inventory's portrait turns its own way
            float partial = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
            float turn = Mth.rotLerp(partial, player.yBodyRotO, player.yBodyRot);
            double yaw = Math.toRadians(turn);
            double unit = 0.5 * size / 16;
            double left = -model.lanternX() * unit, behind = back / 16 + (model.lanternZ() + 4) * unit;
            double down = (anchorY - RAISE - SHOULDER * 0.5) / 16 + (SHOULDER - model.lanternY()) * unit;
            Vec3 feet = player.getPosition(partial);
            Vec3 anchor = new Vec3(feet.x + Math.cos(yaw) * left + Math.sin(yaw) * behind,
                feet.y + player.getBbHeight() - 0.3 - down, feet.z + Math.sin(yaw) * left - Math.cos(yaw) * behind);
            double edge = (tier.dims.x1 + 3) * unit + 0.01;
            LanternSwing hang = LanternSwing.of(player);
            hang.update(anchor, turn, player.tickCount + partial, Math.min(1.0F, walkSpeed), walkPos * 0.6662F,
                left - edge, ARM_GAP * size);
            pose.pushPose();
            pose.translate(-model.lanternX() / 16.0F, -model.lanternY() / 16.0F, model.lanternZ() / 16.0F);
            LanternDraw.draw(out, pose, lantern, hang.a1, hang.b1, hang.a2, hang.b2, light, outline);
            pose.popPose();
        }

        ToolDraw.draw(out, pose, tier, type, Bags.tool(worn), light, outline);
        // the bag sits still on the back; only the lantern moves
        BagDraw.body(out, pose, tier, type, !lantern.isEmpty(), false, true, 0.0F, 0.0F, light, outline);
    }

    /** Moves from the bag to where a parrot stands on its roll, upright also when the wearer leans by {@code lean}. */
    public static void perch(PoseStack pose, Tier tier, boolean leftSide, float lean) {
        float middle = switch (tier) { case LEATHER -> 2.5F; case IRON -> 3; case NETHERITE -> 5; };
        pose.translate((leftSide ? PERCH : -PERCH) / 16, -tier.dims.top / 16, middle / 16);
        float full = 1 / (0.5F * Tier.SIZE);
        pose.scale(full, full, full);
        pose.rotate(Axis.XP, -lean);
        // the model's feet are 24 pixels down and one forward
        pose.translate(0.0F, -1.5F, 1 / 16.0F);
    }

    public static Fit jacket(ItemStack chest) {
        return fit(chest, BACK_JACKET, FRONT_JACKET);
    }

    /** Where the bag meets the wearer, in body pixels: the back and front the straps go round, half the width, lift, height. */
    public record Fit(float back, float front, float side, float lift, float anchorY) {}

    public static Fit fit(ItemStack chest, float bareBack, float bareFront) {
//? if >=26.1 {
        boolean elytra = chest.has(DataComponents.GLIDER);
        boolean armour = !elytra && !chest.isEmpty() && chest.has(DataComponents.EQUIPPABLE);
//?} else {
/*        boolean elytra = chest.getItem() instanceof net.minecraft.world.item.ElytraItem;
        boolean armour = chest.getItem() instanceof net.minecraft.world.item.ArmorItem;
*///?}
        return armour ? new Fit(BACK_ARMOUR, FRONT_ARMOUR, SIDE_ARMOUR, -1.9F, ANCHOR)
            : new Fit(bareBack, bareFront, SIDE_JACKET, -0.25F, ANCHOR + (elytra ? 3 : 0));
    }

    /** From the torso's own place: draws the straps and moves to where the bag is drawn. */
    static void seat(SubmitNodeCollector out, PoseStack pose, BagModel model, RenderType type, Fit fit, int light, int outline) {
        // the bag's flat back face is at model z = -4 (2 pixels in front of the anchor)
        float anchorZ = fit.back + 2;
        // straps stretch front to back and sideways so they lie on the jacket or the chestplate
        float strapScale = ((-fit.front - anchorZ) * 2 + 4) / (model.webZ() + 4);
        float strapWide = fit.side * 2 / model.webX();
        pose.translate(0.0F, fit.anchorY / 16.0F, anchorZ / 16.0F);
        pose.scale(0.5F, 0.5F, 0.5F);

        pose.pushPose();
        pose.translate(0.0F, fit.lift / 16.0F, -4 / 16.0F);
        pose.scale(strapWide, 1.0F, strapScale);
        pose.translate(0.0F, 0.0F, 4 / 16.0F);
        BagDraw.part(out, pose, type, model.straps(), light, outline);
        pose.popPose();

        grow(pose);
    }

    /** The bag grows from the shoulders, its back face staying on the wearer. */
    private static void grow(PoseStack pose) {
        pose.translate(0.0F, -(SHOULDER + RAISE * 2) / 16.0F, -4 / 16.0F);
        pose.scale(Tier.SIZE, Tier.SIZE, Tier.SIZE);
        pose.translate(0.0F, SHOULDER / 16.0F, 4 / 16.0F);
    }

    /** {@link #seat} without the straps: from the torso's own place to the worn bag. */
    static void place(PoseStack pose, Fit fit) {
        pose.translate(0.0F, fit.anchorY / 16.0F, (fit.back + 2) / 16.0F);
        pose.scale(0.5F, 0.5F, 0.5F);
        grow(pose);
    }
}
