package io.github.profetgit.profetsbackpack.bag;

import io.github.profetgit.profetsbackpack.ProfetsBackpack;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
//? if >=26.1 {
import net.minecraft.world.attribute.BedRule;
//?}
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** What sleeping on a bag's bedroll allows: a bed's night and thunder rule, no spawn point, and no sleeping where beds explode. */
public final class Bedroll {
//? if >=26.1 {
    public static final BedRule REFUSED = new BedRule(BedRule.Rule.NEVER, BedRule.Rule.NEVER, false, false,
        Optional.of(Component.translatable("message." + ProfetsBackpack.ID + ".bedroll_dimension")));
//?}

    /** From the click until the bedroll lies flat and the player lies down. */
    public static final int OUT_TICKS = 13;

    private Bedroll() {}

    /** Two free cells of solid ground beside the bag: in front of it first, then its sides, then behind; null when there are none. */
    static Direction room(Level level, BlockPos pos, Direction front) {
        for (Direction way : new Direction[] {front, front.getClockWise(), front.getCounterClockWise(), front.getOpposite()}) {
            if (free(level, pos.relative(way)) && free(level, pos.relative(way, 2))) return way;
        }
        return null;
    }

    private static boolean free(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.getCollisionShape(level, pos).isEmpty() && state.getFluidState().isEmpty()
            && level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
    }

    /** The bag a sleeper lies beside, when its bedroll has been out. */
    public static BagBlockEntity under(Level level, BlockPos bed) {
        return level.getBlockEntity(bed) instanceof BagBlockEntity bag && bag.mat() != null ? bag : null;
    }

//? if >=26.1 {
    /** The rule of a dimension's bed, turned into the bedroll's: never sets the spawn, and refuses where the bed would not work. */
    public static BedRule rule(BedRule bed) {
        if (bed.destroyOnUse() || bed.canSleep() == BedRule.Rule.NEVER) return REFUSED;
        return new BedRule(bed.canSleep(), BedRule.Rule.NEVER, false, false, bed.errorMessage());
    }
//?} else {
/*    /^* Why nobody can sleep here now, or null when they can: the game's own bed rules, asked before the bedroll is rolled out. ^/
    public static Component refuses(Level level) {
        if (!level.dimensionType().bedWorks()) return Component.translatable("message." + ProfetsBackpack.ID + ".bedroll_dimension");
        return level.isDay() ? net.minecraft.world.entity.player.Player.BedSleepingProblem.NOT_POSSIBLE_NOW.getMessage() : null;
    }
*///?}
}
