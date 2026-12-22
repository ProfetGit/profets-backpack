package io.github.profetgit.profetsbackpack.bag;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/** Where the bag on someone's back is kept: saved with them, and seen by everyone who sees them. */
public interface BackStore {
    /** The stack itself, or empty; never null. */
    ItemStack get(LivingEntity wearer);

    /** Empty takes the bag off. Every call tells the clients, also for the same stack again. */
    void set(LivingEntity wearer, ItemStack bag);

    /** Menu code emptied the stack in place: forget it. */
    default void tidy(LivingEntity wearer) {
        if (get(wearer).isEmpty()) set(wearer, ItemStack.EMPTY);
    }
}
