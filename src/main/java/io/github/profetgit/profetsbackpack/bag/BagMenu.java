package io.github.profetgit.profetsbackpack.bag;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** The vanilla chest screen with one, three or six rows, and a tab to the right: a lantern slot, then the gadget slots. */
public final class BagMenu extends ChestMenu {
    public static final int LANTERN_X = 180, LANTERN_Y = 18;
    public static final int GADGET_X = 180, GADGET_Y = 50, GADGET_STEP = 20;
    private final ItemStack bag;
    private final Container gadgets;
    private final int lanternIndex;
    private final int gadgetIndex;
    private final DataSlot magnet = addDataSlot(DataSlot.standalone());

    /** Client side: empty containers, filled by the server's slot updates. */
    public BagMenu(int id, Inventory inventory, Tier tier) {
        this(id, inventory, tier, new SimpleContainer(tier.size()), new SimpleContainer(1),
            new SimpleContainer(tier.gadgetSlots), ItemStack.EMPTY);
    }

    public BagMenu(int id, Inventory inventory, Tier tier, Container container, Container lantern, Container gadgets, ItemStack bag) {
        super(Bags.MENU, id, inventory, container, tier.rows);
        this.bag = bag;
        this.gadgets = gadgets;
        for (int i = 0; i < container.getContainerSize(); i++) {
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
        lanternIndex = slots.size();
        addSlot(new Slot(lantern, 0, LANTERN_X, LANTERN_Y, Slot.Section.CONTAINER) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return Bags.isLantern(stack);
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });
        gadgetIndex = slots.size();
        for (int i = 0; i < gadgets.getContainerSize(); i++) {
            addSlot(new Slot(gadgets, i, GADGET_X, GADGET_Y + i * GADGET_STEP, Slot.Section.CONTAINER) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return Gadgets.accepts(container, getContainerSlot(), stack);
                }

                @Override
                public int getMaxStackSize() {
                    return 1;
                }
            });
        }
        if (gadgets instanceof GadgetContainer server) magnet.set(server.magnetOn() ? 1 : 0);
    }

    public int gadgetSlots() {
        return gadgets.getContainerSize();
    }

    public int gadgetIndex() {
        return gadgetIndex;
    }

    public boolean magnetOn() {
        return magnet.get() != 0;
    }

    public void toggleMagnet() {
        if (gadgets instanceof GadgetContainer server) server.toggleMagnet();
    }

    @Override
    public void broadcastChanges() {
        if (gadgets instanceof GadgetContainer server) magnet.set(server.magnetOn() ? 1 : 0);
        super.broadcastChanges();
    }

    public ItemStack bag() {
        return bag;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        boolean extra = index >= lanternIndex;
        if (slot.hasItem() && !extra) {
            ItemStack stack = slot.getItem();
            Slot lantern = slots.get(lanternIndex);
            // a lantern in the bag or inventory goes onto the hook first, a gadget into a free gadget slot
            if (Bags.isLantern(stack) && !lantern.hasItem()) {
                lantern.set(stack.split(1));
                slot.setChanged();
                return ItemStack.EMPTY;
            }
            if (stack.is(Gadgets.TAG) && moveItemStackTo(stack, gadgetIndex, gadgetIndex + gadgets.getContainerSize(), false)) {
                slot.setChanged();
                return ItemStack.EMPTY;
            }
        }
        if (extra) {
            if (slot.hasItem() && moveItemStackTo(slot.getItem(), getRowCount() * 9, lanternIndex, true)) {
                slot.setChanged();
            }
            return ItemStack.EMPTY;
        }
        return super.quickMoveStack(player, index);
    }
}
