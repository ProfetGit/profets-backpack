package io.github.profetgit.profetsbackpack.old.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;

/** The game's lantern model without its own handle: two flat crossed sheets on the cap that would poke through the chain's last link. */
public final class LampDraw {
    private LampDraw() {}

    public static void draw(SubmitNodeCollector out, PoseStack pose, BlockState state, int light) {
        BakedModel model = Minecraft.getInstance().getBlockRenderer().getBlockModel(state);
        VertexConsumer buffer = out.buffers().getBuffer(Sheets.cutoutBlockSheet());
        for (int i = 0; i < 7; i++) {
            Direction side = i == 6 ? null : Direction.values()[i];
            for (BakedQuad quad : model.getQuads(state, side, RandomSource.create(42L))) {
                if (side == null && handle(quad)) continue;
//? if >=1.21 {
                buffer.putBulkData(pose.last(), quad, 1, 1, 1, 1, light, OverlayTexture.NO_OVERLAY);
//?} else {
/*                buffer.putBulkData(pose.last(), quad, 1, 1, 1, light, OverlayTexture.NO_OVERLAY);
*///?}
            }
        }
    }

    private static boolean handle(BakedQuad quad) {
        int[] data = quad.getVertices();
        float low = 1, x0 = 1, x1 = 0, z0 = 1, z1 = 0;
        for (int i = 0; i < 4; i++) {
            int at = i * (data.length / 4);
            float x = Float.intBitsToFloat(data[at]), y = Float.intBitsToFloat(data[at + 1]), z = Float.intBitsToFloat(data[at + 2]);
            low = Math.min(low, y);
            x0 = Math.min(x0, x);
            x1 = Math.max(x1, x);
            z0 = Math.min(z0, z);
            z1 = Math.max(z1, z);
        }
        return low > 8.9F / 16 && quad.getDirection().getAxis().isHorizontal() && x1 - x0 > 0.01F && z1 - z0 > 0.01F;
    }
}
