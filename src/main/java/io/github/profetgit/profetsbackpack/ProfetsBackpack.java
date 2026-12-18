package io.github.profetgit.profetsbackpack;

import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Common entry. */
public final class ProfetsBackpack implements ModInitializer {
    public static final String ID = "profets_backpack";
    public static final Logger LOG = LoggerFactory.getLogger("Profet's Backpack");

    @Override
    public void onInitialize() {
        LOG.info("Profet's Backpack loaded");
    }
}
