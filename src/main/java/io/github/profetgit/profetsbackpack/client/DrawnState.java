package io.github.profetgit.profetsbackpack.client;

import net.minecraft.world.item.ItemStack;

/** What {@code EntityRenderStateMixin} adds to the picture of an entity that is about to be drawn. */
public interface DrawnState {
    /** The bag an armour stand wears. */
    ItemStack profets_backpack$bag();

    void profets_backpack$bag(ItemStack bag);

    /** Lies under a bedroll's cover, so only the head shows. */
    boolean profets_backpack$covered();

    void profets_backpack$covered(boolean covered);
}
