package io.github.profetgit.profetsbackpack.bag;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ContainerUser;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Holds the bag stack itself, so contents and name travel with it. */
public final class BagBlockEntity extends BlockEntity {
    private ItemStack bag = ItemStack.EMPTY;
    private BagContainer contents;
    private long placedAt;
    /** Client only: how far the flap is open, eased by the renderer. */
    public float flapAngle, flapSpeed;
    public long flapTime;

    public BagBlockEntity(BlockPos pos, BlockState state) {
        super(Bags.BLOCK_ENTITY, pos, state);
    }

    public ItemStack bag() {
        return bag;
    }

    public long placedAt() {
        return placedAt;
    }

    void put(ItemStack stack, long now) {
        bag = stack;
        contents = null;
        placedAt = now;
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    /** Hands the stack over; after this the block is empty and drops nothing. */
    ItemStack take() {
        ItemStack stack = bag;
        bag = ItemStack.EMPTY;
        contents = null;
        setChanged();
        return stack;
    }

    /** One container per bag, shared by everyone looking inside. */
    BagContainer contents() {
        if (contents == null) {
            ItemStack stack = bag;
            contents = new BagContainer(stack,
                p -> !isRemoved() && bag == stack && p.isAlive()
                    && p.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(worldPosition)) <= 64,
                this::setChanged) {
                @Override
                public void startOpen(ContainerUser user) {
                    setOpen(true);
                }

                @Override
                public void stopOpen(ContainerUser user) {
                    if (level != null) level.scheduleTick(worldPosition, Bags.BLOCK, 1);
                }
            };
        }
        return contents;
    }

    void recheck() {
        if (!(level instanceof ServerLevel server)) return;
        boolean watched = server.players().stream().anyMatch(p -> p.containerMenu instanceof BagMenu menu && menu.bag() == bag);
        if (watched) level.scheduleTick(worldPosition, Bags.BLOCK, 20);
        else setOpen(false);
    }

    private void setOpen(boolean open) {
        if (level == null || isRemoved()) return;
        BlockState state = level.getBlockState(worldPosition);
        if (!state.is(Bags.BLOCK)) return;
        if (open) level.scheduleTick(worldPosition, Bags.BLOCK, 20);
        if (state.getValue(BagBlock.OPEN) == open) return;
        level.setBlock(worldPosition, state.setValue(BagBlock.OPEN, open), Block.UPDATE_ALL);
        level.playSound(null, worldPosition, SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.BLOCKS, 0.7F, open ? 1.0F : 0.75F);
    }

    /** Breaking, lost support, /setblock: the bag comes out as one item. */
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (level != null && !bag.isEmpty()) Block.popResource(level, pos, take());
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        if (!bag.isEmpty()) output.store("bag", ItemStack.CODEC, bag);
        output.putLong("placed_at", placedAt);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        bag = input.read("bag", ItemStack.CODEC).orElse(ItemStack.EMPTY);
        contents = null;
        placedAt = input.getLongOr("placed_at", 0L);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
        return saveWithoutMetadata(registries);
    }
}
