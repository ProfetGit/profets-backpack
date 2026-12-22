package io.github.profetgit.profetsbackpack.bag;

import io.github.profetgit.profetsbackpack.platform.Platform;
import io.github.profetgit.profetsbackpack.ProfetsBackpack;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** The back slot of the player inventory. It holds nothing itself: it reads and writes {@link Bags#BACK}. */
public final class BackSlot extends Slot {
    public static final int X = 77, Y = 44;
    /** On the creative inventory tab it mirrors the shield slot. */
    public static final int CREATIVE_X = 127, CREATIVE_Y = 20;
    private static final Identifier EMPTY = ProfetsBackpack.id("container/slot/backpack");
    private final Player owner;

    public BackSlot(Player owner) {
        super(new Back(owner), 0, X, Y, Slot.Section.EQUIPMENT);
        this.owner = owner;
    }

    /** The back slot of a player's own inventory, wherever other mods' slots pushed it. */
    public static @Nullable BackSlot of(InventoryMenu menu) {
        for (int i = menu.slots.size() - 1; i >= 0; i--) if (menu.slots.get(i) instanceof BackSlot slot) return slot;
        return null;
    }

    @Override
    public boolean mayPlace(ItemStack stack) {
        return isActive() && Bags.isBag(stack);
    }

    /** With Trinkets its own back slot is used instead, never both. */
    @Override
    public boolean isActive() {
        return !Bags.slotElsewhere(owner);
    }

    @Override
    public boolean mayPickup(Player player) {
        return isActive();
    }

    @Override
    public int getMaxStackSize() {
        return 1;
    }

    @Override
//? if >=1.21 {
    public void setByPlayer(ItemStack stack, ItemStack previous) {
        super.setByPlayer(stack, previous);
//?} else {
/*    public void setByPlayer(ItemStack stack) {
        super.setByPlayer(stack);
*///?}
        if (!stack.isEmpty() && owner.level() instanceof ServerLevel level) Carry.sound(level, owner.blockPosition(), 1.0F);
    }

    @Override
//? if >=26.1 {
    public Identifier getNoItemIcon() {
        return EMPTY;
    }
//?} else {
/*    public com.mojang.datafixers.util.Pair<Identifier, Identifier> getNoItemIcon() {
        return com.mojang.datafixers.util.Pair.of(InventoryMenu.BLOCK_ATLAS, EMPTY);
    }
*///?}

//? if >=26.4 {
    @Override
    public Component getNarrationName() {
        return Component.translatable("gui.profets_backpack.back_slot");
    }
//?}

    private static final class Back extends SimpleContainer {
        private final Player owner;

        Back(Player owner) {
            super(1);
            this.owner = owner;
        }

        @Override
        public ItemStack getItem(int slot) {
            return Bags.worn(owner);
        }

        @Override
        public boolean isEmpty() {
            return Bags.worn(owner).isEmpty();
        }

        @Override
        public ItemStack removeItem(int slot, int amount) {
            return amount > 0 ? removeItemNoUpdate(slot) : ItemStack.EMPTY;
        }

        @Override
        public ItemStack removeItemNoUpdate(int slot) {
            ItemStack worn = Bags.worn(owner);
            if (worn.isEmpty()) return ItemStack.EMPTY;
            leave(worn);
            return Bags.takeOff(owner);
        }

        @Override
        public void setItem(int slot, ItemStack stack) {
            ItemStack worn = Bags.worn(owner);
            if (stack == worn && !stack.isEmpty()) return;
            leave(worn);
            if (!Bags.isBag(stack) && !stack.isEmpty()) return;
            Bags.takeOff(owner);
            if (!stack.isEmpty()) Bags.wear(owner, stack);
        }

        /** Menu code empties a stack in place and then calls this: an emptied bag must not stay attached. */
        @Override
        public void setChanged() {
            Platform.get().back().tidy(owner);
        }

        @Override
        public void clearContent() {
            removeItemNoUpdate(0);
        }

        private void leave(ItemStack worn) {
            if (!worn.isEmpty() && owner.level() instanceof ServerLevel level) Carry.close(level, worn);
        }
    }
}
