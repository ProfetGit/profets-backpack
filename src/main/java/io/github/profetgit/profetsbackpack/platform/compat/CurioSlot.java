package io.github.profetgit.profetsbackpack.platform.compat;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.inventory.IDynamicStackHandler;

/** Curios' back slot. The only class that names Curios; only touched when it is installed. It notices a changed bag by itself. */
public final class CurioSlot extends Slots {
    public static final String MOD = "curios";

    private static IDynamicStackHandler back(Player player) {
//? if >=1.21 {
        var all = CuriosApi.getCuriosInventory(player);
//?} else {
/*        var all = CuriosApi.getCuriosInventory(player).resolve();
*///?}
        return all.flatMap(curios -> curios.getStacksHandler("back")).map(slot -> slot.getStacks()).orElse(null);
    }

    @Override
    int size(Player player) {
        IDynamicStackHandler back = back(player);
        return back == null ? 0 : back.getSlots();
    }

    @Override
    ItemStack get(Player player, int slot) {
        return back(player).getStackInSlot(slot);
    }

    @Override
    void set(Player player, int slot, ItemStack stack) {
        back(player).setStackInSlot(slot, stack);
    }
}
