package io.github.profetgit.profetsbackpack.client;

//? if >=26.1 {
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
        } catch (RuntimeException e) {
            throw new IOException(e);
        } finally {
            plain.close();
        }
    }

    private static Palette load(ResourceManager manager, Identifier id) throws IOException {
        Resource resource = manager.getResourceOrThrow(Palette.ID_CONVERTER.idToFile(id));
        return Palette.load(resource);
    }
}
//?} else {
/*import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.TextureUtil;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;

/^* A bag texture with its green canvas swapped for a dye's five shades, made whenever resources load. ^/
final class DyedTexture extends AbstractTexture {
    private final Identifier base, key, palette;

    static void register(Identifier id, DyedTexture texture) {
        Minecraft.getInstance().getTextureManager().register(id, texture);
    }

    /^* Swaps the colours of {@code key} in {@code base} for the ones at the same place in {@code palette}. ^/
    DyedTexture(Identifier base, Identifier key, Identifier palette) {
        this.base = base;
        this.key = key;
        this.palette = palette;
    }

    @Override
    public void load(ResourceManager manager) throws IOException {
        try (NativeImage image = read(manager, base); NativeImage from = read(manager, palette(key)); NativeImage to = read(manager, palette(palette))) {
            Map<Integer, Integer> swap = new HashMap<>();
            for (int i = 0; i < from.getWidth() && i < to.getWidth(); i++) swap.put(from.getPixelRGBA(i, 0) & 0xFFFFFF, to.getPixelRGBA(i, 0) & 0xFFFFFF);
            for (int y = 0; y < image.getHeight(); y++) {
                for (int x = 0; x < image.getWidth(); x++) {
                    int pixel = image.getPixelRGBA(x, y);
                    Integer dyed = swap.get(pixel & 0xFFFFFF);
                    if (dyed != null && pixel >>> 24 != 0) image.setPixelRGBA(x, y, pixel & 0xFF000000 | dyed);
                }
            }
            TextureUtil.prepareImage(getId(), image.getWidth(), image.getHeight());
            image.upload(0, 0, 0, false);
        } catch (RuntimeException e) {
            throw new IOException(e);
        }
    }

    private static Identifier palette(Identifier id) {
        return id.withPath("textures/palettes/" + id.getPath() + ".png");
    }

    private static NativeImage read(ResourceManager manager, Identifier id) throws IOException {
        try (InputStream in = manager.getResourceOrThrow(id).open()) {
            return NativeImage.read(in);
        }
    }
}
*///?}
