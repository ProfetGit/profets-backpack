package io.github.profetgit.profetsbackpack.selftest;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.profetgit.profetsbackpack.bag.Bags;
import io.github.profetgit.profetsbackpack.bag.Tier;
import io.github.profetgit.profetsbackpack.client.BagBlockDraw;
import io.github.profetgit.profetsbackpack.client.BagItemDraw;
import io.github.profetgit.profetsbackpack.old.client.OldBagLayer;
import io.github.profetgit.profetsbackpack.old.client.OldStandBagLayer;
import io.github.profetgit.profetsbackpack.old.client.SubmitNodeCollector;
import java.lang.reflect.Field;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ArmorStandArmorModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;

/** Stands in for another mod: something under the worn bag's drawing throws, and somebody further out swallows it. */
final class DrawFail extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    static String fault;
    static int thrown, after;
    static boolean leaked;
    private final OldBagLayer bag;

    private DrawFail(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent, OldBagLayer bag) {
        super(parent);
        this.bag = bag;
    }

    static void start(String type) {
        fault = type;
        thrown = after = 0;
        leaked = false;
    }

    @SuppressWarnings("unchecked")
    static void install(Minecraft mc) {
        var renderer = (LivingEntityRenderer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>>) mc.getEntityRenderDispatcher().getRenderer(mc.player);
        for (Field field : LivingEntityRenderer.class.getDeclaredFields()) {
            if (field.getType() != List.class) continue;
            try {
                field.setAccessible(true);
                List<Object> layers = (List<Object>) field.get(renderer);
                layers.replaceAll(layer -> layer instanceof OldBagLayer ours ? new DrawFail(renderer, ours) : layer);
            } catch (IllegalAccessException e) {
                throw new IllegalStateException(e);
            }
        }
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, float walkPos, float walkSpeed,
                       float partial, float age, float headYaw, float headPitch) {
        String broken = fault;
        boolean[] threw = {false};
        MultiBufferSource faulty = type -> {
            if (broken != null && type.toString().contains(broken)) {
                thrown++;
                threw[0] = true;
                throw new IllegalStateException("drawfail: " + broken);
            }
            if (threw[0]) after++;
            return buffers.getBuffer(type);
        };
        PoseStack.Pose mark = pose.last();
        try {
            bag.render(pose, faulty, light, player, walkPos, walkSpeed, partial, age, headYaw, headPitch);
        } catch (RuntimeException ignored) {
        }
        if (pose.last() != mark) leaked = true;
    }

    /** The other three drawings, every buffer of which throws. Null when each left the pose as it found it. */
    static String others(Minecraft mc) {
        MultiBufferSource dead = type -> {
            throw new IllegalStateException("drawfail: every buffer");
        };
        SubmitNodeCollector out = new SubmitNodeCollector(dead);
        ItemStack worn = new ItemStack(Bags.item(Tier.IRON));
        StringBuilder wrong = new StringBuilder();
        ArmorStand stand = new ArmorStand(mc.level, 0, 0, 0);
        Bags.put(stand, worn);
        @SuppressWarnings("unchecked")
        var renderer = (LivingEntityRenderer<ArmorStand, ArmorStandArmorModel>) mc.getEntityRenderDispatcher().getRenderer(stand);
        check(wrong, "stand", pose -> new OldStandBagLayer(renderer).render(pose, dead, 0, stand, 0, 0, 0, 0, 0, 0));
        check(wrong, "item", pose -> BagItemDraw.draw(out, pose, Tier.IRON, worn, null, 0, 0));
        check(wrong, "block", pose -> BagBlockDraw.draw(new BagBlockDraw.Look(), pose, out));
        return wrong.isEmpty() ? null : wrong.toString();
    }

    private static void check(StringBuilder wrong, String name, java.util.function.Consumer<PoseStack> draw) {
        PoseStack pose = new PoseStack();
        PoseStack.Pose mark = pose.last();
        try {
            draw.accept(pose);
        } catch (RuntimeException e) {
            wrong.append(name).append(" threw; ");
        }
        if (pose.last() != mark) wrong.append(name).append(" left the pose behind; ");
    }
}
