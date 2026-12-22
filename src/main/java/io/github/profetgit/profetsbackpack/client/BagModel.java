package io.github.profetgit.profetsbackpack.client;

import net.minecraft.client.model.geom.ModelPart;

/**
 * One tier's parts, in model units (32 per block, drawn at scale 0.5): the bag, its lid ({@code flap}), the bedroll on it and the tongue that
 * hangs off the lid's front edge, the shoulder straps as worn and as they lie on a set-down bag, and the lantern's hook
 * bracket. The two joints are in model coordinates (y down), {@code webZ} and {@code webX} are the worn straps' reach to
 * the front and the side; the lantern joint is where the chain starts, in Blockbench coordinates.
 */
public record BagModel(ModelPart bag, ModelPart flap, ModelPart roll, ModelPart tongue, ModelPart straps, ModelPart strapsRest, ModelPart hook,
                       float flapY, float flapZ, float tongueY, float tongueZ, float webZ, float webX,
                       float lanternX, float lanternY, float lanternZ) {}
