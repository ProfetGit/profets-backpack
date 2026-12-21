package io.github.profetgit.profetsbackpack.bag;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

/** The one lantern slot of a bag stack; every change is written straight back onto the stack. */
public class LanternContainer extends SimpleContainer {
    private final ItemStack bag;
    private final Runnable changed;

    public LanternContainer(ItemStack bag, Runnable changed) {
        super(1);
        this.bag = bag;
        this.changed = changed;
        bag.getOrDefault(Bags.LANTERN, ItemContainerContents.EMPTY).copyInto(getItems());
    }

    @Override
    public int getMaxStackSize() {
        return 1;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return Bags.isLantern(stack);
    }

    @Override
    public void setChanged() {
        super.setChanged();
        ItemStack lantern = getItem(0);
        if (lantern.isEmpty()) bag.remove(Bags.LANTERN);
        else bag.set(Bags.LANTERN, ItemContainerContents.fromItems(getItems()));
        changed.run();
    }
}
