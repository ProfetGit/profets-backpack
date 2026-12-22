package io.github.profetgit.profetsbackpack.mixin;

import io.github.profetgit.profetsbackpack.bag.LostBags;
import java.util.List;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A camp is built chunk by chunk; once its part of a chunk stands, a bag may be left by the fire. */
@Mixin(StructureStart.class)
abstract class StructureStartMixin {
    @Shadow @Final private Structure structure;

    @Shadow public abstract BoundingBox getBoundingBox();

    @Shadow public abstract List<StructurePiece> getPieces();

    @Inject(method = "placeInChunk", at = @At("TAIL"))
    private void profets_backpack$lostBag(WorldGenLevel level, StructureManager manager, ChunkGenerator generator, RandomSource random,
                                          BoundingBox chunkBB, ChunkPos chunkPos, CallbackInfo ci) {
        if (!getPieces().isEmpty()) LostBags.afterStructure(level, structure, getBoundingBox(), chunkBB);
    }
}
