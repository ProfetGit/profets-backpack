package io.github.profetgit.profetsbackpack.bag;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.ContainerUser;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

/** The slots of one bag stack; every change is written straight back onto the stack. */
public class BagContainer extends SimpleContainer {
    private final ItemStack bag;
    private final Runnable changed;
    private final java.util.function.Predicate<Player> valid;

    private final Tier tier;

    public BagContainer(Tier tier, ItemStack bag, java.util.function.Predicate<Player> valid, Runnable changed) {
        super(rows(tier, bag) * 9);
        this.tier = tier;
        this.bag = bag;
        this.valid = valid;
        this.changed = changed;
        bag.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyInto(getItems());
        List<Integer> extra = bag.getOrDefault(Bags.EXTRA, List.of());
        for (int i = 0; i < extra.size() && i < getContainerSize(); i++) if (!getItems().get(i).isEmpty()) getItems().get(i).grow(extra.get(i));
    }

    /** The rows this bag has: what the pack says, but never fewer than its things need. */
    static int rows(Tier tier, ItemStack bag) {
        int used = (int) bag.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).itemCopies().count();
        return Math.clamp((used + 8) / 9, tier.rows(), 6);
    }

    /** How many of an item are in a bag. */
    static int count(ItemStack bag, Item item) {
        List<ItemStack> all = bag.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).itemCopies().toList();
        List<Integer> extra = bag.getOrDefault(Bags.EXTRA, List.of());
        int total = 0;
        for (int i = 0; i < all.size(); i++) if (all.get(i).is(item)) total += all.get(i).getCount() + (i < extra.size() ? extra.get(i) : 0);
        return total;
    }

    @Override
    public int getMaxStackSize(ItemStack stack) {
        return Gadgets.limit(Gadgets.has(bag, Gadgets.POCKETS), stack);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        // the game's own version cuts a stack to size: one that was already bigger must never lose anything
        stack.limitSize(Math.max(getMaxStackSize(stack), getItem(slot) == stack ? stack.getCount() : 0));
        getItems().set(slot, stack);
        setChanged();
    }

    public Tier tier() {
        return tier;
    }

    public ItemStack bag() {
        return bag;
    }

    @Override
    public void setChanged() {
        super.setChanged();
        List<ItemStack> normal = new ArrayList<>();
        List<Integer> extra = new ArrayList<>();
        boolean big = false;
        for (ItemStack stack : getItems()) {
            int more = Math.max(0, stack.getCount() - stack.getMaxStackSize());
            normal.add(more > 0 ? stack.copyWithCount(stack.getMaxStackSize()) : stack);
            extra.add(more);
            big |= more > 0;
        }
        bag.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(normal));
        if (big) bag.set(Bags.EXTRA, List.copyOf(extra));
        else bag.remove(Bags.EXTRA);
        changed.run();
    }

    @Override
    public boolean stillValid(Player player) {
        return valid.test(player);
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return Gadgets.allowed(stack);
    }
}
