package io.github.profetgit.profetsbackpack.client;

import net.fabricmc.api.ClientModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Client entry. */
public final class ProfetsBackpackClient implements ClientModInitializer {
    public static final Logger LOG = LoggerFactory.getLogger("Profet's Backpack");

    @Override
    public void onInitializeClient() {
        LOG.info("Profet's Backpack client loaded");
    }
}
