package io.github.profetgit.profetsbackpack.client.light;

import io.github.profetgit.profetsbackpack.bag.Bags;
import io.github.profetgit.profetsbackpack.bag.LightModePayload;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;

/**
 * The light of lanterns on worn and held bags, drawn by the graphics card: found once a tick, moved every frame, worked out by
 * {@link LightMap} and added in the terrain's vertex shader, so nothing in the world is rebuilt and it glides with the
 * wearer. Where the shader can't be used the server's light blocks do it instead ({@code bag/WornLight}); with a shader
 * pack that lights held items, your own lantern shines through that ({@link HeldLight}).
 */
public final class LanternLight {
    private static final float FULL = 15f, FADE_SECONDS = 0.15f;
    /** Ticks to wait for Sodium's shader before settling for light blocks: it is only compiled when terrain is drawn. */
    private static final int PATIENCE = 100;

    /** Tests: acts as if the shader could not be used. */
    private static final boolean BLOCKS = "blocks".equals(System.getProperty("profets_backpack.selftest.light"));

    static final class Glow {
        final LivingEntity player;
        float target, shown;
        double x, y, z;

        Glow(LivingEntity player) {
            this.player = player;
        }
    }

    private static final List<Glow> GLOWS = new ArrayList<>();
    private static ClientLevel level;
    private static boolean gpu;
    private static int sent = -1, waited;
    private static long lastFrame;

    private LanternLight() {}

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(LanternLight::tick);
        ClientPlayConnectionEvents.JOIN.register((handler, sender, mc) -> {
            sent = -1;
            waited = 0;
        });
    }

    private static void tick(Minecraft mc) {
        if (mc.level != level) {
            level = mc.level;
            GLOWS.clear();
        }
        if (level == null || mc.player == null) return;
        boolean pack = ShaderPacks.inUse();
        gpu = !pack && !BLOCKS && ShaderPatcher.works(FabricLoader.getInstance().isModLoaded("sodium"));
        tell(pack);
        for (int i = 0; i < GLOWS.size(); i++) GLOWS.get(i).target = 0f;
        if (!gpu) return;
        for (Player player : level.players()) {
            if (!player.isSpectator() && player.isAlive() && !player.isUnderWater()) shine(player);
        }
        for (Entity entity : level.entitiesForRendering()) {
            if (entity instanceof ArmorStand stand && !stand.isUnderWater()) shine(stand);
        }
    }

    private static void shine(LivingEntity wearer) {
        int light = Bags.light(Bags.shining(wearer));
        if (light <= 0) return;
        Glow glow = glow(wearer);
        if (glow == null) GLOWS.add(glow = new Glow(wearer));
        glow.target = light;
    }

    /** Says which lanterns the server should still light with blocks for this player. */
    private static void tell(boolean pack) {
        if (!gpu && !pack && !BLOCKS && !ShaderPatcher.failed() && ++waited < PATIENCE) return;
        int mode = gpu ? 0 : pack && HeldLight.asked() ? LightModePayload.OTHERS : LightModePayload.OWN | LightModePayload.OTHERS;
        if (mode == sent || !ClientPlayNetworking.canSend(LightModePayload.TYPE)) return;
        sent = mode;
        ClientPlayNetworking.send(new LightModePayload(mode));
    }

    private static Glow glow(Entity player) {
        for (int i = 0; i < GLOWS.size(); i++) if (GLOWS.get(i).player == player) return GLOWS.get(i);
        return null;
    }

    /** Moves the lights to where they are this frame. Runs before entities are extracted, they ask for their light. */
    public static void place(Minecraft mc) {
        long now = System.nanoTime();
        float step = FULL * Math.min((now - lastFrame) / 1e9f, 0.25f) / FADE_SECONDS;
        lastFrame = now;
        float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        for (int i = GLOWS.size() - 1; i >= 0; i--) {
            Glow g = GLOWS.get(i);
            g.shown = g.shown < g.target ? Math.min(g.target, g.shown + step) : Math.max(g.target, g.shown - step);
            if (g.shown <= 0f && g.target <= 0f) {
                GLOWS.remove(i);
                continue;
            }
            // the middle of the wearer: the lamp itself can be inside a wall they lean on
            g.x = Mth.lerp(partial, g.player.xo, g.player.getX());
            g.y = Mth.lerp(partial, g.player.yo, g.player.getY()) + g.player.getBbHeight() * 0.55;
            g.z = Mth.lerp(partial, g.player.zo, g.player.getZ());
        }
        LightMap.place(mc, GLOWS);
    }

    /** An entity's light with the lanterns in it. Who carries one stands in all of it. */
    public static int light(Entity entity, float partial, int coords) {
        if (GLOWS.isEmpty() && !LightMap.shining()) return coords;
        Glow own = glow(entity);
        return light(own == null ? 0f : own.shown, Mth.lerp(partial, entity.xo, entity.getX()),
            Mth.lerp(partial, entity.yo, entity.getY()) + 0.5, Mth.lerp(partial, entity.zo, entity.getZ()), coords);
    }

    /** The same for a block's place. */
    public static int light(BlockPos pos, int coords) {
        if (GLOWS.isEmpty() && !LightMap.shining()) return coords;
        return light(0f, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, coords);
    }

    private static int light(float best, double x, double y, double z, int coords) {
        best = Math.max(best, LightMap.at(x, y, z));
        for (int i = 0; i < GLOWS.size(); i++) {
            Glow g = GLOWS.get(i);
            if (g.shown <= best || LightMap.holds(g.x, g.y, g.z)) continue;
            double dx = g.x - x, dy = g.y - y, dz = g.z - z;
            best = Math.max(best, g.shown - (float) Math.sqrt(dx * dx + dy * dy + dz * dz));
        }
        int block = Math.min(240, Math.round(best * 16f)); // the game's own units: 16 to a level, so it fades smoothly
        return block > (coords & 0xFF) ? coords & ~0xFF | block : coords;
    }

    static List<Glow> glows() {
        return GLOWS;
    }

    /** Tests: whether the graphics card draws the light, and what was last told to the server. */
    public static boolean onGpu() {
        return gpu;
    }

    public static int mode() {
        return sent;
    }
}
