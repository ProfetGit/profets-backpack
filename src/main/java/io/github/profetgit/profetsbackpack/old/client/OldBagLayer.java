package io.github.profetgit.profetsbackpack.old.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.profetgit.profetsbackpack.bag.BagItem;
import io.github.profetgit.profetsbackpack.bag.Bags;
import io.github.profetgit.profetsbackpack.client.DrawGuard;
import io.github.profetgit.profetsbackpack.client.Stance;
import io.github.profetgit.profetsbackpack.client.WornDraw;
import net.minecraft.client.model.ParrotModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ParrotRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.Parrot;
import net.minecraft.world.item.ItemStack;

/** The bag on a player's back. */
public final class OldBagLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private final ParrotModel parrot;

    public OldBagLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent, EntityModelSet models) {
        super(parent);
        parrot = new ParrotModel(models.bakeLayer(ModelLayers.PARROT));
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, float walkPos, float walkSpeed,
                       float partial, float age, float headYaw, float headPitch) {
        DrawGuard.draw(pose, "the worn bag", () -> onBack(pose, buffers, light, player, walkPos, walkSpeed, headYaw, headPitch));
    }

    private void onBack(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, float walkPos, float walkSpeed,
                        float headYaw, float headPitch) {
        ItemStack worn = Bags.worn(player);
        if (player.isInvisible() || !(worn.getItem() instanceof BagItem item)) return;
        pose.pushPose();
        getParentModel().body.translateAndRotate(pose);
        WornDraw.player(new SubmitNodeCollector(buffers), pose, player, worn, item.tier(), player.getItemBySlot(EquipmentSlot.CHEST), walkSpeed, walkPos,
            Stance.base(player), Stance.arm(getParentModel().body, getParentModel().leftArm), light, 0);
        DrawGuard.draw(pose, "the parrots on the bag", () -> {
            for (boolean left : new boolean[] {true, false}) {
                CompoundTag bird = left ? player.getShoulderEntityLeft() : player.getShoulderEntityRight();
                if (EntityType.byString(bird.getString("id")).orElse(null) != EntityType.PARROT) continue;
                pose.pushPose();
                WornDraw.perch(pose, item.tier(), left, getParentModel().body.xRot);
                parrot.renderOnShoulder(pose, buffers.getBuffer(parrot.renderType(ParrotRenderer.getVariantTexture(Parrot.Variant.byId(bird.getInt("Variant"))))),
                    light, OverlayTexture.NO_OVERLAY, walkPos, walkSpeed, headYaw, headPitch, player.tickCount);
                pose.popPose();
            }
        });
        pose.popPose();
    }
}
