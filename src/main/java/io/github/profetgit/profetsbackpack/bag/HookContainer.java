package io.github.profetgit.profetsbackpack.bag;

import java.util.function.Predicate;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

/** One item hung on the outside of a bag stack (the lantern, the strapped tool); every change is written straight back onto the stack. */
public final class HookContainer extends SimpleContainer {
    private final ItemStack bag;
    private final DataComponentType<ItemContainerContents> place;
    private final Predicate<ItemStack> takes;
    private final Runnable changed;

    private HookContainer(ItemStack bag, DataComponentType<ItemContainerContents> place, Predicate<ItemStack> takes, Runnable changed) {
        super(1);
        this.bag = bag;
        this.place = place;
        this.takes = takes;
        this.changed = changed;
        bag.getOrDefault(place, ItemContainerContents.EMPTY).copyInto(getItems());
    }

    static HookContainer lantern(ItemStack bag, Runnable changed) {
        return new HookContainer(bag, Bags.LANTERN, Bags::isLantern, changed);
    }

    static HookContainer tool(ItemStack bag, Runnable changed) {
        return new HookContainer(bag, Bags.TOOL, Bags::isTool, changed);
    }

    @Override
    public int getMaxStackSize() {
        return 1;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return takes.test(stack);
    }

    @Override
    public void setChanged() {
        super.setChanged();
        if (getItem(0).isEmpty()) bag.remove(place);
        else bag.set(place, ItemContainerContents.fromItems(getItems()));
        changed.run();
    }
}
