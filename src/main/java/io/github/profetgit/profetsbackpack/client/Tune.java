package io.github.profetgit.profetsbackpack.client;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import io.github.profetgit.profetsbackpack.platform.Platform;

/** The swing's knobs, in config/profets_backpack.json; re-read while the game runs. */
final class Tune {
    static float stiffness = 90.0F;
    static float damping = 4.5F;
    static float bounce = 1.0F;
    static float swing = 1.0F;
    /** How far the worn lantern swings, how quickly, and how soon it comes to rest: 1 is as made. */
    static float lanternAmount = 1.0F;
    static float lanternSpeed = 1.0F;
    static float lanternSettle = 1.0F;
    /** Arms and bag move when a bag is set down or taken up. */
    static boolean moves = true;

    private static FileTime seen;
    private static long checked;

    private Tune() {}

    static void reload() {
        long now = System.currentTimeMillis();
        if (now - checked < 500 || Platform.get() == null) return;
        checked = now;
        Path file = Platform.get().configDir().resolve("profets_backpack.json");
        try {
            if (!Files.exists(file) || !Files.readString(file).contains("\"lanternAmount\"")) {
                if (Files.exists(file)) take(JsonParser.parseString(Files.readString(file)).getAsJsonObject());
                JsonObject json = new JsonObject();
                json.addProperty("stiffness", stiffness);
                json.addProperty("damping", damping);
                json.addProperty("bounce", bounce);
                json.addProperty("swing", swing);
                json.addProperty("lanternAmount", lanternAmount);
                json.addProperty("lanternSpeed", lanternSpeed);
                json.addProperty("lanternSettle", lanternSettle);
                json.addProperty("moves", moves);
                Files.writeString(file, new GsonBuilder().setPrettyPrinting().create().toJson(json));
            }
            FileTime time = Files.getLastModifiedTime(file);
            if (time.equals(seen)) return;
            seen = time;
            take(JsonParser.parseString(Files.readString(file)).getAsJsonObject());
        } catch (IOException | RuntimeException e) {
            ProfetsBackpackClient.LOG.warn("Could not read {}: {}", file, e.toString());
        }
    }

    private static void take(JsonObject json) {
        stiffness = read(json, "stiffness", stiffness, 10, 400);
        damping = read(json, "damping", damping, 0.5F, 40);
        bounce = read(json, "bounce", bounce, 0, 4);
        swing = read(json, "swing", swing, 0, 4);
        lanternAmount = read(json, "lanternAmount", lanternAmount, 0, 3);
        lanternSpeed = read(json, "lanternSpeed", lanternSpeed, 0.3F, 3);
        lanternSettle = read(json, "lanternSettle", lanternSettle, 0.3F, 6);
        moves = !json.has("moves") || json.get("moves").getAsBoolean();
    }

    private static float read(JsonObject json, String key, float fallback, float min, float max) {
        return json.has(key) ? Math.clamp(json.get(key).getAsFloat(), min, max) : fallback;
    }
}
