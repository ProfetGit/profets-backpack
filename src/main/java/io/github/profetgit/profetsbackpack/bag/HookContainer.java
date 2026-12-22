package io.github.profetgit.profetsbackpack.bag;

import java.util.List;
import java.util.function.Predicate;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;

/** One item hung on the outside of a bag stack (the lantern, the strapped tool); every change is written straight back onto the stack. */
public final class HookContainer extends SimpleContainer {
    private final ItemStack bag;
    private final Comp<List<ItemStack>> place;
    private final Predicate<ItemStack> takes;
    private final Runnable changed;

    private HookContainer(ItemStack bag, Comp<List<ItemStack>> place, Predicate<ItemStack> takes, Runnable changed) {
        super(1);
        this.bag = bag;
        this.place = place;
        this.takes = takes;
        this.changed = changed;
        getItems().set(0, Comp.one(place, bag));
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
        if (getItem(0).isEmpty()) place.remove(bag);
        else place.set(bag, getItems());
        changed.run();
    }
}
