package io.github.profetgit.profetsbackpack;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;

/** Server options from config/profets_backpack_server.json: read at server start, missing keys get defaults, unknown keys stay. */
public final class Config {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static volatile double magnetRange = 5.0;
    private static volatile boolean magnetEnabled = true;
    private static volatile boolean ownerOnly = false;

    private Config() {}

    public static double magnetRange() {
        return magnetRange;
    }

    public static boolean magnetEnabled() {
        return magnetEnabled;
    }

    /** A placed bag opens only for the player who set it down. Checked in BagBlockEntity.mayUse. */
    public static boolean ownerOnly() {
        return ownerOnly;
    }

    public static void load() {
        Path file = FabricLoader.getInstance().getConfigDir().resolve("profets_backpack_server.json");
        JsonObject json = new JsonObject();
        if (Files.exists(file)) {
            try (Reader in = Files.newBufferedReader(file)) {
                JsonElement parsed = JsonParser.parseReader(in);
                if (parsed.isJsonObject()) json = parsed.getAsJsonObject();
            } catch (IOException | RuntimeException e) {
                ProfetsBackpack.LOG.warn("Could not read {}: {}", file, e.toString());
            }
        }
        boolean complete = json.has("magnetRange") && json.has("magnetEnabled") && json.has("ownerOnly");
        magnetRange = Math.max(1.0, Math.min(32.0, number(json, "magnetRange", 5.0)));
        magnetEnabled = bool(json, "magnetEnabled", true);
        ownerOnly = bool(json, "ownerOnly", false);
        if (!complete) {
            if (!json.has("magnetRange")) json.addProperty("magnetRange", 5);
            if (!json.has("magnetEnabled")) json.addProperty("magnetEnabled", true);
            if (!json.has("ownerOnly")) json.addProperty("ownerOnly", false);
            try (Writer out = Files.newBufferedWriter(file)) {
                GSON.toJson(json, out);
            } catch (IOException e) {
                ProfetsBackpack.LOG.warn("Could not write {}: {}", file, e.toString());
            }
        }
    }

    private static double number(JsonObject json, String key, double fallback) {
        JsonElement e = json.get(key);
        try {
            return e != null && e.isJsonPrimitive() ? e.getAsDouble() : fallback;
        } catch (NumberFormatException ex) {
            return fallback;
        }
    }

    private static boolean bool(JsonObject json, String key, boolean fallback) {
        JsonElement e = json.get(key);
        return e != null && e.isJsonPrimitive() && e.getAsJsonPrimitive().isBoolean() ? e.getAsBoolean() : fallback;
    }
}
