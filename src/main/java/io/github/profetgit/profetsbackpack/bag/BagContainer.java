package io.github.profetgit.profetsbackpack.bag;

import java.util.function.BooleanSupplier;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.ContainerUser;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

/** The slots of one bag stack; every change is written straight back onto the stack. */
public class BagContainer extends SimpleContainer {
    private final ItemStack bag;
    private final Runnable changed;
    private final java.util.function.Predicate<Player> valid;

    private final Tier tier;

    public BagContainer(Tier tier, ItemStack bag, java.util.function.Predicate<Player> valid, Runnable changed) {
        super(tier.size());
        this.tier = tier;
        this.bag = bag;
        this.valid = valid;
        this.changed = changed;
        bag.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyInto(getItems());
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
        bag.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(getItems()));
        changed.run();
    }

    @Override
    public boolean stillValid(Player player) {
        return valid.test(player);
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return stack.getItem().canFitInsideContainerItems();
    }
}
