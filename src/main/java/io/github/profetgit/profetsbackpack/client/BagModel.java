package io.github.profetgit.profetsbackpack.client;

import net.minecraft.client.model.geom.ModelPart;

/**
 * One tier's parts, in model units (32 per block, drawn at scale 0.5): the bag, its flap, the shoulder straps and the
 * lantern's hook bracket. The lantern joint is where the chain starts, in Blockbench coordinates.
 */
public record BagModel(ModelPart bag, ModelPart flap, ModelPart straps, ModelPart hook,
                       float top, float strapTop, float webZ, float lanternX, float lanternY, float lanternZ) {}
