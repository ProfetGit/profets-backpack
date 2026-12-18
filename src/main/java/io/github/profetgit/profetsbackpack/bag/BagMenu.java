package io.github.profetgit.profetsbackpack.bag;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** The vanilla one-row container screen; bags and shulker boxes are refused. */
public final class BagMenu extends ChestMenu {
    private final ItemStack bag;

    public BagMenu(int id, Inventory inventory, BagContainer container) {
        super(MenuType.GENERIC_9x1, id, inventory, container, 1);
        this.bag = container.bag();
        for (int i = 0; i < BagContainer.SIZE; i++) {
            Slot old = slots.get(i);
            Slot slot = new Slot(container, i, old.x, old.y, Slot.Section.CONTAINER) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return stack.getItem().canFitInsideContainerItems();
                }
            };
            slot.index = old.index;
            slots.set(i, slot);
        }
    }

    public ItemStack bag() {
        return bag;
    }
}
