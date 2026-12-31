package io.github.profetgit.profetsbackpack.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.profetgit.profetsbackpack.bag.BagItem;
import io.github.profetgit.profetsbackpack.bag.Bags;
import io.github.profetgit.profetsbackpack.bag.Tier;
import io.github.profetgit.profetsbackpack.client.moves.ThirdPerson;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.animal.parrot.ParrotModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.ParrotRenderer;
import net.minecraft.client.renderer.entity.state.ParrotRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.animal.parrot.Parrot;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** The bag on a player's back. */
public final class BagLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
    private final ParrotModel parrot;

    public BagLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent, EntityModelSet models) {
        super(parent);
        parrot = new ParrotModel(models.bakeLayer(ModelLayers.PARROT));
    }

    @Override
    public void submit(PoseStack pose, SubmitNodeCollector out, int light, AvatarRenderState state, float yRot, float xRot) {
        DrawGuard.draw(pose, "the worn bag", () -> onBack(pose, out, light, state, yRot, xRot));
    }

    private void onBack(PoseStack pose, SubmitNodeCollector out, int light, AvatarRenderState state, float yRot, float xRot) {
        if (state.isInvisible || Minecraft.getInstance().level == null) return;
        if (!(Minecraft.getInstance().level.getEntity(state.id) instanceof Player player)) return;
        ItemStack worn = Bags.worn(player);
        // on its way between back and ground, the bag is drawn there and nowhere else
        boolean carried = ThirdPerson.bag(out, pose, state, light);
        if (!(worn.getItem() instanceof BagItem item)) return;
        Tier tier = item.tier();
        pose.pushPose();
        getParentModel().root().translateAndRotate(pose);
        getParentModel().body.translateAndRotate(pose);
        if (carried) CarriedDraw.seat(pose, state.chestEquipment);
        else WornDraw.player(out, pose, player, worn, tier, state.chestEquipment, state.walkAnimationSpeed, state.walkAnimationPos,
            Stance.base(state), Stance.arm(getParentModel().body, getParentModel().leftArm), light, state.outlineColor);
        DrawGuard.draw(pose, "the parrots on the bag", () -> {
            perch(out, pose, tier, state, state.parrotOnLeftShoulder, true, light, yRot, xRot);
            perch(out, pose, tier, state, state.parrotOnRightShoulder, false, light, yRot, xRot);
        });
        pose.popPose();
    }

    /** A parrot that rides along stands on the roll, upright also when the wearer sneaks. */
    private void perch(SubmitNodeCollector out, PoseStack pose, Tier tier, AvatarRenderState state, Parrot.Variant variant, boolean leftSide, int light, float yRot, float xRot) {
        if (variant == null) return;
        ParrotRenderState bird = new ParrotRenderState();
        bird.pose = ParrotModel.Pose.ON_SHOULDER;
        bird.ageInTicks = state.ageInTicks;
        bird.walkAnimationPos = state.walkAnimationPos;
        bird.walkAnimationSpeed = state.walkAnimationSpeed;
        bird.yRot = yRot;
        bird.xRot = xRot;
        pose.pushPose();
        WornDraw.perch(pose, tier, leftSide, getParentModel().body.xRot);
        out.submitModel(parrot, bird, pose, ParrotRenderer.getVariantTexture(variant), light, OverlayTexture.NO_OVERLAY, state.outlineColor);
        pose.popPose();
    }
}
