package io.github.profetgit.profetsbackpack.client;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import net.minecraft.client.renderer.texture.TextureContents;
import net.minecraft.client.renderer.texture.TextureProvider2d;
import net.minecraft.client.resources.palette.Palette;
import net.minecraft.client.resources.palette.PaletteMapping;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;

/**
 * A bag texture with its green canvas swapped for a dye's five shades, made whenever resources load (so a resource pack's
 * bag texture is dyed too). Same recolouring the game uses for armour trims.
 */
final class DyedTexture extends TextureProvider2d {
    private final Identifier base, key, palette;

    /** Swaps the colours of {@code key} in {@code base} for the ones at the same place in {@code palette}. */
    DyedTexture(Identifier base, Identifier key, Identifier palette) {
        this.base = base;
        this.key = key;
        this.palette = palette;
    }

    @Override
    public TextureContents prepareState(ResourceManager manager, Identifier identifier) throws IOException {
        TextureContents plain = TextureContents.load(manager, base);
        try {
            PaletteMapping mapping = PaletteMapping.create(load(manager, key), load(manager, palette));
            NativeImage dyed = plain.image().mappedCopy(mapping);
            return new TextureContents(dyed, plain.metadata());
        } finally {
            plain.close();
        }
    }

    private static Palette load(ResourceManager manager, Identifier id) throws IOException {
        Resource resource = manager.getResourceOrThrow(Palette.ID_CONVERTER.idToFile(id));
        return Palette.load(resource);
    }
}
