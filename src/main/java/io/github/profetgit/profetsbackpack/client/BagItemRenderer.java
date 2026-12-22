package io.github.profetgit.profetsbackpack.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import io.github.profetgit.profetsbackpack.bag.BagDims;
import io.github.profetgit.profetsbackpack.bag.Tier;
import java.util.Locale;
import java.util.function.Consumer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

/** The bag as an item outside the inventory: the set-down bag with all that hangs on it. How it is held is in the item model
 * {@code backpack_held.json}. */
public final class BagItemRenderer implements SpecialModelRenderer<BagItemRenderer.Held> {
    private final Tier tier;

    private BagItemRenderer(Tier tier) {
        this.tier = tier;
    }

    /** A bag stack and the player who has it in a hand, if anyone. */
    public record Held(ItemStack bag, @Nullable Player holder) {}

    @Override
    public Held extractArgument(ItemStack stack) {
        return new Held(stack, BagItemDraw.holder(stack));
    }

    @Override
    public void submit(Held held, PoseStack pose, SubmitNodeCollector out, int light, int overlay, boolean foil, int outline) {
        if (held == null) return;
        BagItemDraw.draw(out, pose, tier, held.bag, held.holder, light, outline);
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

    public record Unbaked(Tier tier) implements SpecialModelRenderer.Unbaked<Held> {
        public static final MapCodec<Unbaked> CODEC = Codec.STRING.xmap(name -> Tier.valueOf(name.toUpperCase(Locale.ROOT)), tier -> tier.name().toLowerCase(Locale.ROOT))
            .fieldOf("tier").xmap(Unbaked::new, Unbaked::tier);

        @Override
        public SpecialModelRenderer<Held> bake(SpecialModelRenderer.BakingContext context) {
            return new BagItemRenderer(tier);
        }

        @Override
        public MapCodec<Unbaked> type() {
            return CODEC;
        }
    }
}
