package io.github.profetgit.profetsbackpack.bag;

import io.github.profetgit.profetsbackpack.ProfetsBackpack;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
//? if >=1.21 {
import net.minecraft.world.item.crafting.CraftingInput;
//?}
import net.minecraft.world.item.crafting.RecipeType;

/** The vanilla chest screen with one, three or six rows, and a slim tab to the right: the lantern and the tool strap, then the gadget slots. */
public final class BagMenu extends ChestMenu {
    public static final int LANTERN_X = 180, LANTERN_Y = 18;
    public static final int TOOL_X = 180, TOOL_Y = 36;
    /** The crafting grid on the tab to the left, and its result under it. */
    public static final int CRAFT_X = -56, CRAFT_Y = 18, RESULT_X = -38, RESULT_Y = 76;
    public static final int GADGET_X = 180, GADGET_Y = 58, GADGET_STEP = 18;
    private static final Identifier NO_LANTERN = ProfetsBackpack.id("container/slot/lantern");
    private final ItemStack bag;
    private final Container gadgets;
    private final int lanternIndex;
    private final int gadgetIndex;
    private final int toolIndex;
    private final Container tool;
    private final Container contents;
    private final int craftIndex;
    private final Player player;
    private final TransientCraftingContainer grid = new TransientCraftingContainer(this, 3, 3);
    private final ResultContainer result = new ResultContainer();
    private final DataSlot magnet = addDataSlot(DataSlot.standalone());

    /** Client side: empty containers, filled by the server's slot updates. */
    public BagMenu(int id, Inventory inventory, int opening) {
        this(id, inventory, Tier.values()[opening & 15], new SimpleContainer((opening >> 4) * 9) {
            @Override
//? if >=1.21 {
            public int getMaxStackSize(ItemStack stack) {
//?} else {
/*            public int getMaxStackSize() {
*///?}
                return Integer.MAX_VALUE; // shows what the server says; the slot knows the limit
            }
        }, new SimpleContainer(1), new SimpleContainer(1), new SimpleContainer(Tier.values()[opening & 15].gadgetSlots), ItemStack.EMPTY);
    }

    /** What the client needs to build the same menu: tier and rows. */
    static int opening(Tier tier, int rows) {
        return tier.ordinal() | rows << 4;
    }

    public BagMenu(int id, Inventory inventory, Tier tier, Container container, Container lantern, Container tool, Container gadgets, ItemStack bag) {
        super(Bags.MENU, id, inventory, container, container.getContainerSize() / 9);
        this.player = inventory.player;
        this.tool = tool;
        this.contents = container;
        this.bag = bag;
        this.gadgets = gadgets;
        for (int i = 0; i < container.getContainerSize(); i++) {
            Slot old = slots.get(i);
            Slot slot = new Slot(container, i, old.x, old.y, Slot.Section.CONTAINER) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return Gadgets.allowed(stack);
                }

                @Override
                public int getMaxStackSize(ItemStack stack) {
                    return Gadgets.limit(Gadgets.holds(gadgets, Gadgets.POCKETS), stack);
                }

                /** Never more than a normal stack at a time leaves a big one. */
                @Override
                public ItemStack remove(int amount) {
                    return super.remove(Math.min(amount, getItem().getMaxStackSize()));
                }
            };
            slot.index = old.index;
            slots.set(i, slot);
        }
        lanternIndex = slots.size();
        // the screen makes one clickable box per section: in the bag's own section it would cover the magnet switch
        addSlot(new Slot(lantern, 0, LANTERN_X, LANTERN_Y, Slot.Section.EQUIPMENT) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return Bags.isLantern(stack);
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }

            @Override
//? if >=26.1 {
            public Identifier getNoItemIcon() {
                return NO_LANTERN;
            }
//?} else {
/*            public com.mojang.datafixers.util.Pair<Identifier, Identifier> getNoItemIcon() {
                return com.mojang.datafixers.util.Pair.of(net.minecraft.world.inventory.InventoryMenu.BLOCK_ATLAS, NO_LANTERN);
            }
*///?}
        });
        gadgetIndex = slots.size();
        for (int i = 0; i < gadgets.getContainerSize(); i++) {
            addSlot(new Slot(gadgets, i, GADGET_X, GADGET_Y + i * GADGET_STEP, Slot.Section.EQUIPMENT) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return Gadgets.accepts(container, getContainerSlot(), stack);
                }

                /** Deep Pockets stay in while a stack needs them. */
                @Override
                public boolean mayPickup(Player player) {
                    return !getItem().is(Gadgets.POCKETS) || !big();
                }

                @Override
                public int getMaxStackSize() {
                    return 1;
                }
            });
        }
        toolIndex = slots.size();
        addSlot(new Slot(tool, 0, TOOL_X, TOOL_Y, Slot.Section.EQUIPMENT) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return Bags.isTool(stack);
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });
        craftIndex = slots.size();
        addSlot(new ResultSlot(player, grid, result, 0, RESULT_X, RESULT_Y) {
            @Override
            public boolean isActive() {
                return crafting();
            }
        });
        for (int i = 0; i < 9; i++) {
            addSlot(new Slot(grid, i, CRAFT_X + i % 3 * 18, CRAFT_Y + i / 3 * 18, Slot.Section.INPUT) {
                @Override
                public boolean isActive() {
                    return crafting();
                }

                @Override
                public boolean mayPlace(ItemStack stack) {
                    return crafting();
                }
            });
        }
        if (gadgets instanceof GadgetContainer server) magnet.set(server.magnetOn() ? 1 : 0);
    }

    /** Whether the crafting gadget is in, and with it the grid. */
    public boolean crafting() {
        return Gadgets.holds(gadgets, Gadgets.CRAFTING);
    }

    private boolean big() {
        for (int i = 0; i < contents.getContainerSize(); i++) if (big(contents.getItem(i))) return true;
        return false;
    }

    private static boolean big(ItemStack stack) {
        return stack.getCount() > stack.getMaxStackSize();
    }

    public int craftIndex() {
        return craftIndex;
    }

    /** The magnet or void gadget in this bag, or empty: its list and mode are on it. */
    public ItemStack gadget(Item gadget) {
        return Gadgets.find(gadgets, gadget);
    }

    void setFilter(boolean ofMagnet, int index) {
        if (gadgets instanceof GadgetContainer server && index >= 0) server.setFilter(ofMagnet ? Gadgets.MAGNET : Gadgets.VOID, index, getCarried());
    }

    @Override
    public void slotsChanged(Container changed) {
        super.slotsChanged(changed);
        if (changed != grid || !(player instanceof ServerPlayer server)) return;
        ServerLevel level = server.level();
        ItemStack made = ItemStack.EMPTY;
//? if >=26.1 {
        CraftingInput input = grid.asCraftInput();
        var recipe = level.getServer().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level);
        if (recipe.isPresent() && result.setRecipeUsed(server, recipe.get())) {
            ItemStack stack = recipe.get().value().assemble(input);
//?} else if >=1.21 {
/*        CraftingInput input = grid.asCraftInput();
        var recipe = level.getServer().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level);
        if (recipe.isPresent() && result.setRecipeUsed(level, server, recipe.get())) {
            ItemStack stack = recipe.get().value().assemble(input, level.registryAccess());
*///?} else {
/*        var recipe = level.getServer().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, level);
        if (recipe.isPresent() && result.setRecipeUsed(level, server, recipe.get())) {
            ItemStack stack = recipe.get().assemble(grid, level.registryAccess());
*///?}
            if (stack.isItemEnabled(level.enabledFeatures())) made = stack;
        }
        result.setItem(0, made);
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        if (player instanceof ServerPlayer) clearContainer(player, grid);
    }

    @Override
    public boolean canTakeItemForPickAll(ItemStack carried, Slot target) {
        return target.container != result && super.canTakeItemForPickAll(carried, target);
    }

    /** The game's own clicks would carry off or swap a whole big stack: those two are done here. */
    @Override
    public void clicked(int index, int button, ContainerInput input, Player player) {
        if (index >= 0 && index < contents.getContainerSize() && big(slots.get(index).getItem())) {
            Slot slot = slots.get(index);
            if (input == ContainerInput.SWAP) {
                if ((button >= 0 && button < 9 || button == 40) && player.getInventory().getItem(button).isEmpty()) {
                    player.getInventory().setItem(button, slot.remove(slot.getItem().getMaxStackSize()));
                }
                return;
            }
            if (input == ContainerInput.PICKUP && !getCarried().isEmpty() && !ItemStack.isSameItemSameComponents(getCarried(), slot.getItem())) return;
        }
        super.clicked(index, button, input, player);
    }

    public int gadgetSlots() {
        return gadgets.getContainerSize();
    }

    public int lanternIndex() {
        return lanternIndex;
    }

    public int toolIndex() {
        return toolIndex;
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
        if (!crafting() && !grid.isEmpty() && player instanceof ServerPlayer) clearContainer(player, grid);
        super.broadcastChanges();
    }

    public ItemStack bag() {
        return bag;
    }

    /** The game's own, except that a slot's own limit counts: Forge and older versions never fill past a normal stack. */
    @Override
    protected boolean moveItemStackTo(ItemStack stack, int start, int end, boolean backwards) {
        boolean moved = false;
        for (int pass = stack.isStackable() ? 0 : 1; pass < 2 && !stack.isEmpty(); pass++) {
            for (int n = 0; n < end - start && !stack.isEmpty(); n++) {
                Slot slot = slots.get(backwards ? end - 1 - n : start + n);
                ItemStack there = slot.getItem();
                if (pass == 0 && !there.isEmpty() && ItemStack.isSameItemSameComponents(stack, there)) {
                    int more = Math.min(stack.getCount(), slot.getMaxStackSize(there) - there.getCount());
                    if (more <= 0) continue;
                    stack.shrink(more);
                    there.grow(more);
                    slot.setChanged();
                    moved = true;
                } else if (pass == 1 && there.isEmpty() && slot.mayPlace(stack)) {
                    slot.setByPlayer(stack.split(Math.min(stack.getCount(), slot.getMaxStackSize(stack))));
                    slot.setChanged();
                    return true;
                }
            }
        }
        return moved;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        boolean extra = index >= lanternIndex;
        if (slot.hasItem() && !extra) {
            ItemStack stack = slot.getItem();
            Slot lantern = slots.get(lanternIndex);
            // a lantern in the bag or inventory goes onto the hook first, a tool onto the strap, a gadget into a free gadget slot
            if (Bags.isLantern(stack) && !lantern.hasItem()) {
                lantern.set(stack.split(1));
                slot.setChanged();
                return ItemStack.EMPTY;
            }
            if (Bags.isTool(stack) && !slots.get(toolIndex).hasItem()) {
                slots.get(toolIndex).set(stack.split(1));
                slot.setChanged();
                return ItemStack.EMPTY;
            }
            if (stack.is(Gadgets.TAG) && moveItemStackTo(stack, gadgetIndex, gadgetIndex + gadgets.getContainerSize(), false)) {
                slot.setChanged();
                return ItemStack.EMPTY;
            }
        }
        if (index == craftIndex) {
            if (!slot.hasItem()) return ItemStack.EMPTY;
            ItemStack stack = slot.getItem(), before = stack.copy();
            stack.getItem().onCraftedBy(stack, player);
            // what was made goes to you first, then into the bag; only whole results
            if (!moveItemStackTo(stack, getRowCount() * 9, lanternIndex, true) && !moveItemStackTo(stack, 0, getRowCount() * 9, false)) return ItemStack.EMPTY;
            slot.onQuickCraft(stack, before);
            if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
            else slot.setChanged();
            if (stack.getCount() == before.getCount()) return ItemStack.EMPTY;
            slot.onTake(player, stack);
            player.drop(stack, false, Prediction.PREDICTED);
            return before;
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
