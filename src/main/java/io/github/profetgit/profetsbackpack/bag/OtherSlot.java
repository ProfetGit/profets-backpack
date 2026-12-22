package io.github.profetgit.profetsbackpack.bag;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** A back slot of another mod (Trinkets, Curios), used instead of our own where there is one. */
public interface OtherSlot {
    boolean has(Player player);

    ItemStack worn(Player player);

    boolean put(Player player, ItemStack bag);

    ItemStack take(Player player);

    void changed(Player player);
}
