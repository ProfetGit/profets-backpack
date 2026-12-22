package io.github.profetgit.profetsbackpack.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.profetgit.profetsbackpack.bag.BagItem;
import io.github.profetgit.profetsbackpack.bag.Bags;
import io.github.profetgit.profetsbackpack.bag.Tier;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.model.object.armorstand.ArmorStandArmorModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.ArmorStandRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.world.item.ItemStack;

/** The bag on an armour stand: the same bag as on a player, everything on it hanging still. */
public final class StandBagLayer extends RenderLayer<ArmorStandRenderState, ArmorStandArmorModel> {
    /** The bag of the stand being drawn. */
    public static final RenderStateDataKey<ItemStack> BAG = RenderStateDataKey.create(() -> "profets_backpack:bag");
    /** The shoulder bar is thinner than a torso: pixels to its back and front. */
    private static final float BACK_WOOD = 1.6F, FRONT_WOOD = 1.8F;

    StandBagLayer(RenderLayerParent<ArmorStandRenderState, ArmorStandArmorModel> parent) {
        super(parent);
    }

    @Override
    public void submit(PoseStack pose, SubmitNodeCollector out, int light, ArmorStandRenderState state, float yRot, float xRot) {
        // an invisible stand still shows what it wears, like its armour
        ItemStack worn = state.getDataOrDefault(BAG, ItemStack.EMPTY);
        if (!(worn.getItem() instanceof BagItem item)) return;
        Tier tier = item.tier();
        RenderType type = BagDraw.type(tier, Bags.color(worn));
        BagModel model = BagDraw.model(tier);
        BagLayer.Fit fit = BagLayer.fit(state.chestEquipment, BACK_WOOD, FRONT_WOOD);
        pose.pushPose();
        getParentModel().root().translateAndRotate(pose);
        getParentModel().body.translateAndRotate(pose);
        BagLayer.seat(out, pose, model, type, fit, light, state.outlineColor);
        ItemStack lantern = Bags.lantern(worn);
        if (!lantern.isEmpty()) {
            pose.pushPose();
            pose.translate(-model.lanternX() / 16.0F, -model.lanternY() / 16.0F, model.lanternZ() / 16.0F);
            LanternDraw.draw(out, pose, lantern, 0.0F, 0.0F, 0.0F, 0.0F, light, state.outlineColor);
            pose.popPose();
        }
        ToolDraw.draw(out, pose, tier, type, Bags.tool(worn), light, state.outlineColor);
        BagDraw.body(out, pose, tier, type, !lantern.isEmpty(), false, true, 0.0F, 0.0F, light, state.outlineColor);
        pose.popPose();
    }
}
