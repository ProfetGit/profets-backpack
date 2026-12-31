package io.github.profetgit.profetsbackpack.selftest;

import io.github.profetgit.profetsbackpack.bag.Bags;
import io.github.profetgit.profetsbackpack.bag.Tier;
import io.github.profetgit.profetsbackpack.client.LanternSwing;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BiConsumer;
import java.util.function.IntSupplier;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Matrix3f;
import org.joml.Vector3f;

/**
 * The worn lantern through everything a player does, filmed from behind the lantern's side and measured every frame
 * (sway.csv). {@code views}: parts to run, joined by "+", or nothing for all; {@code tier}: which bag; {@code cam=side}: filmed level, straight
 * from the lantern's side.
 */
final class SwayScene {
    private SwayScene() {}

    private record Sample(String part, double seconds, float[] angles, float[] cause) {
        /** Which way the lamp hangs in the world. */
        Vector3f lamp() {
            double a = angles[2], b = angles[3];
            double wide = Math.hypot(a, b), part = wide < 1.0e-6 ? 1 : Math.sin(wide) / wide;
            Vector3f d = new Vector3f((float) (-b * part), (float) Math.cos(wide), (float) (a * part));
            return cause == null ? d : new Matrix3f(cause[4], cause[5], cause[6], cause[7], cause[8], cause[9], cause[10], cause[11], cause[12]).transform(d);
        }
    }

    private static final List<Sample> SAMPLES = new ArrayList<>();
    private static String part;

    static void onFrame(Minecraft mc) {
        if (part == null || mc.player == null) return;
        float[] a = LanternSwing.probe(mc.player);
        if (a != null) SAMPLES.add(new Sample(part, System.nanoTime() / 1.0e9, a, LanternSwing.cause));
    }

    private static ServerPlayer player(MinecraftServer server) {
        return server.getPlayerList().getPlayers().get(0);
    }

    private static boolean wants(String name) {
        String views = System.getProperty("profets_backpack.selftest.views", "");
        return views.isEmpty() || views.contains("far") || List.of(views.split("\\+")).contains(name);
    }

    private static void keys(Minecraft mc, boolean go, boolean sprint, boolean jump, boolean sneak) {
        mc.options.keyUp.setDown(go);
        mc.options.keySprint.setDown(sprint);
        mc.options.keyJump.setDown(jump);
        mc.options.keyShift.setDown(sneak);
    }

    /** One part: filmed from its first moment for {@code frames}; {@code lead} ticks of {@code before} come first. */
    private static void part(Script s, String name, int frames, Runnable before, int lead, Runnable during) {
        if (!wants(name)) return;
        s.run(mc -> {
            keys(mc, false, false, false, false);
            mc.player.setYRot(0);
            mc.player.setXRot(12);
        }).waitTicks(30).run(mc -> before.run()).waitTicks(Math.max(1, lead))
            .run(mc -> part = name).capture("sway-" + name, frames);
        int[] tick = {0};
        s.steps.add(mc -> {
            if (tick[0]++ == 0) during.run();
            each(name, mc, tick[0]);
            return !SelfTest.capturing();
        });
        s.run(mc -> {
            part = null;
            keys(mc, false, false, false, false);
            mc.options.keyLeft.setDown(false);
            mc.options.keyDown.setDown(false);
        });
    }

    private static void each(String name, Minecraft mc, int t) {
        float yaw = mc.player.getYRot();
        switch (name) {
            case "turn" -> mc.player.setYRot(yaw + 7 * (float) Math.sin(t * 0.16));
            case "look" -> mc.player.setYRot(yaw + (t / 14 % 2 == 0 ? 13 : -13));
            case "crazy" -> {
                mc.player.setYRot(yaw + (t / 7 % 2 == 0 ? 25 : -25));
                mc.options.keyUp.setDown(t / 5 % 2 == 0);
                mc.options.keyDown.setDown(t / 5 % 2 != 0);
                mc.options.keyJump.setDown(true);
                mc.options.keyShift.setDown(t / 4 % 2 == 0);
            }
            // a quick look behind, standing and in a sprint
            case "flick", "about" -> {
                if (t % 24 < 2) mc.player.setYRot(yaw + 90);
            }
            case "spin" -> mc.player.setYRot(yaw + 45);
            case "sneaktap" -> mc.options.keyShift.setDown(t / 3 % 2 == 0);
            case "stopgo" -> mc.options.keyUp.setDown(t / 12 % 2 == 0);
            default -> {}
        }
    }

    /** The caller has the player stand in the open, seen from behind. */
    static void sway(Script s, IntSupplier ground, BiConsumer<MinecraftServer, String> command) {
        Minecraft mc = Minecraft.getInstance();
        s.server(server -> {
            ServerPlayer p = player(server);
            ItemStack bag = new ItemStack(Bags.item(Tier.valueOf(System.getProperty("profets_backpack.selftest.tier", "leather").toUpperCase(Locale.ROOT))));
            Bags.LANTERN.set(bag, List.of(new ItemStack(Items.LANTERN)));
            Bags.put(p, bag);
            command.accept(server, "gamerule spawn_mobs false");
            command.accept(server, "gamerule fall_damage false");
        }).run(x -> {
            mc.gui.setScreen(null);
            SAMPLES.clear();
            LanternSwing.noting = true;
            SelfTest.film = System.getProperty("profets_backpack.selftest.cam", "").equals("side") ? new float[] {90, 3, 3.4F, 1.05F} : new float[] {38, 12, 3.4F, 1.05F};
            mc.options.fov().set(45);
        }).waitTicks(10).run(x -> mc.gui.setScreen(null));
        Runnable none = () -> {};
        part(s, "walk", 180, none, 1, () -> keys(mc, true, false, false, false));
        part(s, "run", 200, none, 1, () -> keys(mc, true, true, false, false));
        part(s, "stop", 200, () -> keys(mc, true, true, false, false), 50, () -> keys(mc, false, false, false, false));
        part(s, "stopgo", 180, () -> keys(mc, true, true, false, false), 20, none);
        part(s, "turn", 200, () -> keys(mc, true, true, false, false), 40, none);
        part(s, "look", 160, none, 1, none);
        part(s, "jump", 120, none, 1, () -> keys(mc, false, false, true, false));
        part(s, "sprintjump", 180, () -> keys(mc, true, true, false, false), 20, () -> keys(mc, true, true, true, false));
        part(s, "sneak", 180, none, 1, () -> keys(mc, true, false, false, true));
        part(s, "sneaktap", 120, none, 1, none);
        part(s, "strafe", 150, none, 1, () -> mc.options.keyLeft.setDown(true));
        part(s, "back", 150, none, 1, () -> mc.options.keyDown.setDown(true));
        part(s, "crazy", 240, none, 1, none);
        part(s, "flick", 200, none, 1, none);
        part(s, "about", 240, () -> keys(mc, true, true, false, false), 30, none);
        part(s, "spin", 160, none, 1, none);
        if (wants("fall")) {
            s.server(server -> command.accept(server, "execute as @p at @s run tp @s ~ ~14 ~"));
            fallFilm(s, mc);
        }
        if (wants("ledge")) {
            s.server(server -> {
                int g = ground.getAsInt();
                command.accept(server, "fill 58 " + g + " -5 62 " + (g + 2) + " 3 minecraft:sandstone");
                command.accept(server, "tp @p 60.5 " + (g + 3) + " 0.5 0 12");
            }).waitTicks(20);
            part(s, "ledge", 140, none, 1, () -> keys(mc, true, false, false, false));
            s.server(server -> command.accept(server, "fill 58 " + ground.getAsInt() + " -5 62 " + (ground.getAsInt() + 2) + " 3 minecraft:air")).waitTicks(10);
        }
        if (wants("swim")) {
            s.server(server -> {
                int g = ground.getAsInt();
                command.accept(server, "execute at @p run fill ~-3 " + (g - 1) + " ~-3 ~3 " + (g - 1) + " ~40 minecraft:stone");
                command.accept(server, "execute at @p run fill ~-4 " + g + " ~-4 ~4 " + (g + 3) + " ~41 minecraft:glass hollow");
                command.accept(server, "execute at @p run fill ~-3 " + g + " ~-3 ~3 " + (g + 3) + " ~40 minecraft:water");
            }).waitTicks(20);
            part(s, "swim", 200, () -> {}, 1, () -> keys(mc, true, true, false, false));
            s.server(server -> command.accept(server, "tp @p 60 " + ground.getAsInt() + " 0 0 12")).waitTicks(40);
        }
        if (wants("glide")) {
            s.server(server -> {
                player(server).setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.ELYTRA));
                command.accept(server, "execute as @p at @s run tp @s ~ ~40 ~");
            }).waitTicks(6).run(x -> mc.options.keyJump.setDown(true)).waitTicks(2).run(x -> {
                mc.options.keyJump.setDown(false);
                part = "glide";
            }).capture("sway-glide", 200).until("frames", 600, x -> !SelfTest.capturing())
                .run(x -> part = null).waitTicks(80)
                .server(server -> player(server).setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY)).waitTicks(20);
        }
        s.run(x -> {
            part = null;
            SelfTest.film = null;
            LanternSwing.noting = false;
            mc.options.fov().set(70);
            report();
        });
    }

    private static void fallFilm(Script s, Minecraft mc) {
        s.run(x -> part = "fall").capture("sway-fall", 160).until("frames", 600, x -> !SelfTest.capturing()).run(x -> part = null);
    }

    private static void report() {
        StringBuilder csv = new StringBuilder("part,seconds,chain_a,chain_b,lamp_a,lamp_b,cause\n");
        for (Sample x : SAMPLES) {
            csv.append(String.format(Locale.ROOT, "%s,%.5f", x.part, x.seconds));
            for (float f : x.angles) csv.append(String.format(Locale.ROOT, ",%.4f", f));
            if (x.cause != null) for (float f : x.cause) csv.append(String.format(Locale.ROOT, ",%.5f", f));
            csv.append('\n');
        }
        try {
            Files.createDirectories(SelfTest.out());
            Files.writeString(SelfTest.out().resolve("sway.csv"), csv);
        } catch (IOException e) {
            SelfTest.record("sway.csv", false, e.toString());
        }
        for (String name : SAMPLES.stream().map(Sample::part).distinct().toList()) {
            long lost = SAMPLES.stream().filter(x -> x.part.equals(name) && !Float.isFinite(x.angles[0] + x.angles[1] + x.angles[2] + x.angles[3])).count();
            double fastest = 0, low = 9, high = -9;
            for (int i = 1; i < SAMPLES.size(); i++) {
                Sample a = SAMPLES.get(i - 1), b = SAMPLES.get(i);
                if (!b.part.equals(name) || !a.part.equals(name)) continue;
                double dt = a.cause == null || b.cause == null ? b.seconds - a.seconds : (b.cause[0] - a.cause[0]) / 20, turned = Math.toDegrees(a.lamp().angle(b.lamp()));
                if (dt > 0.004) fastest = Math.max(fastest, turned / dt);
                low = Math.min(low, Math.min(b.angles[2], b.angles[3]));
                high = Math.max(high, Math.max(b.angles[2], b.angles[3]));
            }
            SelfTest.record("sway " + name, fastest < (List.of("flick", "about", "look", "crazy", "spin").contains(name) ? 2200 : 500) && lost == 0, String.format(Locale.ROOT, "lost in %d frames, fastest %.0f deg/s in the world, angles %.0f to %.0f deg", lost, fastest, Math.toDegrees(low), Math.toDegrees(high)));
        }
    }
}
