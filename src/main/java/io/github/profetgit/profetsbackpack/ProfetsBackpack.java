package io.github.profetgit.profetsbackpack;

import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class ProfetsBackpack {
    public static final String ID = "profets_backpack";
    public static final Logger LOG = LoggerFactory.getLogger("Profet's Backpack");

    private ProfetsBackpack() {}

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(ID, path);
    }
}
