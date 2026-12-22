package io.github.profetgit.profetsbackpack.old.client;

import net.minecraft.client.renderer.LightTexture;

/** The newer game's names. */
public final class LightCoordsUtil {
    private LightCoordsUtil() {}

    public static int pack(int block, int sky) {
        return LightTexture.pack(block, sky);
    }

    public static int block(int light) {
        return LightTexture.block(light);
    }

    public static int sky(int light) {
        return LightTexture.sky(light);
    }

    public static int max(int a, int b) {
        return pack(Math.max(block(a), block(b)), Math.max(sky(a), sky(b)));
    }
}
