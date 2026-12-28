package io.github.profetgit.profetsbackpack.old.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.profetgit.profetsbackpack.bag.BagItem;
import io.github.profetgit.profetsbackpack.bag.Bags;
import io.github.profetgit.profetsbackpack.client.DrawGuard;
import io.github.profetgit.profetsbackpack.client.WornDraw;
import net.minecraft.client.model.ArmorStandArmorModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;

/** The bag on an armour stand. An invisible stand still shows what it wears, like its armour. */
public final class OldStandBagLayer extends RenderLayer<ArmorStand, ArmorStandArmorModel> {
    public OldStandBagLayer(RenderLayerParent<ArmorStand, ArmorStandArmorModel> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, ArmorStand stand, float walkPos, float walkSpeed,
                       float partial, float age, float headYaw, float headPitch) {
        DrawGuard.draw(pose, "the bag on an armour stand", () -> onStand(pose, buffers, light, stand));
    }

    private void onStand(PoseStack pose, MultiBufferSource buffers, int light, ArmorStand stand) {
        ItemStack worn = Bags.worn(stand);
        if (!(worn.getItem() instanceof BagItem item)) return;
        pose.pushPose();
        getParentModel().body.translateAndRotate(pose);
        WornDraw.stand(new SubmitNodeCollector(buffers), pose, worn, item.tier(), stand.getItemBySlot(EquipmentSlot.CHEST), light, 0);
        pose.popPose();
    }
}
