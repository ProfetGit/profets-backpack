package io.github.profetgit.profetsbackpack.bag;

import io.github.profetgit.profetsbackpack.ProfetsBackpack;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.StructureTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

/** Bags somebody left behind: one beside the campfire of about half the game's abandoned camps. */
public final class LostBags {
    private static final float CAMP_CHANCE = 0.5F, IRON_CHANCE = 1 / 6F, DYED_CHANCE = 0.75F;
    private static final int REACH = 3;
    public static final ResourceKey<LootTable> LOOT = ResourceKey.create(Registries.LOOT_TABLE, ProfetsBackpack.id("chests/lost_backpack"));

    private LostBags() {}

    /** After a structure has built its part of one chunk. Runs on worldgen threads: touches only that chunk. */
    public static void afterStructure(WorldGenLevel level, Structure structure, BoundingBox whole, BoundingBox chunk) {
        if (!level.registryAccess().lookupOrThrow(Registries.STRUCTURE).wrapAsHolder(structure).is(StructureTags.ABANDONED_CAMP)) return;
        int x0 = Math.max(whole.minX(), chunk.minX()), x1 = Math.min(whole.maxX(), chunk.maxX());
        int z0 = Math.max(whole.minZ(), chunk.minZ()), z1 = Math.min(whole.maxZ(), chunk.maxZ());
        for (BlockPos pos : BlockPos.betweenClosed(x0, whole.minY(), z0, x1, whole.maxY(), z1)) {
            if (!level.getBlockState(pos).is(BlockTags.CAMPFIRES)) continue;
            BlockPos fire = pos.immutable();
            RandomSource random = RandomSource.create(level.getSeed() ^ Mth.getSeed(fire));
            if (random.nextFloat() < CAMP_CHANCE) leave(level, fire, chunk, random);
            return;
        }
    }

    private static void leave(WorldGenLevel level, BlockPos fire, BoundingBox chunk, RandomSource random) {
        List<BlockPos> spots = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(fire.offset(-REACH, -1, -REACH), fire.offset(REACH, 1, REACH))) {
            int dx = pos.getX() - fire.getX(), dz = pos.getZ() - fire.getZ(), far = dx * dx + dz * dz;
            if (far >= 2 && far <= REACH * REACH && chunk.isInside(pos) && free(level, pos)) spots.add(pos.immutable());
        }
        if (spots.isEmpty()) return;
        BlockPos spot = spots.get(random.nextInt(spots.size()));

        Tier tier = random.nextFloat() < IRON_CHANCE ? Tier.IRON : Tier.LEATHER;
        ItemStack bag = new ItemStack(Bags.item(tier));
        if (random.nextFloat() < DYED_CHANCE) bag.set(Bags.COLOR, DyeColor.byId(random.nextInt(16)));
        LootParams params = new LootParams.Builder(level.getLevel()).withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(spot))
            .create(LootContextParamSets.CHEST);
        // whole stacks in scattered slots: the game's own fill splits them until a small bag is full of single things
        BagContainer inside = new BagContainer(tier, bag, p -> false, () -> {});
        for (ItemStack loot : level.getLevel().getServer().reloadableRegistries().getLootTable(LOOT).getRandomItems(params, random.nextLong())) {
            int slot = random.nextInt(inside.getContainerSize());
            for (int i = 0; i < inside.getContainerSize(); i++) if (ItemStack.isSameItemSameComponents(inside.getItem(i), loot)) slot = i;
            while (!inside.getItem(slot).isEmpty() && !ItemStack.isSameItemSameComponents(inside.getItem(slot), loot)) slot = (slot + 1) % inside.getContainerSize();
            int have = inside.getItem(slot).getCount();
            inside.setItem(slot, loot.copyWithCount(Math.min(loot.getMaxStackSize(), have + loot.getCount())));
        }

        Direction front = Direction.getApproximateNearest(fire.getX() - spot.getX(), 0, fire.getZ() - spot.getZ());
        if (level.getBlockState(spot.above()).canBeReplaced()) level.setBlock(spot.above(), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        level.setBlock(spot, Bags.block(tier).defaultBlockState().setValue(BagBlock.FACING, front), Block.UPDATE_CLIENTS);
        if (level.getBlockEntity(spot) instanceof BagBlockEntity entity) entity.put(bag, 0);
    }

    private static boolean free(WorldGenLevel level, BlockPos pos) {
        BlockState here = level.getBlockState(pos), above = level.getBlockState(pos.above());
        return (here.isAir() || here.canBeReplaced()) && here.getFluidState().isEmpty()
            && (above.isAir() || above.canBeReplaced()) && above.getFluidState().isEmpty()
            && level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
    }
}
