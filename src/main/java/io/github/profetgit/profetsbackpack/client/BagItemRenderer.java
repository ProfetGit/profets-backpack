package io.github.profetgit.profetsbackpack.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import io.github.profetgit.profetsbackpack.bag.BagDims;
import io.github.profetgit.profetsbackpack.bag.Bags;
import io.github.profetgit.profetsbackpack.bag.Tier;
import java.util.Locale;
import java.util.function.Consumer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/** The bag as an item outside the inventory: the set-down bag with all that hangs on it. How it is held is in the item model
 * {@code backpack_held.json}. */
final class BagItemRenderer implements SpecialModelRenderer<ItemStack> {
    private final Tier tier;

    private BagItemRenderer(Tier tier) {
        this.tier = tier;
    }

    @Override
    public ItemStack extractArgument(ItemStack stack) {
        return stack;
    }

    @Override
    public void submit(ItemStack bag, PoseStack pose, SubmitNodeCollector out, int light, int overlay, boolean foil, int outline) {
        if (bag == null) return;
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
            LanternDraw.draw(out, pose, lantern, 0.0F, 0.0F, 0.0F, 0.0F, light, outline);
        }
        pose.popPose();
    }

    @Override
    public void getExtents(Consumer<Vector3fc> output) {
        BagDims d = tier.dims;
        float unit = 0.5F * Tier.SIZE / 16;
        float wide = d.x1 * unit, deep = (d.z1 - d.z0) / 2 * unit;
        for (int i = 0; i < 8; i++) {
            output.accept(new Vector3f(0.5F + ((i & 1) == 0 ? -wide : wide), (i & 2) == 0 ? 0 : d.top * unit, 0.5F + ((i & 4) == 0 ? -deep : deep)));
        }
    }

    record Unbaked(Tier tier) implements SpecialModelRenderer.Unbaked<ItemStack> {
        static final MapCodec<Unbaked> CODEC = Codec.STRING.xmap(name -> Tier.valueOf(name.toUpperCase(Locale.ROOT)), tier -> tier.name().toLowerCase(Locale.ROOT))
            .fieldOf("tier").xmap(Unbaked::new, Unbaked::tier);

        @Override
        public SpecialModelRenderer<ItemStack> bake(SpecialModelRenderer.BakingContext context) {
            return new BagItemRenderer(tier);
        }

        @Override
        public MapCodec<Unbaked> type() {
            return CODEC;
        }
    }
}
