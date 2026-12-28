package io.github.profetgit.profetsbackpack.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.profetgit.profetsbackpack.bag.BagItem;
import io.github.profetgit.profetsbackpack.bag.Bags;
import io.github.profetgit.profetsbackpack.bag.Tier;
import net.minecraft.client.model.object.armorstand.ArmorStandArmorModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.ArmorStandRenderState;
import net.minecraft.world.item.ItemStack;

/** The bag on an armour stand: the same bag as on a player, everything on it hanging still. */
public final class StandBagLayer extends RenderLayer<ArmorStandRenderState, ArmorStandArmorModel> {
    public StandBagLayer(RenderLayerParent<ArmorStandRenderState, ArmorStandArmorModel> parent) {
        super(parent);
    }

    @Override
    public void submit(PoseStack pose, SubmitNodeCollector out, int light, ArmorStandRenderState state, float yRot, float xRot) {
        DrawGuard.draw(pose, "the bag on an armour stand", () -> onStand(pose, out, light, state));
    }

    private void onStand(PoseStack pose, SubmitNodeCollector out, int light, ArmorStandRenderState state) {
        // an invisible stand still shows what it wears, like its armour
        ItemStack worn = ((DrawnState) state).profets_backpack$bag();
        if (!(worn.getItem() instanceof BagItem item)) return;
        Tier tier = item.tier();
        pose.pushPose();
        getParentModel().root().translateAndRotate(pose);
        getParentModel().body.translateAndRotate(pose);
        WornDraw.stand(out, pose, worn, tier, state.chestEquipment, light, state.outlineColor);
        pose.popPose();
    }
}
