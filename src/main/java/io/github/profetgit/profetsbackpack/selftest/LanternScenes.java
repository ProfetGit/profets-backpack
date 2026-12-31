package io.github.profetgit.profetsbackpack.selftest;

import io.github.profetgit.profetsbackpack.bag.Bags;
import io.github.profetgit.profetsbackpack.bag.Tier;
import io.github.profetgit.profetsbackpack.client.LanternSwing;
import io.github.profetgit.profetsbackpack.client.light.LanternLight;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;

/** The worn lantern on the real player: how it swings through a sprint, measured every frame, and how its light moves. */
final class LanternScenes {
    private LanternScenes() {}

    private record Sample(double seconds, float[] angles, String part) {}

    private static final List<Sample> SAMPLES = new ArrayList<>();
    private static String part;

    /** Called after every drawn frame. */
    static void onFrame(Minecraft mc) {
        if (part == null || mc.player == null) return;
        float[] a = LanternSwing.probe(mc.player);
        if (a != null) SAMPLES.add(new Sample(System.nanoTime() / 1.0e9, a, part));
    }

    static void wear(Script s, String time) {
        s.server(server -> {
            ServerPlayer p = server.getPlayerList().getPlayers().getFirst();
            p.closeContainer();
            p.getInventory().clearContent();
            Scenarios.command(server, "gamerule advance_time false");
            Scenarios.command(server, "gamerule send_command_feedback false");
            Scenarios.command(server, "time set " + time);
            Scenarios.command(server, "tp @p 0.5 " + Scenarios.ground + " 0.5 0 12");
            ItemStack bag = new ItemStack(Bags.item(Tier.IRON));
            Bags.LANTERN.set(bag, List.of(new ItemStack(Items.LANTERN)));
            Bags.put(p, bag);
        }).waitTicks(30).run(mc -> {
            if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle();
            mc.options.bobView().set(false);
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        });
    }

    private static void keys(Minecraft mc, boolean on) {
        mc.options.keyUp.setDown(on);
        mc.options.keySprint.setDown(on);
    }

    static void swing(Script s) {
        wear(s, "noon");
        s.run(mc -> {
            mc.options.fov().set(30);
            SAMPLES.clear();
            part = "stand";
        }).waitTicks(20)
            .run(mc -> mc.options.keyUp.setDown(true)).waitTicks(20)
            .run(mc -> part = "walk").capture("swing-walk", 150).waitTicks(60)
            .until("frames", 600, mc -> !SelfTest.capturing())
            .run(mc -> {
                keys(mc, true);
                part = "start";
            }).waitTicks(20)
            .run(mc -> part = "run").capture("swing-run", 150).waitTicks(60)
            .until("frames", 600, mc -> !SelfTest.capturing())
            .run(mc -> part = "turn").capture("swing-turn", 150)
            .each(12, mc -> mc.player.setYRot(mc.player.getYRot() + 9)).waitTicks(8)
            .each(12, mc -> mc.player.setYRot(mc.player.getYRot() - 9)).waitTicks(8)
            .until("frames", 600, mc -> !SelfTest.capturing())
            .run(mc -> {
                part = "jump";
                mc.options.keyJump.setDown(true);
            }).waitTicks(40)
            .run(mc -> part = "crazy").capture("swing-crazy", 150)
            .each(50, mc -> {
                mc.player.setYRot(mc.player.getYRot() + (mc.player.tickCount / 7 % 2 == 0 ? 25 : -25));
                mc.options.keyUp.setDown(mc.player.tickCount / 5 % 2 == 0);
                mc.options.keyDown.setDown(mc.player.tickCount / 5 % 2 != 0);
            }).run(mc -> mc.options.keyDown.setDown(false))
            .until("frames", 600, mc -> !SelfTest.capturing())
            .run(mc -> {
                mc.options.keyJump.setDown(false);
                part = "stop";
                keys(mc, false);
            }).capture("swing-stop", 150).waitTicks(60)
            .until("frames", 600, mc -> !SelfTest.capturing())
            .run(mc -> {
                part = null;
                mc.options.fov().set(70);
                report();
            });
    }

    /** Night, a walk past a wall: the light should glide over the ground, not step from block to block. */
    static void glow(Script s) {
        wear(s, "midnight");
        s.server(server -> {
            int g = Scenarios.ground;
            Scenarios.command(server, "fill 4 " + g + " 8 4 " + (g + 3) + " 14 minecraft:stone");
            Scenarios.command(server, "summon pig 3 " + g + " 6 {NoAI:1b}");
        }).waitTicks(30)
            .check("light drawn as expected", mc -> {
                String pack = System.getProperty("profets_backpack.selftest.light", "gpu");
                int want = pack.equals("gpu") ? 0 : pack.equals("held") ? 2 : 3;
                boolean block = mc.level.getBlockState(mc.player.blockPosition().above()).is(net.minecraft.world.level.block.Blocks.LIGHT);
                return LanternLight.mode() == want && LanternLight.onGpu() == (want == 0) && block == (want == 3) ? null
                    : "mode " + LanternLight.mode() + ", gpu " + LanternLight.onGpu() + ", light block " + block;
            })
            .capture("glow-still", 1).waitTicks(5)
            .run(mc -> mc.options.keyUp.setDown(true)).waitTicks(5)
            .capture("glow-walk", 150).waitTicks(50)
            .until("frames", 600, mc -> !SelfTest.capturing())
            .run(mc -> mc.options.keyUp.setDown(false)).waitTicks(10);
    }

    /** Night, the lantern bag worn, held, dropped and set down, with what each spot's light comes to: for running beside dynamic light mods. */
    static void lamps(Script s) {
        wear(s, "midnight");
        s.server(server -> {
            int g = Scenarios.ground;
            Scenarios.command(server, "fill -6 " + g + " 9 6 " + (g + 3) + " 9 minecraft:stone");
            Scenarios.command(server, "gamerule spawn_mobs false");
        }).run(mc -> {
            var mods = io.github.profetgit.profetsbackpack.platform.Platform.get();
            SelfTest.record("lamps: dynamic light mod", true, mods.isModLoaded("lambdynlights") ? "LambDynamicLights" : "none");
        }).waitTicks(40);
        lamp(s, "worn");
        s.server(server -> {
            ServerPlayer p = server.getPlayerList().getPlayers().getFirst();
            p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, Bags.worn(p).copy());
            Bags.put(p, ItemStack.EMPTY);
        }).run(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON)).waitTicks(40);
        lamp(s, "held");
        for (String what : new String[] {"dropped", "dropped-bare", "dropped-lantern"}) {
            s.server(server -> {
                ServerPlayer p = server.getPlayerList().getPlayers().getFirst();
                p.getInventory().clearContent();
                int g = Scenarios.ground;
                Scenarios.command(server, "kill @e[type=item]");
                ItemStack item = new ItemStack(what.equals("dropped-lantern") ? Items.LANTERN : Bags.item(Tier.IRON));
                if (what.equals("dropped")) Bags.LANTERN.set(item, List.of(new ItemStack(Items.LANTERN)));
                var entity = new net.minecraft.world.entity.item.ItemEntity(p.level(), 0.5, g, 3.5, item, 0, 0, 0);
                entity.setNeverPickUp();
                p.level().addFreshEntity(entity);
            }).waitTicks(40);
            lamp(s, what);
        }
        s.server(server -> {
            ServerPlayer p = server.getPlayerList().getPlayers().getFirst();
            int g = Scenarios.ground;
            Scenarios.command(server, "kill @e[type=item]");
            ItemStack bag = new ItemStack(Bags.item(Tier.IRON));
            Bags.LANTERN.set(bag, List.of(new ItemStack(Items.LANTERN)));
            Bags.put(p, bag);
        }).waitTicks(5).run(mc -> io.github.profetgit.profetsbackpack.platform.Platform.get().toServer(new io.github.profetgit.profetsbackpack.bag.BagKeyPayload(true))).waitTicks(30)
            .server(server -> Scenarios.command(server, "tp @p 0.5 " + Scenarios.ground + " -2.5 0 25")).waitTicks(40);
        lamp(s, "setdown");
    }

    private static void lamp(Script s, String name) {
        s.run(mc -> {
            var at = new net.minecraft.core.BlockPos(2, Scenarios.ground, 3);
            var wall = new net.minecraft.core.BlockPos(0, Scenarios.ground + 1, 8);
            SelfTest.record("lamps: " + name, true, String.format(Locale.ROOT, "block light beside %.1f, at the wall %.1f",
                (net.minecraft.util.LightCoordsUtil.getLightCoords(mc.level, at) & 0xFF) / 16.0,
                (net.minecraft.util.LightCoordsUtil.getLightCoords(mc.level, wall) & 0xFF) / 16.0));
        }).capture("lamps-" + name, 1).waitTicks(10);
    }

    static void mine(Script s) {
        wear(s, "midnight");
        MineScene.mine(s, () -> Scenarios.ground, Scenarios::command);
    }

    static void climb(Script s) {
        wear(s, "midnight");
        MineScene.climb(s, () -> Scenarios.ground, Scenarios::command);
    }

    /** A bag in the hand: its lantern swings and lights the way, in both views. */
    static void inhand(Script s) {
        float[] low = {9}, high = {-9};
        wear(s, "midnight");
        s.server(server -> {
            ServerPlayer p = server.getPlayerList().getPlayers().getFirst();
            ItemStack bag = Bags.worn(p).copy();
            Bags.put(p, ItemStack.EMPTY);
            p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, bag);
            int g = Scenarios.ground;
            Scenarios.command(server, "fill 4 " + g + " 8 4 " + (g + 3) + " 14 minecraft:stone");
        }).run(mc -> {
            // an animation mod's welcome screen
            mc.gui.setScreen(null);
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            if (mc.gui.hud.isHidden()) mc.gui.hud.toggle();
        }).waitTicks(40)
            .check("a held bag's lantern lights the ground", mc -> {
                int lit = LanternLight.light(mc.player.blockPosition().south(2), 0) & 0xFF;
                boolean block = mc.level.getBlockState(mc.player.blockPosition().above()).is(net.minecraft.world.level.block.Blocks.LIGHT);
                return LanternLight.mode() == 2 || block || LanternLight.onGpu() && lit > 150 ? null : "light " + lit + ", mode " + LanternLight.mode();
            })
            .capture("inhand-still", 1).waitTicks(5)
            .run(mc -> mc.options.keyUp.setDown(true)).waitTicks(5)
            .capture("inhand-walk", 150)
            .each(25, mc -> {
                mc.player.setYRot(mc.player.getYRot() + 6);
                float[] a = io.github.profetgit.profetsbackpack.client.HeldSwing.probe(mc.player);
                if (a == null) return;
                low[0] = Math.min(low[0], Math.min(a[2], a[3]));
                high[0] = Math.max(high[0], Math.max(a[2], a[3]));
            })
            .until("frames", 600, mc -> !SelfTest.capturing())
            .run(mc -> mc.options.keyUp.setDown(false))
            .check("the held lantern swings", mc -> high[0] - low[0] > 0.1F && high[0] - low[0] < 1.6F ? null : "from " + low[0] + " to " + high[0])
            .run(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT)).waitTicks(20)
            .capture("inhand-third", 1).waitTicks(5)
            .run(mc -> mc.options.keyUp.setDown(true)).waitTicks(5)
            .capture("inhand-thirdwalk", 90)
            .until("frames", 600, mc -> !SelfTest.capturing())
            .run(mc -> {
                mc.options.keyUp.setDown(false);
                mc.gui.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player));
            }).waitTicks(10).capture("inhand-portrait", 1).waitTicks(5).run(mc -> mc.player.closeContainer());
    }

    private static void report() {
        StringBuilder csv = new StringBuilder("part,seconds,chain_a,chain_b,lamp_a,lamp_b\n");
        for (Sample x : SAMPLES) {
            csv.append(String.format(Locale.ROOT, "%s,%.5f,%.4f,%.4f,%.4f,%.4f%n", x.part, x.seconds, x.angles[0], x.angles[1], x.angles[2], x.angles[3]));
        }
        try {
            Files.createDirectories(SelfTest.out());
            Files.writeString(SelfTest.out().resolve("swing.csv"), csv);
        } catch (IOException e) {
            SelfTest.record("swing.csv", false, e.toString());
        }
        for (String name : new String[] {"walk", "run", "turn", "jump", "crazy", "stop"}) {
            double fastest = 0, low = 9, high = -9;
            for (int i = 1; i < SAMPLES.size(); i++) {
                Sample a = SAMPLES.get(i - 1), b = SAMPLES.get(i);
                if (!b.part.equals(name) || !a.part.equals(name)) continue;
                double dt = b.seconds - a.seconds;
                double da = b.angles[2] - a.angles[2], db = b.angles[3] - a.angles[3];
                if (dt > 0.004) fastest = Math.max(fastest, Math.toDegrees(Math.sqrt(da * da + db * db)) / dt);
                low = Math.min(low, Math.min(b.angles[2], b.angles[3]));
                high = Math.max(high, Math.max(b.angles[2], b.angles[3]));
            }
            SelfTest.record("lantern " + name, fastest < 250, String.format(Locale.ROOT, "fastest %.0f deg/s, angles %.0f to %.0f deg", fastest, Math.toDegrees(low), Math.toDegrees(high)));
        }
    }
}
