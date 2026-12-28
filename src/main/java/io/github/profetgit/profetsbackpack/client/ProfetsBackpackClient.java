package io.github.profetgit.profetsbackpack.client;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.profetgit.profetsbackpack.Config;
import io.github.profetgit.profetsbackpack.ProfetsBackpack;
import io.github.profetgit.profetsbackpack.bag.BagItem;
import io.github.profetgit.profetsbackpack.bag.BagKeyPayload;
import io.github.profetgit.profetsbackpack.bag.Bags;
import io.github.profetgit.profetsbackpack.bag.Messages;
import io.github.profetgit.profetsbackpack.bag.OwnBackStore;
import io.github.profetgit.profetsbackpack.bag.SwapToolPayload;
import io.github.profetgit.profetsbackpack.platform.Platform;
import java.util.List;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** The client side: keys, and what the loader entries call. */
public final class ProfetsBackpackClient {
    public static final Logger LOG = LoggerFactory.getLogger("Profet's Backpack");
    public static KeyMapping open, swapTool;
    /** A sneaking click went to a set-down bag: until the button is let go it does nothing else, or what the other hand holds would be used where the bag stood. */
    public static boolean useSpent;

    private ProfetsBackpackClient() {}

    /** Makes the keys, once; the loader registers them. */
    public static List<KeyMapping> keys() {
        if (open == null) {
            // Traveler's Lantern already sits on B
            int key = Platform.get().isModLoaded("travelers_lantern") ? InputConstants.KEY_0 : InputConstants.KEY_B;
//? if >=1.21.9 {
            KeyMapping.Category category = KeyMapping.Category.register(ProfetsBackpack.id("keys"));
//?} else {
/*            String category = "key.category.profets_backpack.keys";
*///?}
            open = new KeyMapping("key.profets_backpack.open", key, category);
            swapTool = new KeyMapping("key.profets_backpack.swap_tool", InputConstants.KEY_V, category);
        }
        return List.of(open, swapTool);
    }

    public static void init() {
        BagItem.openWorn = () -> Platform.get().toServer(new BagKeyPayload(false));
        BagItem.isWorn = stack -> Minecraft.getInstance().player != null && stack == Bags.worn(Minecraft.getInstance().player);
//? if >=26.1 {
        Messages.onMove = io.github.profetgit.profetsbackpack.client.moves.Moves::start;
//?}
        Messages.onBack = m -> {
            if (Minecraft.getInstance().level != null) OwnBackStore.told(Minecraft.getInstance().level.getEntity(m.entity()), m.bag());
        };
    }

    /** The end of a client tick. */
    public static void tick(Minecraft mc) {
        Lights.tick(mc);
//? if >=26.1 {
        io.github.profetgit.profetsbackpack.client.moves.Moves.tick(mc);
//?}
        // NeoForge and Forge never ask for the keys when another mod's loading failed, but still tick
        keys();
        while (swapTool.consumeClick()) {
            if (mc.player != null && !Bags.worn(mc.player).isEmpty()) Platform.get().toServer(new SwapToolPayload());
        }
        while (open.consumeClick()) {
            if (mc.player != null && !Bags.worn(mc.player).isEmpty()) Platform.get().toServer(new BagKeyPayload(mc.player.isShiftKeyDown()));
        }
    }

    public static void joined() {
        Lights.joined();
    }

    public static void disconnected() {
        Config.load();
    }
}
