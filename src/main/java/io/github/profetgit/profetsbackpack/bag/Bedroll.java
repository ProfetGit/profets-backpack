package io.github.profetgit.profetsbackpack.bag;

import io.github.profetgit.profetsbackpack.ProfetsBackpack;
import java.util.Optional;
import net.minecraft.network.chat.Component;
import net.minecraft.world.attribute.BedRule;

/** What sleeping on a bag's bedroll allows: a bed's night and thunder rule, no spawn point, and no sleeping where beds explode. */
public final class Bedroll {
    public static final BedRule REFUSED = new BedRule(BedRule.Rule.NEVER, BedRule.Rule.NEVER, false, false,
        Optional.of(Component.translatable("message." + ProfetsBackpack.ID + ".bedroll_dimension")));

    private Bedroll() {}

    /** The rule of a dimension's bed, turned into the bedroll's: never sets the spawn, and refuses where the bed would not work. */
    public static BedRule rule(BedRule bed) {
        if (bed.destroyOnUse() || bed.canSleep() == BedRule.Rule.NEVER) return REFUSED;
        return new BedRule(bed.canSleep(), BedRule.Rule.NEVER, false, false, bed.errorMessage());
    }
}
