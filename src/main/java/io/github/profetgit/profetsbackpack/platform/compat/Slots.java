package io.github.profetgit.profetsbackpack.platform.compat;

import io.github.profetgit.profetsbackpack.bag.Bags;
import io.github.profetgit.profetsbackpack.bag.OtherSlot;
import java.util.List;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** A mod's back slot seen as a row of places for a stack: finding the bag in it is the same whoever made it. */
public abstract class Slots implements OtherSlot {
    abstract int size(Player player);

    abstract ItemStack get(Player player, int slot);

    abstract void set(Player player, int slot, ItemStack stack);

    private int find(Player player) {
        for (int i = 0, n = size(player); i < n; i++) if (Bags.isBag(get(player, i))) return i;
        return -1;
    }

    @Override
    public boolean has(Player player) {
        return size(player) > 0;
    }

    @Override
    public ItemStack worn(Player player) {
        int slot = find(player);
        return slot < 0 ? ItemStack.EMPTY : get(player, slot);
    }

    @Override
    public boolean put(Player player, ItemStack bag) {
        for (int i = 0, n = size(player); i < n; i++) {
            if (!get(player, i).isEmpty()) continue;
            set(player, i, bag);
            return true;
        }
        return false;
    }

    @Override
    public ItemStack take(Player player) {
        int slot = find(player);
        if (slot < 0) return ItemStack.EMPTY;
        ItemStack bag = get(player, slot);
        set(player, slot, ItemStack.EMPTY);
        return bag;
    }

    @Override
    public void changed(Player player) {}

    /** Several such mods at once: the first with a bag or a free place counts. */
    public record Several(List<OtherSlot> all) implements OtherSlot {
        @Override
        public boolean has(Player player) {
            return all.stream().anyMatch(slot -> slot.has(player));
        }

        @Override
        public ItemStack worn(Player player) {
            for (OtherSlot slot : all) {
                ItemStack bag = slot.worn(player);
                if (!bag.isEmpty()) return bag;
            }
            return ItemStack.EMPTY;
        }

        @Override
        public boolean put(Player player, ItemStack bag) {
            for (OtherSlot slot : all) if (slot.put(player, bag)) return true;
            return false;
        }

        @Override
        public ItemStack take(Player player) {
            for (OtherSlot slot : all) {
                ItemStack bag = slot.take(player);
                if (!bag.isEmpty()) return bag;
            }
            return ItemStack.EMPTY;
        }

        @Override
        public void changed(Player player) {
            all.forEach(slot -> slot.changed(player));
        }
    }
}
