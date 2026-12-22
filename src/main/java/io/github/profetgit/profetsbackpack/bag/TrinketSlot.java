package io.github.profetgit.profetsbackpack.bag;

import eu.pb4.trinkets.api.DefaultTrinketSlots;
import eu.pb4.trinkets.api.TrinketInventory;
import eu.pb4.trinkets.api.TrinketsApi;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Trinkets' back slot. The only class that names Trinkets; only touched when it is installed. */
final class TrinketSlot {
    private TrinketSlot() {}

    private static TrinketInventory back(Player player) {
        var attachment = TrinketsApi.getAttachment(player);
        return attachment == null ? null : attachment.getInventory(DefaultTrinketSlots.CHEST_BACK);
    }

    static boolean has(Player player) {
        TrinketInventory back = back(player);
        return back != null && back.getContainerSize() > 0;
    }

    private static int find(TrinketInventory back) {
        if (back != null) for (int i = 0; i < back.getContainerSize(); i++) if (Bags.isBag(back.getItem(i))) return i;
        return -1;
    }

    static ItemStack worn(Player player) {
        TrinketInventory back = back(player);
        int slot = find(back);
        return slot < 0 ? ItemStack.EMPTY : back.getItem(slot);
    }

    static boolean put(Player player, ItemStack bag) {
        TrinketInventory back = back(player);
        if (back == null) return false;
        for (int i = 0; i < back.getContainerSize(); i++) {
            if (!back.getItem(i).isEmpty()) continue;
            back.setItem(i, bag);
            return true;
        }
        return false;
    }

    static ItemStack take(Player player) {
        TrinketInventory back = back(player);
        int slot = find(back);
        if (slot < 0) return ItemStack.EMPTY;
        ItemStack bag = back.getItem(slot);
        back.setItem(slot, ItemStack.EMPTY);
        return bag;
    }

    static void changed(Player player) {
        TrinketInventory back = back(player);
        if (back != null) back.setChanged();
    }
}
