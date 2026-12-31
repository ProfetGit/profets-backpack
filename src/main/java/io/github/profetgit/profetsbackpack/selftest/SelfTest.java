package io.github.profetgit.profetsbackpack.selftest;

import com.mojang.blaze3d.platform.NativeImage;
import io.github.profetgit.profetsbackpack.client.ProfetsBackpackClient;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;

/**
 * In-game test runner, inert unless -Dprofets_backpack.selftest=&lt;out dir&gt; is set (ModTest sets it). Mode "boot" only
 * checks that the title screen is reached; "full" creates a world and runs {@link Scenarios}. Results go to
 * results.json, captured frames to frames/&lt;name&gt;/, then the game quits. With -Dmodtest.warm (tools/ModTest/warm.py)
 * it stays open instead and runs the next request (scene, vars, out dir) when one arrives.
 */
public final class SelfTest {
    private static String out = System.getProperty("profets_backpack.selftest");
    private static String mode = System.getProperty("profets_backpack.selftest.mode", "full");
    private static final List<String> RESULTS = new ArrayList<>();
    private static final boolean WARM = ModTestHook.warm();
    private static ExecutorService writer = Executors.newFixedThreadPool(2);

    private static boolean finished = WARM;
    private static boolean leaving, keepWorld;
    private static int guiScale = -1;
    private static int titleTicks, ticks;
    private static List<Script.Step> steps;
    private static int index;
    private static String captureName;
    private static int captureLeft, captureFrame;

    private SelfTest() {}

    /** Yaw, pitch, distance and height above the feet of a camera that follows the player without turning, or null. */
    public static float[] film;

    public static boolean active() {
        return out != null || WARM;
    }

    public static void onClientTick(Minecraft mc) {
        if (finished) {
            if (WARM) pollRequest(mc);
            return;
        }
        if (++ticks % 400 == 0) {
            ProfetsBackpackClient.LOG.info("[selftest] step {}/{} screen={}", index, steps == null ? 0 : steps.size(),
                mc.gui.screen() == null ? null : mc.gui.screen().getClass().getSimpleName());
        }
        if (steps == null) {
            if (WARM && keepWorld && mc.level != null) {
                record("boot", true, "warm client, world kept");
            } else {
                // multiplayer: the client joins the server straight away, there is no title screen to wait for
                if (mode.equals("mp")) {
                    if (mc.player == null || mc.gui.screen() != null || ++titleTicks < 40) return;
                } else {
                    if (WARM && !leftWorld(mc)) return;
                    if (!mc.isGameLoadFinished() || !(mc.gui.screen() instanceof TitleScreen) || ++titleTicks < 20) return;
                }
                ModTestHook.audit();
                record("boot", true, mode.equals("mp") ? "joined the server" : "title screen reached");
            }
            if (mode.equals("boot")) {
                finish(mc);
                return;
            }
            steps = Scenarios.build().steps;
        }
        try {
            while (index < steps.size() && steps.get(index).tick(mc)) index++;
        } catch (Throwable t) {
            ProfetsBackpackClient.LOG.error("[selftest] step {} failed", index, t);
            record("step " + index, false, t.toString());
            index = steps.size();
        }
        if (index >= steps.size()) finish(mc);
    }

    public static void onFrame(Minecraft mc) {
        SwayScene.onFrame(mc);
//? if >=26.1 {
        LanternScenes.onFrame(mc);
        MoveScenes.onFrame();
//?}
        if (captureLeft <= 0) return;
        Path file = Path.of(out, "frames", captureName, String.format("f%03d.png", captureFrame++));
        captureLeft--;
        TestCompat.screenshot(mc.gameRenderer.mainRenderTarget(), (NativeImage img) -> writer.execute(() -> {
            try (img) {
                Files.createDirectories(file.getParent());
                img.writeToFile(file);
            } catch (IOException e) {
                ProfetsBackpackClient.LOG.warn("[selftest] frame write failed: {}", e.toString());
            }
        }));
    }

    static Path out() {
        return Path.of(out);
    }

    /** Ends a capture and leaves a note beside its frames. */
    static void stopCapture(String note) {
        captureLeft = 0;
        Path dir = Path.of(out, "frames", captureName);
        try {
            Files.createDirectories(dir);
            Files.writeString(dir.resolve("stamps.txt"), note);
        } catch (IOException e) {
            ProfetsBackpackClient.LOG.warn("[selftest] note write failed: {}", e.toString());
        }
    }

    /** Whether every captured frame is on disk: a game that quits earlier loses some. */
    static boolean written() {
        var pool = (java.util.concurrent.ThreadPoolExecutor) writer;
        return pool.getQueue().isEmpty() && pool.getActiveCount() == 0;
    }

    static boolean capturing() {
        return captureLeft > 0;
    }

    static void startCapture(String name, int frames) {
        captureName = name;
        captureLeft = frames;
        captureFrame = 0;
    }

    public static void record(String name, boolean pass, String detail) {
        RESULTS.add(String.format("{\"name\":\"%s\",\"pass\":%s,\"detail\":\"%s\"}",
            name, pass, detail.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", " ")));
        ProfetsBackpackClient.LOG.info("[selftest] {} {} {}", pass ? "PASS" : "FAIL", name, detail);
    }

    private static void finish(Minecraft mc) {
        finished = true;
        writer.shutdown();
        try {
            writer.awaitTermination(30, TimeUnit.SECONDS);
        } catch (InterruptedException ignored) {
        }
        String json = String.format("{\"loader\":\"%s\",\"mc\":\"%s\",\"results\":[%s]}%n",
            io.github.profetgit.profetsbackpack.platform.Platform.get().loader(), TestCompat.versionName(), String.join(",", RESULTS));
        try {
            Files.createDirectories(Path.of(out));
            Files.writeString(Path.of(out, "results.json"), json);
        } catch (IOException e) {
            ProfetsBackpackClient.LOG.error("[selftest] could not write results", e);
        }
        if (WARM) ModTestHook.done();
        else mc.stop();
    }

    /** Warm client: starts the next request, or quits the game after 30 idle minutes. */
    private static void pollRequest(Minecraft mc) {
        Map<String, String> request = ModTestHook.nextRequest();
        if (request == null) {
            if (ModTestHook.idleExpired()) {
                ProfetsBackpackClient.LOG.info("[selftest] warm client idle for too long, quitting");
                mc.stop();
            }
            return;
        }
        ModTestHook.applyProps(request);
        out = request.get("out");
        mode = System.getProperty("profets_backpack.selftest.mode", "full");
        keepWorld = "1".equals(request.get("keep_world"));
        if (guiScale < 0) guiScale = mc.options.guiScale().get();
        else if (mc.options.guiScale().get() != guiScale) {
            mc.options.guiScale().set(guiScale);
            mc.resizeGui();
        }
        RESULTS.clear();
        writer = Executors.newFixedThreadPool(2);
        steps = null;
        index = 0;
        titleTicks = 0;
        captureName = null;
        captureLeft = captureFrame = 0;
        leaving = false;
        finished = false;
        ProfetsBackpackClient.LOG.info("[selftest] warm request {} out={}", request.get("id"), out);
    }

    /** Warm client: false while the world of the last run is still closing (the next run starts from the title screen). */
    private static boolean leftWorld(Minecraft mc) {
        if (mc.level != null || mc.getSingleplayerServer() != null) {
            if (!leaving) {
                leaving = true;
                TestCompat.leaveWorld(mc);
            }
            return false;
        }
        if (!(mc.gui.screen() instanceof TitleScreen)) mc.gui.setScreen(new TitleScreen());
        return true;
    }
}
