package io.github.profetgit.profetsbackpack.client.light;

import io.github.profetgit.profetsbackpack.bag.Bags;
import io.github.profetgit.profetsbackpack.bag.LightModePayload;
import io.github.profetgit.profetsbackpack.platform.Platform;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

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
    /** The same for who asks for light: Create's drawing does from threads of its own. */
    private static volatile Glow[] lit = {};
    private static ClientLevel level;
    private static boolean gpu;
    private static int sent = -1, waited;
    private static long lastFrame;

    private LanternLight() {}

    public static void joined() {
        sent = -1;
        waited = 0;
    }

    public static void tick(Minecraft mc) {
        if (mc.level != level) {
            level = mc.level;
            GLOWS.clear();
            lit = new Glow[0];
        }
        if (level == null || mc.player == null) return;
        boolean pack = ShaderPacks.inUse();
        gpu = !pack && !BLOCKS && works();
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

    /** After the tick, before anything is drawn. */
    public static void tellOthers() {
        if (level != null) KeptLight.tick(level, lit);
    }

//? if >=26.1 {
    private static boolean works() {
        return ShaderPatcher.works(Platform.get().isModLoaded("sodium"));
    }

    private static boolean failed() {
        return ShaderPatcher.failed();
    }
//?} else {
/*    private static boolean works() {
        return OldLight.works();
    }

    private static boolean failed() {
        return OldLight.failed();
    }
*///?}

    private static void shine(LivingEntity wearer) {
        int light = Bags.light(Bags.shining(wearer));
        if (light <= 0) return;
        Glow glow = glow(wearer);
        if (glow == null) GLOWS.add(glow = new Glow(wearer));
        glow.target = light;
    }

    /** Says which lanterns the server should still light with blocks for this player. */
    private static void tell(boolean pack) {
        if (!gpu && !pack && !BLOCKS && !failed() && ++waited < PATIENCE) return;
        int mode = gpu ? 0 : pack && HeldLight.asked() ? LightModePayload.OTHERS : LightModePayload.OWN | LightModePayload.OTHERS;
        if (mode == sent) return;
        sent = mode;
        Platform.get().toServer(new LightModePayload(mode));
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
        if (lit.length > 0 || !GLOWS.isEmpty()) lit = GLOWS.toArray(Glow[]::new);
        LightMap.place(mc, GLOWS);
    }

    /** An entity's light with the lanterns in it. Who carries one stands in all of it. */
    public static int light(Entity entity, float partial, int coords) {
        Glow[] glows = lit;
        if (glows.length == 0 && !LightMap.shining()) return coords;
        float own = 0f;
        for (Glow g : glows) if (g.player == entity) own = g.shown;
        return light(own, Mth.lerp(partial, entity.xo, entity.getX()),
            Mth.lerp(partial, entity.yo, entity.getY()) + 0.5, Mth.lerp(partial, entity.zo, entity.getZ()), coords);
    }

    /** The same for a block's place. A full block has no light inside: smooth lighting counts on that. */
    public static int light(BlockState state, BlockPos pos, int coords) {
        if (lit.length == 0 && !LightMap.shining() || LightMap.full(state)) return coords;
        return brighter(LightMap.at(pos), pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, coords);
    }

    public static int light(BlockPos pos, int coords) {
        return light(Blocks.AIR.defaultBlockState(), pos, coords);
    }

    /** The same for a spot, such as where a crumb is: half in a wall it takes the light in front of the wall. */
    public static int light(double x, double y, double z, int coords) {
        return lit.length == 0 && !LightMap.shining() ? coords : light(0f, x, y, z, coords);
    }

    /**
     * Whether what asks for the light of a block draws it anew every frame: the world itself, or the view one of my other
     * mods has of it while it moves a copy of a block (a block being mined, a falling tree). Chunk meshes ask through
     * views of their own and must not see the lights; the terrain shader adds them there.
     */
    public static boolean sees(Object view) {
        return view instanceof ClientLevel || view != null && COPIES.get(view.getClass());
    }

    private static final ClassValue<Boolean> COPIES = new ClassValue<>() {
        @Override
        protected Boolean computeValue(Class<?> type) {
            return type.getName().startsWith("io.github.profetgit.");
        }
    };

    private static int light(float best, double x, double y, double z, int coords) {
        return brighter(Math.max(best, LightMap.at(x, y, z)), x, y, z, coords);
    }

    private static int brighter(float best, double x, double y, double z, int coords) {
        for (Glow g : lit) {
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
