package io.github.profetgit.profetsbackpack.bag;

import java.util.List;
import net.minecraft.core.NonNullList;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

/** The gadget slots of a bag stack; every change is written straight back onto the stack. */
public class GadgetContainer extends SimpleContainer {
    public static final int FILTER_SIZE = 9;
    private final ItemStack bag;
    private final Runnable changed;

    public GadgetContainer(int size, ItemStack bag, Runnable changed) {
        super(size);
        this.bag = bag;
        this.changed = changed;
        // a gadget saved past the last slot (netherite had four before 1.1.1) moves to a free one
        List<ItemStack> saved = bag.getOrDefault(Bags.GADGETS, ItemContainerContents.EMPTY).itemCopies().toList();
        for (int i = 0; i < saved.size() && i < size; i++) getItems().set(i, saved.get(i));
        for (int i = size; i < saved.size(); i++) {
            for (int j = 0; j < size && !saved.get(i).isEmpty(); j++) {
                if (!getItems().get(j).isEmpty()) continue;
                getItems().set(j, saved.get(i));
                break;
            }
        }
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

    /** Puts an item (or nothing) at a place of the list on the magnet or void gadget; past the end it turns the magnet's list round. */
    void setFilter(Item gadget, int index, ItemStack entry) {
        for (int slot = 0; slot < getContainerSize(); slot++) {
            if (!getItem(slot).is(gadget)) continue;
            ItemStack changed = getItem(slot).copy();
            if (index >= FILTER_SIZE) {
                if (gadget != Gadgets.MAGNET) return;
                if (changed.has(Bags.EXCEPT)) changed.remove(Bags.EXCEPT);
                else changed.set(Bags.EXCEPT, true);
            } else {
                NonNullList<ItemStack> list = NonNullList.withSize(FILTER_SIZE, ItemStack.EMPTY);
                changed.getOrDefault(Bags.FILTER, ItemContainerContents.EMPTY).copyInto(list);
                list.set(index, entry.isEmpty() ? ItemStack.EMPTY : new ItemStack(entry.getItem()));
                if (list.stream().allMatch(ItemStack::isEmpty)) changed.remove(Bags.FILTER);
                else changed.set(Bags.FILTER, ItemContainerContents.fromItems(list));
            }
            setItem(slot, changed);
            return;
        }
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
