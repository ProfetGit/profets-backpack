package io.github.profetgit.profetsbackpack.old.client;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

/** The newer game's names. */
public final class RenderTypes {
    private RenderTypes() {}

    public static RenderType entityCutout(ResourceLocation texture) {
        return RenderType.entityCutoutNoCull(texture);
    }
}
