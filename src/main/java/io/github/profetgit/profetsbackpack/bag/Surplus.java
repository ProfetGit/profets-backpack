package io.github.profetgit.profetsbackpack.bag;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/** The void gadget on a worn bag: a listed item you pick up is gone when you already carry a full stack. What you hold is never touched. */
public final class Surplus {
    private Surplus() {}

    public static boolean eats(ServerPlayer player, ItemStack stack) {
        ItemStack worn = Bags.worn(player);
        if (worn.isEmpty() || stack.isEmpty()) return false;
        ItemStack gadget = Gadgets.find(worn, Gadgets.VOID);
        if (gadget.isEmpty() || !Gadgets.listed(gadget, stack)) return false;
        int have = BagContainer.count(worn, stack.getItem());
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) if (inventory.getItem(i).is(stack.getItem())) have += inventory.getItem(i).getCount();
        return have >= stack.getMaxStackSize();
    }
}
