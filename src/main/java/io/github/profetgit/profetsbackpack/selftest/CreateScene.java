package io.github.profetgit.profetsbackpack.selftest;

import java.util.Locale;
import java.util.function.BiConsumer;
import java.util.function.IntSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;

/**
 * Create's cogs and shafts (run with the create addon): Flywheel draws them and keeps each one's light. Row A stands
 * before the wearer walks up to it, row B is placed beside the wearer and left behind; both must follow the lantern.
 */
final class CreateScene {
    private static final int FAR = -28;

    private CreateScene() {}

    static void play(Script s, IntSupplier ground, BiConsumer<MinecraftServer, String> command) {
        s.server(server -> {
            int g = ground.getAsInt();
            command.accept(server, "fill -32 " + (g - 1) + " -8 12 " + (g - 1) + " 8 minecraft:grass_block");
            command.accept(server, "tp @p " + FAR + ".5 " + g + " 0.5 -90 0");
        }).waitTicks(60).server(server -> row(server, ground.getAsInt(), -2, command)).waitTicks(40)
            .server(server -> command.accept(server, "tp @p 3.5 " + ground.getAsInt() + " 0.5 180 20")).waitTicks(12)
            .check("create: cogs light up when you walk up", mc -> read(mc, ground.getAsInt(), -2, true))
            .capture("create", 1).waitTicks(5)
            .server(server -> row(server, ground.getAsInt(), 2, command)).waitTicks(40)
            .server(server -> command.accept(server, "tp @p " + FAR + ".5 " + ground.getAsInt() + " 0.5 -90 0")).waitTicks(24)
            .check("create: cogs go dark when you leave", mc -> read(mc, ground.getAsInt(), 2, false))
            .server(server -> {
                int g = ground.getAsInt();
                command.accept(server, "fill 1 " + g + " -2 5 " + g + " 2 minecraft:air");
                command.accept(server, "tp @p 0.5 " + g + " 0.5 0 12");
            }).waitTicks(20);
    }

    private static void row(MinecraftServer server, int g, int z, BiConsumer<MinecraftServer, String> command) {
        for (int x = 1; x <= 5; x++) command.accept(server, "setblock " + x + " " + g + " " + z + (x % 2 == 1 ? " create:cogwheel[axis=y]" : " create:shaft[axis=x]"));
    }

    private static String read(Minecraft mc, int g, int z, boolean near) {
        boolean ok = true;
        StringBuilder seen = new StringBuilder("kept / looked up now:");
        for (int x = 1; x <= 5; x++) {
            BlockPos pos = new BlockPos(x, g, z);
            float now = (LevelRenderer.getLightColor(mc.level, pos) & 0xFFFF) / 16F, held = held(mc, pos);
            seen.append(String.format(Locale.ROOT, " %.1f/%.1f", held, now));
            ok &= held >= 0 && Math.abs(held - now) <= 1.5F && (near ? now >= 4 : now <= 1);
        }
        return ok ? null : seen.toString();
    }

    /** The block light a cog's Flywheel instance holds, or -1 when Flywheel doesn't draw it. */
    private static float held(Minecraft mc, BlockPos pos) {
        try {
            Class<?> impl = Class.forName("dev.engine_room.flywheel.impl.visualization.VisualizationManagerImpl");
            Object manager = impl.getMethod("get", net.minecraft.world.level.LevelAccessor.class).invoke(null, mc.level);
            if (manager == null) return -1;
            Object blockEntities = impl.getMethod("blockEntities").invoke(manager);
            Object storage = blockEntities.getClass().getMethod("getStorage").invoke(blockEntities);
            Object visual = storage.getClass().getMethod("visualAtPos", long.class).invoke(storage, pos.asLong());
            if (visual == null) return -1;
            for (Class<?> c = visual.getClass(); c != null; c = c.getSuperclass()) {
                for (var f : c.getDeclaredFields()) {
                    if (!f.getName().equals("rotatingModel")) continue;
                    f.setAccessible(true);
                    Object instance = f.get(visual);
                    return (instance.getClass().getField("light").getInt(instance) & 0xFFFF) / 16F;
                }
            }
            return -1;
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }
}
