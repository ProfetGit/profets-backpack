package io.github.profetgit.profetsbackpack.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.profetgit.profetsbackpack.bag.Bags;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;

/** The bag on a player's back. */
final class BagLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
    BagLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
        super(parent);
    }

    @Override
    public void submit(PoseStack pose, SubmitNodeCollector out, int light, AvatarRenderState state, float yRot, float xRot) {
        if (state.isInvisible || Minecraft.getInstance().level == null) return;
        if (!(Minecraft.getInstance().level.getEntity(state.id) instanceof Player player) || Bags.worn(player).isEmpty()) return;
        Swing swing = Swing.of(player);
        boolean elytra = state.chestEquipment.has(DataComponents.GLIDER);
        boolean armour = !elytra && !state.chestEquipment.isEmpty() && state.chestEquipment.has(DataComponents.EQUIPPABLE);

        pose.pushPose();
        getParentModel().root().translateAndRotate(pose);
        getParentModel().body.translateAndRotate(pose);
        // bottom of the bag low on the back, its flat face on the body; lower under folded wings
        pose.translate(0.0F, (elytra ? 14 : 11) / 16.0F, (armour ? 5 : 4) / 16.0F);
        BagDraw.part(out, pose, BagDraw.MODEL.straps(), light, state.outlineColor);
        // hung from its top rim
        pose.translate(0.0F, swing.drop / 16.0F - 9 / 16.0F, -2 / 16.0F);
        pose.rotate(Axis.ZP, swing.roll);
        pose.rotate(Axis.XP, swing.pitch);
        pose.translate(0.0F, 9 / 16.0F, 2 / 16.0F);
        BagDraw.body(out, pose, swing.flap, light, state.outlineColor);
        pose.popPose();
    }
}
