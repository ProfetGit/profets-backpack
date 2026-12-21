package io.github.profetgit.profetsbackpack.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.profetgit.profetsbackpack.bag.BagItem;
import io.github.profetgit.profetsbackpack.bag.Bags;
import io.github.profetgit.profetsbackpack.bag.Tier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** The bag on a player's back. */
final class BagLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
    /** The torso's back face sits at z = 2; the jacket layer at 2.25 and chestplate at 3 (pixels). A hair of air beyond. */
    private static final float BACK_JACKET = 2.3F, BACK_ARMOUR = 3.05F, FRONT_JACKET = 2.3F, FRONT_ARMOUR = 3.05F;

    BagLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
        super(parent);
    }

    @Override
    public void submit(PoseStack pose, SubmitNodeCollector out, int light, AvatarRenderState state, float yRot, float xRot) {
        if (state.isInvisible || Minecraft.getInstance().level == null) return;
        if (!(Minecraft.getInstance().level.getEntity(state.id) instanceof Player player)) return;
        ItemStack worn = Bags.worn(player);
        if (!(worn.getItem() instanceof BagItem item)) return;
        Tier tier = item.tier();
        RenderType type = BagDraw.type(tier, Bags.color(worn));
        ItemStack lantern = Bags.lantern(worn);
        BagModel model = BagDraw.model(tier);
        boolean elytra = state.chestEquipment.has(DataComponents.GLIDER);
        boolean armour = !elytra && !state.chestEquipment.isEmpty() && state.chestEquipment.has(DataComponents.EQUIPPABLE);

        float back = armour ? BACK_ARMOUR : BACK_JACKET;
        float front = armour ? FRONT_ARMOUR : FRONT_JACKET;
        // body pixels; the bag's flat back face is at model z = -4 (2 pixels in front of the anchor)
        float anchorZ = back + 2;
        float anchorY = Math.max(11, model.top() * 0.5F + 1) + (elytra ? 3 : 0);
        // straps stretch front to back so the chest webs lie on the jacket or the chestplate
        float strapScale = ((-front - anchorZ) * 2 + 4) / (model.webZ() + 4.75F);

        pose.pushPose();
        getParentModel().root().translateAndRotate(pose);
        getParentModel().body.translateAndRotate(pose);
        pose.translate(0.0F, anchorY / 16.0F, anchorZ / 16.0F);
        pose.scale(0.5F, 0.5F, 0.5F);

        pose.pushPose();
        pose.translate(0.0F, armour ? -1.5F / 16.0F : 0.0F, -4 / 16.0F);
        pose.scale(1.0F, 1.0F, strapScale);
        pose.translate(0.0F, 0.0F, 4 / 16.0F);
        BagDraw.part(out, pose, type, model.straps(), light, state.outlineColor);
        pose.popPose();

        if (!lantern.isEmpty()) {
            // the hook tip in the world: left of the body, behind it, at the bag's height
            float partial = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
            double yaw = Math.toRadians(state.bodyRot);
            double left = -model.lanternX() * 0.5 / 16, behind = (anchorZ + model.lanternZ() * 0.5) / 16;
            double down = (anchorY - model.lanternY() * 0.5) / 16;
            Vec3 feet = player.getPosition(partial);
            Vec3 anchor = new Vec3(feet.x + Math.cos(yaw) * left + Math.sin(yaw) * behind,
                feet.y + player.getBbHeight() - 0.3 - down, feet.z + Math.sin(yaw) * left - Math.cos(yaw) * behind);
            double edge = tier.dims.x1 * 0.5 / 16 + 3 * 0.5 / 16 + 0.01;
            LanternSwing hang = LanternSwing.of(player);
            hang.update(anchor, state.bodyRot, edge - left);
            pose.pushPose();
            pose.translate(-model.lanternX() / 16.0F, -model.lanternY() / 16.0F, model.lanternZ() / 16.0F);
            LanternDraw.draw(out, pose, lantern, hang.a1, hang.b1, hang.a2, hang.b2, light, state.outlineColor);
            pose.popPose();
        }

        // the bag sits still on the back; only the lantern moves
        BagDraw.body(out, pose, tier, type, !lantern.isEmpty(), 0.0F, light, state.outlineColor);
        pose.popPose();
    }
}
