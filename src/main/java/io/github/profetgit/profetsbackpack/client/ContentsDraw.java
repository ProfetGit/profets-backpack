package io.github.profetgit.profetsbackpack.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.profetgit.profetsbackpack.bag.Tier;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

/** The first few different things in a set-down bag, fanned out of its open mouth. Model units. */
final class ContentsDraw {
    /** An item's size next to the bag, and how far it sinks while the lid is shut. */
    private static final float SCALE = 0.5F, SINK = 6;
    /** How far the outermost ones lean out (degrees), and how much higher the back ones stand. */
    private static final float FAN = 20, STEP_UP = 3;
    /** From left to right, how near the front each one stands: the middle at the back. Never two in one plane. */
    private static final int[][] ROWS = {{0}, {0, 1}, {1, 0, 2}, {2, 0, 1, 3}, {3, 1, 0, 2, 4}};

    /** The lid's angle when it lies open. */
    private static final float OPEN = 200 * Mth.DEG_TO_RAD;

    private ContentsDraw() {}

    /** How far the things have come up, 0 to 1, for a lid turned by {@code flap}. */
    static float rise(float flap) {
        float t = Math.clamp((flap / OPEN - 0.35F) / 0.6F, 0.0F, 1.0F);
        return t * t * (3 - 2 * t);
    }

    static List<ItemStack> pick(ItemStack bag, Tier tier) {
        List<ItemStack> picked = new ArrayList<>();
        ItemContainerContents contents = bag.get(DataComponents.CONTAINER);
        if (contents == null) return picked;
        for (ItemStack stack : (Iterable<ItemStack>) contents.nonEmptyItemCopyStream()::iterator) {
            if (picked.stream().anyMatch(other -> other.is(stack.getItem()))) continue;
            picked.add(stack);
            if (picked.size() == tier.ordinal() + 3) break;
        }
        return picked;
    }

    static void draw(SubmitNodeCollector out, PoseStack pose, Tier tier, List<ItemStack> items, float rise, int light) {
        boolean big = tier == Tier.NETHERITE;
        // the mouth: its floor, how far from its middle the outermost feet stand, and its depth less the room an item needs
        float floor = big ? 12 : 11, half = big ? 3 : 1, back = -1.8F, front = switch (tier) { case LEATHER -> 1; case IRON -> 2; case NETHERITE -> 4; };
        Minecraft mc = Minecraft.getInstance();
        int n = items.size();
        for (int i = 0; i < n; i++) {
            ItemStackRenderState item = new ItemStackRenderState();
            mc.getItemModelResolver().updateForTopItem(item, items.get(i), ItemDisplayContext.FIXED, mc.level, null, 0);
            float side = n == 1 ? 0 : 2.0F * i / (n - 1) - 1, depth = n == 1 ? 0.5F : (float) ROWS[n - 1][i] / (n - 1);
            // blocks are drawn half as tall as flat things, in the middle: higher than this and they float over the rim
            float up = (item.usesBlockLight() ? 1.5F - depth * 0.5F : (1 - depth) * STEP_UP) - SINK * (1 - rise);
            pose.pushPose();
            pose.translate(-side * half / 16, -(floor + up) / 16, (back + (front - back) * depth) / 16);
            // upright while it slides past the rim, leaning out once it is up
            pose.rotateDegrees(Axis.ZP, 180 - side * FAN * rise);
            pose.translate(0.0F, 8 * SCALE / 16, 0.0F);
            pose.rotateDegrees(Axis.YP, 180);
            pose.scale(SCALE, SCALE, SCALE);
            item.submit(pose, out, light, OverlayTexture.NO_OVERLAY, 0);
            pose.popPose();
        }
    }
}
