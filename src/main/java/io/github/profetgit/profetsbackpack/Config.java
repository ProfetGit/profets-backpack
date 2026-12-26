package io.github.profetgit.profetsbackpack;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.profetgit.profetsbackpack.bag.Tier;
import io.netty.buffer.ByteBuf;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import io.github.profetgit.profetsbackpack.platform.Platform;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;

/** Server options from config/profets_backpack_server.json: read at server start, missing keys get defaults, unknown keys stay. */
public final class Config {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static volatile double magnetRange = 5.0;
    private static volatile boolean magnetEnabled = true;
    private static volatile boolean ownerOnly = false;
    private static volatile boolean sneakSetDown = true;
    private static volatile Shared shared = Shared.DEFAULT;

    /** What the screen and tooltips need as well: the server sends these to every player who joins. */
    public record Shared(int rowsLeather, int rowsIron, int rowsNetherite, int stackMultiplier, List<String> disabledGadgets, List<String> bannedItems, boolean oneBackpack) {
        static final Shared DEFAULT = new Shared(1, 3, 6, 4, List.of(), List.of(), false);
        // composite takes no more than six fields on 1.21.1, so the seventh is added around it
        private static final StreamCodec<ByteBuf, Shared> SIX = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, Shared::rowsLeather, ByteBufCodecs.VAR_INT, Shared::rowsIron, ByteBufCodecs.VAR_INT, Shared::rowsNetherite,
            ByteBufCodecs.VAR_INT, Shared::stackMultiplier, ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), Shared::disabledGadgets,
            ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), Shared::bannedItems,
            (leather, iron, netherite, stacks, gadgets, banned) -> new Shared(leather, iron, netherite, stacks, gadgets, banned, false));
        public static final StreamCodec<ByteBuf, Shared> CODEC = StreamCodec.composite(SIX, settings -> settings, ByteBufCodecs.BOOL, Shared::oneBackpack,
            (six, one) -> new Shared(six.rowsLeather, six.rowsIron, six.rowsNetherite, six.stackMultiplier, six.disabledGadgets, six.bannedItems, one));
    }

    public static Shared shared() {
        return shared;
    }

    public static void use(Shared settings) {
        shared = settings;
    }

    public static int rows(Tier tier) {
        return switch (tier) { case LEATHER -> shared.rowsLeather; case IRON -> shared.rowsIron; case NETHERITE -> shared.rowsNetherite; };
    }

    /** How many normal stacks fit in one slot with Deep Pockets. */
    public static int stackMultiplier() {
        return shared.stackMultiplier;
    }

    /** A player in survival or adventure may have only one backpack on them. */
    public static boolean oneBackpack() {
        return shared.oneBackpack;
    }

    public static boolean gadgetEnabled(String id) {
        return !shared.disabledGadgets.contains(id);
    }

    /** Items the pack keeps out of bags: ids, or tags with a # in front. */
    public static boolean banned(ItemStack stack) {
        for (String entry : shared.bannedItems) {
            boolean tag = entry.startsWith("#");
            Identifier id = Identifier.tryParse(tag ? entry.substring(1) : entry);
            if (id == null) continue;
            if (tag ? stack.is(TagKey.create(Registries.ITEM, id)) : BuiltInRegistries.ITEM.getKey(stack.getItem()).equals(id)) return true;
        }
        return false;
    }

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

    /** Sneak and right-click the ground with empty hands sets the worn bag down. */
    public static boolean sneakSetDown() {
        return sneakSetDown;
    }

    public static void load() {
        Path file = Platform.get().configDir().resolve("profets_backpack_server.json");
        JsonObject json = new JsonObject();
        if (Files.exists(file)) {
            try (Reader in = Files.newBufferedReader(file)) {
                JsonElement parsed = JsonParser.parseReader(in);
                if (parsed.isJsonObject()) json = parsed.getAsJsonObject();
            } catch (IOException | RuntimeException e) {
                ProfetsBackpack.LOG.warn("Could not read {}: {}", file, e.toString());
            }
        }
        shared = new Shared(rows(json, "rowsLeather", 1), rows(json, "rowsIron", 3), rows(json, "rowsNetherite", 6),
            (int) Math.clamp(number(json, "stackMultiplier", 4), 1, 16), strings(json, "disabledGadgets"), strings(json, "bannedItems"), bool(json, "oneBackpack", false));
        boolean complete = json.has("rowsLeather") && json.has("rowsIron") && json.has("rowsNetherite") && json.has("stackMultiplier")
            && json.has("disabledGadgets") && json.has("bannedItems") && json.has("magnetRange") && json.has("magnetEnabled") && json.has("ownerOnly") && json.has("sneakSetDown") && json.has("oneBackpack");
        magnetRange = Math.max(1.0, Math.min(32.0, number(json, "magnetRange", 5.0)));
        magnetEnabled = bool(json, "magnetEnabled", true);
        ownerOnly = bool(json, "ownerOnly", false);
        sneakSetDown = bool(json, "sneakSetDown", true);
        if (!complete) {
            if (!json.has("magnetRange")) json.addProperty("magnetRange", 5);
            if (!json.has("magnetEnabled")) json.addProperty("magnetEnabled", true);
            if (!json.has("ownerOnly")) json.addProperty("ownerOnly", false);
            if (!json.has("sneakSetDown")) json.addProperty("sneakSetDown", true);
            for (String key : List.of("rowsLeather", "rowsIron", "rowsNetherite")) if (!json.has(key)) json.addProperty(key, rows(Tier.values()[List.of("rowsLeather", "rowsIron", "rowsNetherite").indexOf(key)]));
            if (!json.has("stackMultiplier")) json.addProperty("stackMultiplier", 4);
            if (!json.has("disabledGadgets")) json.add("disabledGadgets", new JsonArray());
            if (!json.has("bannedItems")) json.add("bannedItems", new JsonArray());
            if (!json.has("oneBackpack")) json.addProperty("oneBackpack", false);
            try (Writer out = Files.newBufferedWriter(file)) {
                GSON.toJson(json, out);
            } catch (IOException e) {
                ProfetsBackpack.LOG.warn("Could not write {}: {}", file, e.toString());
            }
        }
    }

    private static int rows(JsonObject json, String key, int fallback) {
        return (int) Math.clamp(number(json, key, fallback), 1, 6);
    }

    private static List<String> strings(JsonObject json, String key) {
        List<String> all = new ArrayList<>();
        if (json.get(key) instanceof JsonArray array) for (JsonElement e : array) if (e.isJsonPrimitive()) all.add(e.getAsString());
        return List.copyOf(all);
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
