package io.github.profetgit.profetsbackpack.bag;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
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
public final class BagBlockEntity extends BlockEntity implements net.minecraft.world.Container {
    private ItemStack bag = ItemStack.EMPTY;
    private BagContainer contents;
    private LanternContainer lantern;
    private GadgetContainer gadgets;
    private long placedAt;
    private java.util.UUID owner;
    /** Client only: how far the flap is open, eased by the renderer. */
    public float flapAngle, flapSpeed;
    public long flapTime;

    public BagBlockEntity(BlockPos pos, BlockState state) {
        super(Bags.BLOCK_ENTITY, pos, state);
    }

    public ItemStack bag() {
        return bag;
    }

    public Tier tier() {
        return ((BagBlock) getBlockState().getBlock()).tier();
    }

    public void setOwner(java.util.UUID owner) {
        this.owner = owner;
        setChanged();
    }

    /** Without the server option, or for a block with no owner (placed before it existed), everyone may; else the owner, creative players and ops. */
    public boolean mayUse(ServerPlayer player) {
        if (!io.github.profetgit.profetsbackpack.Config.ownerOnly() || owner == null || owner.equals(player.getUUID())) return true;
        return player.isCreative() || player.level().getServer().getPlayerList().isOp(player.nameAndId());
    }

    public long placedAt() {
        return placedAt;
    }

    void put(ItemStack stack, long now) {
        bag = stack;
        contents = null;
        lantern = null;
        gadgets = null;
        placedAt = now;
        changed();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    /** Hands the stack over; after this the block is empty and drops nothing. */
    ItemStack take() {
        ItemStack stack = bag;
        bag = ItemStack.EMPTY;
        contents = null;
        lantern = null;
        gadgets = null;
        setChanged();
        return stack;
    }

    /** One container per bag, shared by everyone looking inside. */
    BagContainer contents() {
        if (contents == null) {
            ItemStack stack = bag;
            contents = new BagContainer(tier(), stack,
                p -> !isRemoved() && bag == stack && p.isAlive()
                    && p.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(worldPosition)) <= 64,
                this::changed) {
                @Override
                public void startOpen(ContainerUser user) {
                    setOpen(true);
                }

                @Override
                public void stopOpen(ContainerUser user) {
                    if (level != null) level.scheduleTick(worldPosition, getBlockState().getBlock(), 1);
                }
            };
        }
        return contents;
    }

    /** One lantern slot, shared by everyone looking inside. */
    LanternContainer lanternSlot() {
        if (lantern == null) lantern = new LanternContainer(bag, this::changed);
        return lantern;
    }

    /** The gadget slots, shared by everyone looking inside. */
    GadgetContainer gadgetSlots() {
        if (gadgets == null) gadgets = new GadgetContainer(tier().gadgetSlots, bag, this::changed);
        return gadgets;
    }

    /** The contents or the lantern changed: save, show the clients the new bag, and light like the lantern. */
    void changed() {
        setChanged();
        if (level == null || isRemoved()) return;
        BlockState state = getBlockState();
        if (state.getBlock() instanceof BagBlock) {
            int light = Bags.light(bag);
            if (state.getValue(BagBlock.LIGHT) != light) {
                state = state.setValue(BagBlock.LIGHT, light);
                level.setBlock(worldPosition, state, Block.UPDATE_ALL);
            }
            level.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_CLIENTS);
        }
    }

    // hoppers see the bag as a chest: the same contents the screen shows
    private BagContainer inner() {
        return bag.isEmpty() ? null : contents();
    }

    @Override
    public int getContainerSize() {
        return bag.isEmpty() ? 0 : tier().size();
    }

    @Override
    public boolean isEmpty() {
        return inner() == null || inner().isEmpty();
    }

    @Override
    public ItemStack getItem(int slot) {
        return inner() == null ? ItemStack.EMPTY : inner().getItem(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int count) {
        return inner() == null ? ItemStack.EMPTY : inner().removeItem(slot, count);
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return inner() == null ? ItemStack.EMPTY : inner().removeItemNoUpdate(slot);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        if (inner() != null) inner().setItem(slot, stack);
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return inner() != null && inner().canPlaceItem(slot, stack);
    }

    @Override
    public boolean stillValid(Player player) {
        return inner() != null && inner().stillValid(player);
    }

    @Override
    public void clearContent() {
        if (inner() != null) inner().clearContent();
    }

    void recheck() {
        if (!(level instanceof ServerLevel server)) return;
        boolean watched = server.players().stream().anyMatch(p -> p.containerMenu instanceof BagMenu menu && menu.bag() == bag);
        if (watched) level.scheduleTick(worldPosition, getBlockState().getBlock(), 20);
        else setOpen(false);
    }

    private void setOpen(boolean open) {
        if (level == null || isRemoved()) return;
        BlockState state = level.getBlockState(worldPosition);
        if (!(state.getBlock() instanceof BagBlock)) return;
        if (open) level.scheduleTick(worldPosition, getBlockState().getBlock(), 20);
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
        if (owner != null) output.store("owner", net.minecraft.core.UUIDUtil.CODEC, owner);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        bag = input.read("bag", ItemStack.CODEC).orElse(ItemStack.EMPTY);
        contents = null;
        lantern = null;
        gadgets = null;
        placedAt = input.getLongOr("placed_at", 0L);
        owner = input.read("owner", net.minecraft.core.UUIDUtil.CODEC).orElse(null);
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
