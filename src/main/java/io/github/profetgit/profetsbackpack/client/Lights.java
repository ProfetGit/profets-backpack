package io.github.profetgit.profetsbackpack.client;

import net.minecraft.client.Minecraft;
//? if >=26.4 {
import io.github.profetgit.profetsbackpack.client.light.LanternLight;
//?} else {
/*import io.github.profetgit.profetsbackpack.bag.LightModePayload;
import io.github.profetgit.profetsbackpack.platform.Platform;
*///?}

/** How worn lanterns light the world: by the graphics card on 26.4, by the server's light blocks on older versions. */
public final class Lights {
    private Lights() {}

//? if >=26.4 {
    static void tick(Minecraft mc) {
        LanternLight.tick(mc);
    }

    static void joined() {
        LanternLight.joined();
    }
//?} else {
/*    private static boolean told;

    static void tick(Minecraft mc) {
        if (told || mc.player == null || mc.level == null) return;
        told = true;
        Platform.get().toServer(new LightModePayload(LightModePayload.OWN | LightModePayload.OTHERS));
    }

    static void joined() {
        told = false;
    }
*///?}
}
