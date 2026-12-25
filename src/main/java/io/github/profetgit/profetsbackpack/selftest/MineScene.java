package io.github.profetgit.profetsbackpack.selftest;

import com.mojang.blaze3d.platform.NativeImage;
import io.github.profetgit.profetsbackpack.client.light.LightMap;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.BiConsumer;
import java.util.function.IntSupplier;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.TerrainParticle;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.block.Blocks;

/**
 * A sealed dark room lit only by the lantern on your back, and a block of its wall being mined: neither the block (Snappy
 * Blocks draws a moving copy of it) nor its crumbs may go black. Run it with addons: snappy, sdl1, sdl2 (Sodium Dynamic
 * Lights 1 and 2), sodiumextra, colorful, lantern. The caller puts the bag on and hides the screen's texts.
 */
final class MineScene {
    private static final int BREAKER = -77;
    private static String brightness;

    private MineScene() {}

    static void mine(Script s, IntSupplier ground, BiConsumer<MinecraftServer, String> command) {
        s.server(server -> {
            int g = ground.getAsInt();
            command.accept(server, "fill -6 " + (g - 1) + " -6 6 " + (g + 5) + " 8 minecraft:stone hollow");
            command.accept(server, "fill -5 " + g + " 3 5 " + (g + 4) + " 3 minecraft:dirt");
            command.accept(server, "tp @p 0.5 " + g + " 0.5 0 3");
        }).run(mc -> {
            style("shake");
            mc.options.setCameraType(CameraType.FIRST_PERSON);
        }).waitTicks(120)
            .check("mine: a block's light has the lantern in it", mc -> {
                int light = light(mc, new BlockPos(0, ground.getAsInt() + 1, 2)) & 0xFF;
                return light >= 150 ? null : "block light " + light / 16 + " two blocks from the lantern";
            })
            .check("mine: crumbs in the wall are lit", mc -> {
                // light blocks do the lighting (Colorful Lighting): crumbs take the game's own light there
                if (!LightMap.shining()) return null;
                int g = ground.getAsInt(), least = 255;
                for (double[] at : new double[][] {{1.2, 1.5, 3.04}, {-0.6, 2.2, 3.2}, {0.4, 0.5, 3.1}}) {
                    BlockPos in = BlockPos.containing(at[0], g + at[1], at[2]);
                    least = Math.min(least, light(new TerrainParticle(mc.level, at[0], g + at[1], at[2], 0, 0, 0, Blocks.DIRT.defaultBlockState(), in)) & 0xFF);
                }
                return least >= 100 ? null : "block light " + least / 16;
            })
            .capture("mine", 110);
        int[] ticks = {0};
        s.run(mc -> brightness = null).each(36, mc -> {
            BlockPos block = new BlockPos(0, ground.getAsInt() + 1, 3);
            int tick = ticks[0]++;
            mc.level.destroyBlockProgress(BREAKER, block, Math.min(tick / 6, 3));
            if (tick % 4 == 0) hit(block);
            if (tick == 18) TestCompat.screenshot(mc.gameRenderer.mainRenderTarget(), image -> brightness = compare(image));
        })
            .until("picture", 100, mc -> brightness != null)
            .check("mine: the mined block is as bright as those beside it", mc -> brightness.isEmpty() ? null : brightness)
            .until("frames", 600, mc -> !SelfTest.capturing())
            .run(mc -> mc.level.destroyBlockProgress(BREAKER, new BlockPos(0, ground.getAsInt() + 1, 3), -1))
            .server(server -> {
                int g = ground.getAsInt();
                command.accept(server, "fill -6 " + g + " -6 6 " + (g + 5) + " 8 minecraft:air");
                command.accept(server, "fill -6 " + (g - 1) + " -6 6 " + (g - 1) + " 8 minecraft:grass_block");
            }).waitTicks(10);
    }

    /** Where the server's light blocks do the lighting ({@code --var light=blocks}): on a ladder, in a ladder shaft, after a jump. */
    static void climb(Script s, IntSupplier ground, BiConsumer<MinecraftServer, String> command) {
        for (boolean shaft : new boolean[] {false, true}) {
            String name = shaft ? "shaft" : "ladder";
            s.server(server -> {
                int g = ground.getAsInt();
                command.accept(server, "fill -1 " + g + " " + (shaft ? 4 : 6) + " 1 " + (g + 6) + " 6 minecraft:stone");
                command.accept(server, "fill 0 " + g + " 5 0 " + (g + 6) + " 5 minecraft:ladder[facing=north]");
                command.accept(server, "tp @p 0.5 " + (g + 3) + " 5.5 0 0");
            }).run(mc -> mc.options.keyShift.setDown(true)).waitTicks(50)
                .check("climb: lit on a " + name, mc -> {
                    int light = mc.level.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, BlockPos.containing(mc.player.getEyePosition()));
                    return light >= (shaft ? 8 : 12) ? null : "block light " + light + " at " + mc.player.position();
                })
                .capture("climb-" + name, 1).waitTicks(5)
                .run(mc -> mc.options.keyShift.setDown(false))
                .server(server -> {
                    int g = ground.getAsInt();
                    command.accept(server, "tp @p 0.5 " + g + " 0.5 0 12");
                    command.accept(server, "fill -1 " + g + " 4 1 " + (g + 6) + " 5 minecraft:air");
                    command.accept(server, "fill -1 " + g + " 6 1 " + (g + 6) + " 6 minecraft:air");
                });
        }
        int[] dark = {0, 0};
        s.waitTicks(220).run(mc -> mc.options.keyJump.setDown(true)).waitTicks(2).run(mc -> mc.options.keyJump.setDown(false))
            .each(60, mc -> {
                boolean lit = false;
                for (int y = -2; y <= 3; y++) lit |= mc.level.getBlockState(mc.player.blockPosition().above(y)).is(Blocks.LIGHT);
                dark[0] = lit ? 0 : dark[0] + 1;
                dark[1] = Math.max(dark[1], dark[0]);
            })
            .check("climb: lit after a jump", mc -> dark[1] <= 2 ? null : "dark for " + dark[1] + " ticks");
    }

    /** The mined block is in the middle of the picture, 2.5 blocks away; its neighbours one block's width to the sides. */
    private static String compare(NativeImage image) {
        int block = (int) (image.getHeight() / (2 * 2.5 * Math.tan(Math.toRadians(35)))), x = image.getWidth() / 2, y = image.getHeight() / 2;
        double mined = luma(image, x, y, block / 5), beside = (luma(image, x - block, y, block / 5) + luma(image, x + block, y, block / 5)) / 2;
        image.close();
        return beside > 8 && mined > beside * 0.65 ? "" : String.format("mined %.1f, beside it %.1f", mined, beside);
    }

    private static double luma(NativeImage image, int cx, int cy, int half) {
        long sum = 0;
        int n = 0;
        for (int y = cy - half; y <= cy + half; y++) {
            for (int x = cx - half; x <= cx + half; x++, n += 3) {
//? if >=1.21.2 {
                int c = image.getPixel(x, y);
//?} else {
/*                int c = image.getPixelRGBA(x, y);
*///?}
                sum += (c & 255) + (c >> 8 & 255) + (c >> 16 & 255);
            }
        }
        return sum / (double) n;
    }

    private static int light(Minecraft mc, BlockPos pos) {
//? if >=26.1 {
        return net.minecraft.util.LightCoordsUtil.getLightCoords(mc.level, pos);
//?} else {
/*        return net.minecraft.client.renderer.LevelRenderer.getLightColor(mc.level, pos);
*///?}
    }

    /** The light a particle is drawn with; found by its shape, the name differs by version and loader. */
    private static int light(Particle particle) {
        for (var m : Particle.class.getDeclaredMethods()) {
            if (m.getReturnType() != int.class || m.getParameterCount() != 1 || m.getParameterTypes()[0] != float.class) continue;
            try {
                m.setAccessible(true);
                return (int) m.invoke(particle, 1F);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        }
        return 0;
    }

    /** What Snappy Blocks hears for each hit of a pickaxe; the mining here is only drawn. */
    private static void hit(BlockPos block) {
        Class<?> pulses;
        try {
            pulses = Class.forName("io.github.profetgit.snappyblocks.pulse.Pulses");
        } catch (ClassNotFoundException e) {
            return;
        }
        try {
            pulses.getMethod("hit", BlockPos.class, Direction.class).invoke(null, block, Direction.NORTH);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Snappy Blocks reads its settings again while the game runs; "shake" is the style that draws a tilting copy. */
    private static void style(String style) {
        Path file = Path.of("config", "snappy_blocks.json");
        if (!Files.exists(file)) return;
        try {
            Files.writeString(file, Files.readString(file).replaceAll("\"pulseStyle\": *\"[a-z]+\"", "\"pulseStyle\": \"" + style + "\""));
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
