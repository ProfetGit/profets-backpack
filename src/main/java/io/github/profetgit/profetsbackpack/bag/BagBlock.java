package io.github.profetgit.profetsbackpack.bag;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.network.chat.Component;
//? if >=26.1 {
import net.minecraft.world.attribute.BedRule;
import net.minecraft.world.attribute.EnvironmentAttribute;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.AbstractBedBlock;
//?} else {
/*import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.BedBlock;
*///?}
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A bag standing on the ground. FACING is where its outer face looks. */
//? if >=26.1 {
public final class BagBlock extends AbstractBedBlock implements EntityBlock {
    public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;
//?} else {
/*public final class BagBlock extends BedBlock {
    public static final net.minecraft.world.level.block.state.properties.DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
*///?}
    public static final BooleanProperty OPEN = BooleanProperty.create("open");
    /** What the hung lantern gives; the block lights up like it. */
    public static final net.minecraft.world.level.block.state.properties.IntegerProperty LIGHT = net.minecraft.world.level.block.state.properties.IntegerProperty.create("light", 0, 15);
    private final Tier tier;
    private final VoxelShape ns, ew;

    public BagBlock(Tier tier, Properties properties) {
//? if >=26.1 {
        super(properties);
//?} else {
/*        super(net.minecraft.world.item.DyeColor.GREEN, properties);
*///?}
        this.tier = tier;
        BagDims d = tier.dims;
        // model units are half pixels, before the bag is scaled up
        double w = (d.x1 - d.x0) / 4 * Tier.SIZE, deep = (d.z1 - d.z0) / 4 * Tier.SIZE, h = d.top / 2 * Tier.SIZE;
        ns = Block.box(8 - w, 0, 8 - deep, 8 + w, h, 8 + deep);
        ew = Block.box(8 - deep, 0, 8 - w, 8 + deep, h, 8 + w);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(PART, BedPart.FOOT)
            .setValue(OCCUPIED, false).setValue(OPEN, false).setValue(LIGHT, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(OPEN, LIGHT);
    }

    // a bag is a one-block "bed" so the game's sleeping code accepts it; it never joins a second half and never sets the spawn
//? if >=26.1 {
    @Override
    protected EnvironmentAttribute<BedRule> getBedEnvironmentAttribute() {
        return EnvironmentAttributes.BED_RULE;
    }

    @Override
    public BedRule getBedRule(Level level, BlockPos pos) {
        return Bedroll.rule(super.getBedRule(level, pos));
    }

    @Override
    protected InteractionResult destroyOnUse(BlockState state, Level level, BlockPos pos, Player player) {
        return InteractionResult.FAIL;
    }

    @Override
    protected void destroyOnLeave(Level level, BlockPos pos) {}
    //? if forge && <26.4 {
    /*// this Forge counts only the game's own bed class, and wakes nobody properly on anything else
    @Override
    public boolean isBed(BlockState state, BlockGetter level, BlockPos pos, net.minecraft.world.entity.Entity sleeper) {
        return true;
    }
    *///?}
//?} else {
/*    @Override
    public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, float distance) {
        entity.causeFallDamage(distance, 1.0F, level.damageSources().fall());
    }

    @Override
    public void updateEntityAfterFallOn(BlockGetter level, Entity entity) {
        entity.setDeltaMovement(entity.getDeltaMovement().multiply(1, 0, 1));
    }

    /^* Breaking, lost support, /setblock: the bag comes out as one item. ^/
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState now, boolean moved) {
        if (!state.is(now.getBlock()) && level.getBlockEntity(pos) instanceof BagBlockEntity bag && !bag.bag().isEmpty()) Block.popResource(level, pos, bag.take());
        super.onRemove(state, level, pos, now, moved);
    }
*///?}

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity by, ItemStack stack) {}


    public Tier tier() {
        return tier;
    }

    /**
     * The game gives a sneaking click to what the hands hold, either hand, instead of to the block.
     * With the main hand empty it is meant for a bag all the same.
     */
    public static boolean takesClick(Player player, InteractionHand hand, BlockHitResult hit) {
        return hand == InteractionHand.MAIN_HAND && player.getMainHandItem().isEmpty()
            && player.level().getBlockState(hit.getBlockPos()).getBlock() instanceof BagBlock;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BagBlockEntity(pos, state);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(FACING).getAxis() == Direction.Axis.Z ? ns : ew;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return Block.canSupportCenter(level, pos.below(), Direction.UP);
    }

    @Override
//? if >=26.1 {
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction toNeighbour,
                                     BlockPos neighbourPos, BlockState neighbour, RandomSource random) {
//?} else {
/*    protected BlockState updateShape(BlockState state, Direction toNeighbour, BlockState neighbour, LevelAccessor level, BlockPos pos, BlockPos neighbourPos) {
*///?}
        return toNeighbour == Direction.DOWN && !canSurvive(state, level, pos) ? Blocks.AIR.defaultBlockState() : state;
    }

    @Override
//? if >=1.21 {
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
//?} else {
/*    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, net.minecraft.world.InteractionHand hand, BlockHitResult hit) {
*///?}
        if (player.isSpectator()) return InteractionResult.PASS;
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (player instanceof ServerPlayer server && level.getBlockEntity(pos) instanceof BagBlockEntity bag) {
            if (!player.isShiftKeyDown() && Gadgets.has(bag.bag(), Gadgets.BEDROLL) && onRoll(state, level, pos, hit)) sleep(server, state, pos);
            else if (player.isShiftKeyDown()) Carry.sneakClick(server, bag);
            else Carry.openPlaced(server, bag);
        }
        return Bags.done(level);
    }

    /** The rolled mat is the top rim of the bag: a click on its top face or the top two model pixels of a side. */
    private boolean onRoll(BlockState state, Level level, BlockPos pos, BlockHitResult hit) {
        double top = getShape(state, level, pos, CollisionContext.empty()).max(Direction.Axis.Y);
        return hit.getLocation().y - pos.getY() >= top - 2.0 * Tier.SIZE / 16;
    }

    private void sleep(ServerPlayer player, BlockState state, BlockPos pos) {
        ServerLevel level = player.level();
        boolean taken = state.getValue(OCCUPIED) && level.players().stream().anyMatch(p -> p.getSleepingPos().filter(pos::equals).isPresent());
        if (taken) {
            player.sendOverlayMessage(Component.translatable("block.minecraft.bed.occupied"));
            return;
        }
//? if >=26.1 {
        BedRule rule = getBedRule(level, pos);
        if (!rule.canSleep(level)) {
            rule.errorMessage().ifPresent(player::sendOverlayMessage);
            openInstead(player, level, pos);
            return;
        }
//?} else {
/*        Component no = Bedroll.refuses(level);
        if (no != null) {
            player.sendOverlayMessage(no);
            openInstead(player, level, pos);
            return;
        }
*///?}
        Direction way = Bedroll.room(level, pos, state.getValue(FACING));
        if (way == null) Carry.say(player, "no_bedroll_room");
        else if (level.getBlockEntity(pos) instanceof BagBlockEntity bag) bag.rollOut(way, player);
    }

    private static void openInstead(ServerPlayer player, ServerLevel level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof BagBlockEntity bag) Carry.openPlaced(player, bag);
    }

    /** The bedroll is out: into it, head against the bag. The game's own checks (monsters, distance) come now. */
    void lieDown(ServerPlayer player, BlockState state, BlockPos pos, Direction way) {
//? if >=26.1 {
        player.startSleepInBed(this, state.setValue(FACING, way.getOpposite()), getBedRule(player.level(), pos), pos).ifLeft(problem -> {
            if (problem.message() != null) player.sendOverlayMessage(problem.message());
        });
//?} else {
/*        player.startSleepInBed(pos).ifLeft(problem -> {
            if (problem.getMessage() != null) player.sendOverlayMessage(problem.getMessage());
        });
*///?}
    }

//? if >=26.1 {
    @Override
    public void onStopSleeping(Level level, BlockPos pos) {
        super.onStopSleeping(level, pos);
//?} else {
/*    public void onStopSleeping(Level level, BlockPos pos) {
*///?}
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof BagBlockEntity bag) bag.rollUp();
    }

    /** Closes the flap if the last viewer went without saying so (crash, restart). */
    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.getBlockEntity(pos) instanceof BagBlockEntity bag) {
            bag.recheck();
            bag.tickMat();
        }
    }
}
