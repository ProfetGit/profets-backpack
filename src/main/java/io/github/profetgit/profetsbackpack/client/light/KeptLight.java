package io.github.profetgit.profetsbackpack.client.light;

import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.SectionPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.LevelAccessor;

/**
 * Create's cogs and shafts: Flywheel draws them and keeps the light it looked up until the world's light changes there.
 * This tells it where a lantern's light changed. Reached by name, so Flywheel stays optional; without it nothing happens.
 */
final class KeptLight {
    /** Client ticks between two rounds, and ticks until the light map has faded over: a place is told again then. */
    private static final int EVERY = 2, SETTLE = 8;

    private static final class Told {
        final LanternLight.Glow glow;
        double x, y, z;
        float level;

        Told(LanternLight.Glow glow) {
            this.glow = glow;
        }
    }

    private static final List<Told> TOLD = new ArrayList<>();
    private static final LongOpenHashSet CHANGED = new LongOpenHashSet();
    /** Sections to tell again, and the tick to do it: also where a lantern was, however far off it is by then. */
    private static final Long2IntOpenHashMap LATER = new Long2IntOpenHashMap();
    private static Method get, blockEntities, entities, lightUpdate;
    private static ClientLevel level;
    private static boolean looked, stale;
    private static int ticks;

    private KeptLight() {}

    static boolean present() {
        if (looked) return get != null;
        looked = true;
        try {
            ClassLoader loader = KeptLight.class.getClassLoader();
            Class<?> manager = Class.forName("dev.engine_room.flywheel.impl.visualization.VisualizationManagerImpl", false, loader);
            blockEntities = manager.getMethod("blockEntities");
            entities = manager.getMethod("entities");
            lightUpdate = Class.forName("dev.engine_room.flywheel.impl.visualization.VisualManagerImpl", false, loader).getMethod("onLightUpdate", long.class);
            get = manager.getMethod("get", LevelAccessor.class);
        } catch (ReflectiveOperationException | LinkageError e) {
            get = null;
        }
        return get != null;
    }

    /** A block that stops light came or went: the light around it is another. */
    static void stale() {
        stale = true;
    }

    /** Client tick: Flywheel's own threads read the set of changed sections while a frame is drawn. */
    static void tick(ClientLevel now, LanternLight.Glow[] glows) {
        if (!present()) return;
        if (now != level) {
            level = now;
            TOLD.clear();
            LATER.clear();
        }
        if (++ticks % EVERY != 0 || glows.length == 0 && TOLD.isEmpty() && LATER.isEmpty()) return;
        for (LanternLight.Glow glow : glows) if (glow.shown > 0f && told(glow) == null) TOLD.add(new Told(glow));
        for (int i = TOLD.size() - 1; i >= 0; i--) {
            Told t = TOLD.get(i);
            LanternLight.Glow g = t.glow;
            float shown = shines(glows, g) ? g.shown : 0f;
            double dx = g.x - t.x, dy = g.y - t.y, dz = g.z - t.z;
            if (shown == 0f) {
                sections(t, true);
                TOLD.remove(i);
            } else if (Math.abs(shown - t.level) > 0.25f || dx * dx + dy * dy + dz * dz > 0.0064) {
                sections(t, true);
                t.x = g.x;
                t.y = g.y;
                t.z = g.z;
                t.level = shown;
                sections(t, true);
            } else if (stale) sections(t, false);
        }
        stale = false;
        for (var i = LATER.long2IntEntrySet().fastIterator(); i.hasNext(); ) {
            var later = i.next();
            if (later.getIntValue() > ticks) continue;
            CHANGED.add(later.getLongKey());
            i.remove();
        }
        if (!CHANGED.isEmpty()) tell();
        CHANGED.clear();
    }

    private static Told told(LanternLight.Glow glow) {
        for (int i = 0; i < TOLD.size(); i++) if (TOLD.get(i).glow == glow) return TOLD.get(i);
        return null;
    }

    private static boolean shines(LanternLight.Glow[] glows, LanternLight.Glow glow) {
        for (LanternLight.Glow g : glows) if (g == glow) return true;
        return false;
    }

    /** The sections its light reaches: told now or not, and once more when the light has settled. */
    private static void sections(Told t, boolean now) {
        if (t.level <= 0f) return;
        int fromX = section(t.x - t.level), toX = section(t.x + t.level), fromY = section(t.y - t.level), toY = section(t.y + t.level);
        int fromZ = section(t.z - t.level), toZ = section(t.z + t.level);
        for (int x = fromX; x <= toX; x++) for (int y = fromY; y <= toY; y++) for (int z = fromZ; z <= toZ; z++) {
            double dx = outside(t.x, x), dy = outside(t.y, y), dz = outside(t.z, z);
            if (dx * dx + dy * dy + dz * dz >= t.level * t.level) continue;
            long section = SectionPos.asLong(x, y, z);
            if (now) CHANGED.add(section);
            LATER.put(section, ticks + SETTLE);
        }
    }

    private static int section(double at) {
        return Mth.floor(at) >> 4;
    }

    private static double outside(double at, int section) {
        return Math.max(0, Math.max(section * 16 - at, at - section * 16 - 16));
    }

    private static void tell() {
        try {
            Object manager = get.invoke(null, level);
            if (manager == null) return;
            Object blocks = blockEntities.invoke(manager), mobs = entities.invoke(manager);
            for (LongIterator i = CHANGED.iterator(); i.hasNext(); ) {
                long section = i.nextLong();
                lightUpdate.invoke(blocks, section);
                lightUpdate.invoke(mobs, section);
            }
        } catch (ReflectiveOperationException | LinkageError e) {
            get = null;
        }
    }
}
