package io.github.profetgit.profetsbackpack;

import io.github.profetgit.profetsbackpack.bag.Bags;
import io.github.profetgit.profetsbackpack.bag.Carry;
import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Common entry. */
public final class ProfetsBackpack implements ModInitializer {
    public static final String ID = "profets_backpack";
    public static final Logger LOG = LoggerFactory.getLogger("Profet's Backpack");

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(ID, path);
    }

    @Override
    public void onInitialize() {
        Config.load();
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STARTING.register(server -> Config.load());
        Bags.register();
        Carry.register();
    }
}
