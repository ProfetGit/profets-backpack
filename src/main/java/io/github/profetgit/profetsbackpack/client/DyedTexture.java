package io.github.profetgit.profetsbackpack.client;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import net.minecraft.client.renderer.texture.TextureContents;
//? if >=26.4 {
import net.minecraft.client.renderer.texture.TextureProvider2d;
//?} else {
/*import net.minecraft.client.renderer.texture.ReloadableTexture;
*///?}
import net.minecraft.client.resources.palette.Palette;
import net.minecraft.client.resources.palette.PaletteMapping;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;

/**
 * A bag texture with its green canvas swapped for a dye's five shades, made whenever resources load (so a resource pack's
 * bag texture is dyed too). Same recolouring the game uses for armour trims.
 */
//? if >=26.4 {
final class DyedTexture extends TextureProvider2d {
//?} else {
/*final class DyedTexture extends ReloadableTexture {
*///?}
    private final Identifier base, key, palette;

    static void register(Identifier id, DyedTexture texture) {
//? if >=26.4 {
        net.minecraft.client.Minecraft.getInstance().getTextureManager().registerProvider(id, texture);
//?} else {
/*        net.minecraft.client.Minecraft.getInstance().getTextureManager().registerAndLoad(id, texture);
*///?}
    }

    /** Swaps the colours of {@code key} in {@code base} for the ones at the same place in {@code palette}. */
    DyedTexture(Identifier base, Identifier key, Identifier palette) {
//? if <26.4 {
/*        super(base);
*///?}
        this.base = base;
        this.key = key;
        this.palette = palette;
    }

    @Override
//? if >=26.4 {
    public TextureContents prepareState(ResourceManager manager, Identifier identifier) throws IOException {
//?} else {
/*    public TextureContents loadContents(ResourceManager manager) throws IOException {
*///?}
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
