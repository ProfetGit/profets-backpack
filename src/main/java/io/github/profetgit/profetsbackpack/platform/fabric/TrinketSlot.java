package io.github.profetgit.profetsbackpack.platform.fabric;

import eu.pb4.trinkets.api.DefaultTrinketSlots;
import eu.pb4.trinkets.api.TrinketInventory;
import eu.pb4.trinkets.api.TrinketsApi;
import io.github.profetgit.profetsbackpack.bag.Bags;
import io.github.profetgit.profetsbackpack.bag.OtherSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Trinkets' back slot. The only class that names Trinkets; only touched when it is installed. */
final class TrinketSlot implements OtherSlot {
    private static TrinketInventory back(Player player) {
        var attachment = TrinketsApi.getAttachment(player);
        return attachment == null ? null : attachment.getInventory(DefaultTrinketSlots.CHEST_BACK);
    }

    @Override
    public boolean has(Player player) {
        TrinketInventory back = back(player);
        return back != null && back.getContainerSize() > 0;
    }

    private static int find(TrinketInventory back) {
        if (back != null) for (int i = 0; i < back.getContainerSize(); i++) if (Bags.isBag(back.getItem(i))) return i;
        return -1;
    }

    @Override
    public ItemStack worn(Player player) {
        TrinketInventory back = back(player);
        int slot = find(back);
        return slot < 0 ? ItemStack.EMPTY : back.getItem(slot);
    }

    @Override
    public boolean put(Player player, ItemStack bag) {
        TrinketInventory back = back(player);
        if (back == null) return false;
        for (int i = 0; i < back.getContainerSize(); i++) {
            if (!back.getItem(i).isEmpty()) continue;
            back.setItem(i, bag);
            return true;
        }
        return false;
    }

    @Override
    public ItemStack take(Player player) {
        TrinketInventory back = back(player);
        int slot = find(back);
        if (slot < 0) return ItemStack.EMPTY;
        ItemStack bag = back.getItem(slot);
        back.setItem(slot, ItemStack.EMPTY);
        return bag;
    }

    @Override
    public void changed(Player player) {
        TrinketInventory back = back(player);
        if (back != null) back.setChanged();
    }
}
