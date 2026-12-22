package io.github.profetgit.profetsbackpack.bag;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
//? if >=1.21 {
import net.minecraft.core.HolderGetter;
//?}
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
//? if >=26.1 {
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
//?}

/** Holds the bag stack itself, so contents and name travel with it. */
public final class BagBlockEntity extends BlockEntity implements net.minecraft.world.Container {
    private ItemStack bag = ItemStack.EMPTY;
    private BagContainer contents;
    private HookContainer lantern;
    private HookContainer tool;
    private GadgetContainer gadgets;
    private long placedAt;
    private java.util.UUID owner;
    /** Which way the bedroll lies on the ground, or null when it never did; {@code matOut}: it lies there now, or is being rolled up. */
    private Direction mat;
    private boolean matOut;
    private long matAt;
    /** Who lies down once the bedroll is out. */
    private java.util.UUID goingToSleep;
    /** Client only: the renderer's own animation state for this bag. */
    public Object motion;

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

    public void put(ItemStack stack, long now) {
        bag = stack;
        contents = null;
        lantern = null;
        tool = null;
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
        tool = null;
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
    HookContainer lanternSlot() {
        if (lantern == null) lantern = HookContainer.lantern(bag, this::changed);
        return lantern;
    }

    /** The tool strap, shared by everyone looking inside. */
    HookContainer toolSlot() {
        if (tool == null) tool = HookContainer.tool(bag, this::changed);
        return tool;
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

//? if <26.1 {
/*    private boolean writing;

    /^* Hoppers and pipes grow a stack in place and only say that something changed: write that onto the bag as well. ^/
    @Override
    public void setChanged() {
        super.setChanged();
        if (contents == null || writing) return;
        writing = true;
        contents.setChanged();
        writing = false;
    }

*///?}
    public Direction mat() {
        return mat;
    }

    public boolean matOut() {
        return matOut;
    }

    public long matAt() {
        return matAt;
    }

    /** Where the bedroll begins: pixels from the middle of the block to the bag's side. */
    public float matStart() {
        BagDims d = tier().dims;
        boolean front = mat != null && mat.getAxis() == getBlockState().getValue(BagBlock.FACING).getAxis();
        return Math.min(7, (front ? d.z1 - d.z0 : d.x1 - d.x0) / 4 * Tier.SIZE);
    }

    /** Where someone lying in it is: the game puts the eyes here, the top of the head 5.7 pixels nearer the bag. */
    public net.minecraft.world.phys.Vec3 sleepSpot() {
        return net.minecraft.world.phys.Vec3.atBottomCenterOf(worldPosition).add(0, 4 / 16.0, 0).relative(mat, (matStart() + 6.7) / 16);
    }

    public void showMat(Direction way, boolean out) {
        mat = way;
        matOut = out;
        matAt = level.getGameTime();
        setChanged();
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        level.playSound(null, worldPosition, SoundEvents.WOOL.placeSound().orElseThrow().value(), SoundSource.BLOCKS, 0.8F, out ? 0.8F : 1.1F);
    }

    /** Rolls the bedroll out; the player lies down when it is flat. */
    void rollOut(Direction way, ServerPlayer player) {
        if (matOut) return;
        goingToSleep = player.getUUID();
        showMat(way, true);
        level.scheduleTick(worldPosition, getBlockState().getBlock(), Bedroll.OUT_TICKS);
    }

    void rollUp() {
        if (matOut) showMat(mat, false);
    }

    /** Lies the waiting player down, or rolls the bedroll up when nobody is in it (also after a crash). */
    void tickMat() {
        if (!matOut || !(level instanceof ServerLevel server)) return;
        if (goingToSleep != null) {
            long left = matAt + Bedroll.OUT_TICKS - level.getGameTime();
            if (left > 0) {
                level.scheduleTick(worldPosition, getBlockState().getBlock(), (int) left);
                return;
            }
            ServerPlayer player = server.getServer().getPlayerList().getPlayer(goingToSleep);
            goingToSleep = null;
            if (player != null && player.level() == level) ((BagBlock) getBlockState().getBlock()).lieDown(player, getBlockState(), worldPosition, mat);
        }
        if (server.players().stream().noneMatch(p -> p.getSleepingPos().filter(worldPosition::equals).isPresent())) rollUp();
        else level.scheduleTick(worldPosition, getBlockState().getBlock(), 40);
    }

    // hoppers see the bag as a chest: the same contents the screen shows
    private BagContainer inner() {
        return bag.isEmpty() ? null : contents();
    }

    @Override
    public int getContainerSize() {
        return bag.isEmpty() ? 0 : contents().getContainerSize();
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

//? if >=1.21 {
    @Override
    public int getMaxStackSize(ItemStack stack) {
        return inner() == null ? stack.getMaxStackSize() : inner().getMaxStackSize(stack);
    }
//?}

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

//? if >=26.1 {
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
        if (mat != null) {
            output.putInt("mat", mat.get2DDataValue());
            output.putBoolean("mat_out", matOut);
            output.putLong("mat_at", matAt);
        }
        if (owner != null) output.store("owner", net.minecraft.core.UUIDUtil.CODEC, owner);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        bag = input.read("bag", ItemStack.CODEC).orElse(ItemStack.EMPTY);
        contents = null;
        lantern = null;
        tool = null;
        gadgets = null;
        placedAt = input.getLongOr("placed_at", 0L);
        int way = input.getIntOr("mat", -1);
        mat = way < 0 ? null : Direction.from2DDataValue(way);
        matOut = mat != null && input.getBooleanOr("mat_out", false);
        matAt = input.getLongOr("mat_at", 0L);
        owner = input.read("owner", net.minecraft.core.UUIDUtil.CODEC).orElse(null);
    }
//?} else if >=1.21 {
/*    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (!bag.isEmpty()) tag.put("bag", bag.save(registries));
        tag.putLong("placed_at", placedAt);
        if (mat != null) {
            tag.putInt("mat", mat.get2DDataValue());
            tag.putBoolean("mat_out", matOut);
            tag.putLong("mat_at", matAt);
        }
        if (owner != null) tag.putUUID("owner", owner);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        bag = ItemStack.parseOptional(registries, tag.getCompound("bag"));
        contents = null;
        lantern = null;
        tool = null;
        gadgets = null;
        placedAt = tag.getLong("placed_at");
        mat = tag.contains("mat") ? Direction.from2DDataValue(tag.getInt("mat")) : null;
        matOut = mat != null && tag.getBoolean("mat_out");
        matAt = tag.getLong("mat_at");
        owner = tag.hasUUID("owner") ? tag.getUUID("owner") : null;
    }
*///?} else {
/*    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (!bag.isEmpty()) tag.put("bag", bag.save(new CompoundTag()));
        tag.putLong("placed_at", placedAt);
        if (mat != null) {
            tag.putInt("mat", mat.get2DDataValue());
            tag.putBoolean("mat_out", matOut);
            tag.putLong("mat_at", matAt);
        }
        if (owner != null) tag.putUUID("owner", owner);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        bag = ItemStack.of(tag.getCompound("bag"));
        contents = null;
        lantern = null;
        tool = null;
        gadgets = null;
        placedAt = tag.getLong("placed_at");
        mat = tag.contains("mat") ? Direction.from2DDataValue(tag.getInt("mat")) : null;
        matOut = mat != null && tag.getBoolean("mat_out");
        matAt = tag.getLong("mat_at");
        owner = tag.hasUUID("owner") ? tag.getUUID("owner") : null;
    }
*///?}

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
//? if >=1.21 {
    public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
        return saveWithoutMetadata(registries);
    }
//?} else {
/*    public CompoundTag getUpdateTag() {
        return saveWithoutMetadata();
    }
*///?}
}
