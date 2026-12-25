package io.github.profetgit.profetsbackpack.client;

import io.github.profetgit.profetsbackpack.client.light.LanternLight;
import net.minecraft.client.Minecraft;

/** How worn lanterns light the world: by the graphics card, or by the server's light blocks where that can't be. */
public final class Lights {
    private Lights() {}

    static void tick(Minecraft mc) {
        LanternLight.tick(mc);
        LanternLight.tellOthers();
    }

    static void joined() {
        LanternLight.joined();
    }
}
