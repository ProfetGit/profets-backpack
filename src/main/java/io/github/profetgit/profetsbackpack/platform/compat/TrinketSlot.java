package io.github.profetgit.profetsbackpack.platform.compat;

//? if >=26.1 {
import eu.pb4.trinkets.api.DefaultTrinketSlots;
import eu.pb4.trinkets.api.TrinketInventory;
import eu.pb4.trinkets.api.TrinketsApi;
//?} else {
/*import dev.emi.trinkets.api.TrinketInventory;
import dev.emi.trinkets.api.TrinketsApi;
import java.util.Map;
*///?}
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Trinkets' back slot. The only class that names Trinkets; only touched when it is installed. */
public final class TrinketSlot extends Slots {
//? if >=26.1 {
    public static final String MOD = "trinkets_updated";

    private static TrinketInventory back(Player player) {
        var attachment = TrinketsApi.getAttachment(player);
        return attachment == null ? null : attachment.getInventory(DefaultTrinketSlots.CHEST_BACK);
    }
//?} else {
/*    public static final String MOD = "trinkets";

    private static TrinketInventory back(Player player) {
        return TrinketsApi.getTrinketComponent(player).map(all -> all.getInventory().getOrDefault("chest", Map.of()).get("back")).orElse(null);
    }
*///?}

    @Override
    int size(Player player) {
        TrinketInventory back = back(player);
        return back == null ? 0 : back.getContainerSize();
    }

    @Override
    ItemStack get(Player player, int slot) {
        return back(player).getItem(slot);
    }

    @Override
    void set(Player player, int slot, ItemStack stack) {
        back(player).setItem(slot, stack);
    }

    @Override
    public void changed(Player player) {
        TrinketInventory back = back(player);
        if (back != null) back.setChanged();
    }
}
