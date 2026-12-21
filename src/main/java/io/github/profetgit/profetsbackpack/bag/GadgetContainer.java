package io.github.profetgit.profetsbackpack.bag;

import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

/** The gadget slots of a bag stack; every change is written straight back onto the stack. */
public class GadgetContainer extends SimpleContainer {
    private final ItemStack bag;
    private final Runnable changed;

    public GadgetContainer(int size, ItemStack bag, Runnable changed) {
        super(size);
        this.bag = bag;
        this.changed = changed;
        bag.getOrDefault(Bags.GADGETS, ItemContainerContents.EMPTY).copyInto(getItems());
    }

    public ItemStack bag() {
        return bag;
    }

    @Override
    public int getMaxStackSize() {
        return 1;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return Gadgets.accepts(this, slot, stack);
    }

    @Override
    public void setChanged() {
        super.setChanged();
        if (isEmpty()) bag.remove(Bags.GADGETS);
        else bag.set(Bags.GADGETS, ItemContainerContents.fromItems(getItems()));
        if (!Gadgets.has(bag, Gadgets.MAGNET)) bag.remove(Bags.MAGNET_ON);
        changed.run();
    }

    public boolean magnetOn() {
        return Gadgets.magnetOn(bag);
    }

    public void toggleMagnet() {
        if (!Gadgets.has(bag, Gadgets.MAGNET)) return;
        bag.set(Bags.MAGNET_ON, !Gadgets.magnetOn(bag));
        changed.run();
    }
}
