package io.github.profetgit.profetsbackpack.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.profetgit.profetsbackpack.bag.Bags;
import io.github.profetgit.profetsbackpack.bag.Tier;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** One shoulder strap by itself, as the wearer sees it coming over the shoulder: short pieces along a bend, so it can hang slack. */
public final class StrapDraw {
    private static final ModelPart[][] PIECES = new ModelPart[Tier.values().length][];
    /** Nearer to the eye than the bag, so smaller: its pixels look as big as the bag's. */
    private static final float SIZE = 0.72F * 0.5F * Tier.SIZE, PIECE = 6 * SIZE / 16;

    private StrapDraw() {}

    /** From {@code low} towards {@code high}, bent towards {@code bend}; its face to the eye. */
    public static void draw(SubmitNodeCollector out, PoseStack pose, ItemStack bag, Tier tier, Vector3f low, Vector3f bend, Vector3f high, int light) {
        var type = BagDraw.type(tier, Bags.color(bag));
        int n = Math.max(2, Math.round((low.distance(bend) + bend.distance(high)) / PIECE));
        Vector3f from = new Vector3f(low), to = new Vector3f();
        for (int i = 0; i < n; i++) {
            float t = (i + 1F) / n, u = 1 - t;
            to.set(low).mul(u * u).fma(2 * u * t, bend).fma(t * t, high);
            Vector3f y = to.sub(from, new Vector3f());
            float span = y.length();
            y.normalize();
            Vector3f z = from.negate(new Vector3f());
            z.fma(-z.dot(y), y).normalize();
            Vector3f x = y.cross(z, new Vector3f());
            pose.pushPose();
            pose.mulPose(new Matrix4f(x.x, x.y, x.z, 0, y.x, y.y, y.z, 0, z.x, z.y, z.z, 0, to.x, to.y, to.z, 1)
                .scale(SIZE, SIZE * span / PIECE, SIZE));
            BagDraw.part(out, pose, type, pieces(tier)[i & 1], light, 0);
            pose.popPose();
            from.set(to);
        }
    }

    private static ModelPart[] pieces(Tier tier) {
        ModelPart[] pieces = PIECES[tier.ordinal()];
        if (pieces == null) {
            // the same patch of the texture as the first box of "straps" in BagModels, in two halves
            int u = switch (tier) { case LEATHER -> 62; case IRON -> 72; case NETHERITE -> 114; };
            MeshDefinition mesh = new MeshDefinition();
            for (int half = 0; half < 2; half++) {
                mesh.getRoot().addOrReplaceChild("strap" + half, CubeListBuilder.create()
                    .texOffs(u, 6 - 6 * half).addBox(-1.5F, -6, -0.5F, 3, 6, 1), PartPose.ZERO);
            }
            ModelPart root = LayerDefinition.create(mesh, 128, 128).bakeRoot();
            pieces = new ModelPart[] {root.getChild("strap0"), root.getChild("strap1")};
            PIECES[tier.ordinal()] = pieces;
        }
        return pieces;
    }
}
