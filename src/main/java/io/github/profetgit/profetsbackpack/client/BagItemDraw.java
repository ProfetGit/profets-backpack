package io.github.profetgit.profetsbackpack.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.profetgit.profetsbackpack.bag.BagDims;
import io.github.profetgit.profetsbackpack.bag.Bags;
import io.github.profetgit.profetsbackpack.bag.Tier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** A bag as an item outside the inventory, the same on every version: the set-down bag with all that hangs on it. */
public final class BagItemDraw {
    private BagItemDraw() {}

    /** Who has this very stack in a hand, asked only when a lantern hangs on it; or null. */
    public static Player holder(ItemStack stack) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level != null && !Bags.lantern(stack).isEmpty()) {
            for (Player player : level.players()) if (player.getMainHandItem() == stack || player.getOffhandItem() == stack) return player;
            // Punchy draws your own hands with a copy of the stack
            Player me = Minecraft.getInstance().player;
            if (me != null && Minecraft.getInstance().options.getCameraType().isFirstPerson()
                && (ItemStack.matches(me.getMainHandItem(), stack) || ItemStack.matches(me.getOffhandItem(), stack))) return me;
        }
        return null;
    }

    public static void draw(SubmitNodeCollector out, PoseStack pose, Tier tier, ItemStack bag, Player holder, int light, int outline) {
        DrawGuard.draw(pose, "the bag as an item", () -> whole(out, pose, tier, bag, holder, light, outline));
    }

    private static void whole(SubmitNodeCollector out, PoseStack pose, Tier tier, ItemStack bag, Player holder, int light, int outline) {
        BagDims d = tier.dims;
        RenderType type = BagDraw.type(tier, Bags.color(bag));
        ItemStack lantern = Bags.lantern(bag);
        float size = 0.5F * Tier.SIZE;
        pose.pushPose();
        // stands in the middle of the block an item model fills, like the set-down bag
        pose.translate(0.5F, 0.0F, 0.5F);
        pose.scale(-size, -size, size);
        pose.translate(0.0F, 0.0F, -(d.z0 + d.z1) / 2 / 16.0F);
        BagDraw.body(out, pose, tier, type, !lantern.isEmpty(), true, true, 0.0F, 0.0F, light, outline);
        ToolDraw.draw(out, pose, tier, type, Bags.tool(bag), light, outline);
        if (!lantern.isEmpty()) {
            BagModel model = BagDraw.model(tier);
            pose.translate(-model.lanternX() / 16.0F, -model.lanternY() / 16.0F, model.lanternZ() / 16.0F);
            float[] a = holder == null ? new float[5] : HeldSwing.angles(holder, pose, tier, model);
            LanternDraw.draw(out, pose, lantern, a[0], a[1], a[2], a[3], a[4], light, outline);
        }
        pose.popPose();
    }
}
