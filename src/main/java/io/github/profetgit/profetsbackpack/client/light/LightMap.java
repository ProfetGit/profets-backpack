package io.github.profetgit.profetsbackpack.client.light;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.Vec3;

/**
 * Lantern light where walls stop it: one map of the blocks around you, each holding the brightest light that can reach
 * it through open space. Worked out on a thread of its own up to 20 times a second and faded over from the last answer,
 * so nothing pops. Lanterns outside the map shine without walls. From DynLights' engine/LightMap.
 */
public final class LightMap {
    public static final int W = 64, H = 40, CELLS = W * H * W;
    private static final int SOLID = 255, TOP = 240, MOST = 64;
    private static final float FADE_SECONDS = 0.07f;
    private static final long LEAST_NANOS = 50_000_000L, READ_NANOS = 1_000_000_000L;

    /** Per cell two bytes: the light now and the one it fades from, in sixteenths of a level; 255 = solid. */
    private static byte[] field = new byte[CELLS * 2], next = new byte[CELLS * 2];
    private static int originX, originY, originZ, version;
    private static long since;
    private static boolean on, ready, empty = true, changed;

    private static final ExecutorService WORKER = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "Backpack lantern light");
        t.setDaemon(true);
        return t;
    });
    private static final Runnable WORK = LightMap::solve;
    private static final boolean[] solid = new boolean[CELLS];
    private static final short[] value = new short[CELLS];
    private static final int[][] buckets = new int[TOP + 1][256];
    private static final int[] filled = new int[TOP + 1];
    private static final double[] lx = new double[MOST], ly = new double[MOST], lz = new double[MOST];
    private static final float[] ll = new float[MOST];
    private static int lights;
    private static boolean busy;
    private static volatile boolean done;
    private static int jobX, jobY, jobZ;
    private static long jobAt, readAt;
    private static ClientLevel jobLevel;

    private LightMap() {}

    /** A full block: no light inside. */
    static boolean full(BlockState state) {
//? if >=26.1 {
        return state.isSolidRender();
//?} else {
/*        return state.isSolidRender(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
*///?}
    }

    private static boolean blocks(BlockState state) {
//? if >=26.1 {
        return !state.isAir() && (full(state) || state.getLightDampening() >= 15);
//?} else {
/*        return !state.isAir() && (full(state) || state.getLightBlock(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, BlockPos.ZERO) >= 15);
*///?}
    }

    public static void changed(BlockPos pos, BlockState before, BlockState after) {
        if (!on || blocks(before) == blocks(after)) return;
        int x = pos.getX() - jobX, y = pos.getY() - jobY, z = pos.getZ() - jobZ;
        if (x >= 0 && y >= 0 && z >= 0 && x < W && y < H && z < W) {
            changed = true;
            KeptLight.stale();
        }
    }

    static void place(Minecraft mc, List<LanternLight.Glow> glows) {
        on = mc.level != null;
        if ((!on || mc.level != jobLevel) && ready) {
            ready = false;
            empty = true;
        }
        if (!on) return;
        if (glows.isEmpty() && empty && !busy) return;
        long now = System.nanoTime();
        if (busy && done) {
            take(now);
            busy = false;
        }
        if (busy) return;
        boolean dug = changed && ready;
        if (!dug && now - jobAt < LEAST_NANOS) return;
        Vec3 camera = mc.player == null ? mc.gameRenderer.mainCamera().position() : mc.player.position();
        int x = (Mth.floor(camera.x) >> 3) * 8 - 28, y = (Mth.floor(camera.y) >> 3) * 8 - 16, z = (Mth.floor(camera.z) >> 3) * 8 - 28;
        lights = 0;
        for (int i = 0; i < glows.size() && lights < MOST; i++) {
            LanternLight.Glow g = glows.get(i);
            if (g.shown <= 0f || !inside(g.x - x, g.y - y, g.z - z)) continue;
            lx[lights] = g.x - x;
            ly[lights] = g.y - y;
            lz[lights] = g.z - z;
            ll[lights++] = g.shown;
        }
        jobAt = now;
        if (lights == 0 && empty) return;
        boolean moved = !ready || mc.level != jobLevel || x != jobX || y != jobY || z != jobZ;
        jobX = x;
        jobY = y;
        jobZ = z;
        jobLevel = mc.level;
        if (moved || changed || now - readAt > READ_NANOS) {
            changed = false;
            readAt = now;
            read(mc.level);
        }
        busy = true;
        done = false;
        if (dug) {
            solve();
            take(now - 1_000_000_000L);
            busy = false;
        } else WORKER.execute(WORK);
    }

    private static boolean inside(double x, double y, double z) {
        return x >= 1 && y >= 1 && z >= 1 && x < W - 1 && y < H - 1 && z < W - 1;
    }

    private static void read(ClientLevel world) {
        Arrays.fill(solid, false);
        for (int z = 0; z < W; z++) {
            for (int x = 0; x < W; x++) {
                LevelChunk chunk = world.getChunk(jobX + x >> 4, jobZ + z >> 4);
                for (int y = 0; y < H; y++) {
                    int section = world.getSectionIndex(jobY + y);
                    if (section < 0 || section >= chunk.getSections().length) continue;
                    LevelChunkSection blocks = chunk.getSection(section);
                    if (blocks.hasOnlyAir()) {
                        y += 15 - (jobY + y & 15);
                        continue;
                    }
                    if (blocks(blocks.getBlockState(jobX + x & 15, jobY + y & 15, jobZ + z & 15))) solid[index(x, y, z)] = true;
                }
            }
        }
    }

    private static void solve() {
        try {
            Arrays.fill(value, (short) 0);
            Arrays.fill(filled, 0);
            for (int n = 0; n < lights; n++) {
                int cx = (int) lx[n], cy = (int) ly[n], cz = (int) lz[n], from = index(cx, cy, cz);
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        for (int dx = -1; dx <= 1; dx++) {
                            int x = cx + dx, y = cy + dy, z = cz + dz;
                            if (x < 0 || y < 0 || z < 0 || x >= W || y >= H || z >= W || !passable(from, dx, dy, dz)) continue;
                            double ax = x + 0.5 - lx[n], ay = y + 0.5 - ly[n], az = z + 0.5 - lz[n];
                            double far = Math.max(0, Math.sqrt(ax * ax + ay * ay + az * az) - 0.25);
                            offer(index(x, y, z), Math.min(TOP, (int) Math.round((ll[n] - far) * 16)));
                        }
                    }
                }
            }
            int side = 16, edge = 23, corner = 28;
            for (int v = TOP; v > side; v--) {
                for (int k = 0; k < filled[v]; k++) {
                    int c = buckets[v][k];
                    if (value[c] != v) continue;
                    int x = c % W, z = c / W % W, y = c / (W * W);
                    for (int dy = -1; dy <= 1; dy++) {
                        if (y + dy < 0 || y + dy >= H) continue;
                        for (int dz = -1; dz <= 1; dz++) {
                            if (z + dz < 0 || z + dz >= W) continue;
                            for (int dx = -1; dx <= 1; dx++) {
                                int axes = dx * dx + dy * dy + dz * dz;
                                if (axes == 0 || x + dx < 0 || x + dx >= W) continue;
                                int to = index(x + dx, y + dy, z + dz), left = v - (axes == 1 ? side : axes == 2 ? edge : corner);
                                if (left <= value[to] || !passable(c, dx, dy, dz)) continue;
                                offer(to, left);
                            }
                        }
                    }
                }
            }
            merge();
        } finally {
            done = true;
        }
    }

    private static boolean passable(int from, int dx, int dy, int dz) {
        int sx = dx, sy = dy * W * W, sz = dz * W;
        if (solid[from + sx + sy + sz]) return false;
        if (dx != 0 && (solid[from + sx] || solid[from + sy + sz])) return dy == 0 && dz == 0;
        if (dy != 0 && (solid[from + sy] || solid[from + sx + sz])) return dx == 0 && dz == 0;
        if (dz != 0 && (solid[from + sz] || solid[from + sx + sy])) return dx == 0 && dy == 0;
        return true;
    }

    private static void offer(int cell, int v) {
        if (v <= value[cell]) return;
        value[cell] = (short) v;
        if (filled[v] == buckets[v].length) buckets[v] = Arrays.copyOf(buckets[v], filled[v] * 2);
        buckets[v][filled[v]++] = cell;
    }

    private static int index(int x, int y, int z) {
        return (y * W + z) * W + x;
    }

    private static void merge() {
        float t = fade(System.nanoTime());
        int sx = jobX - originX, sy = jobY - originY, sz = jobZ - originZ;
        byte[] old = ready ? field : null, out = next;
        int i = 0;
        for (int y = 0; y < H; y++) {
            for (int z = 0; z < W; z++) {
                for (int x = 0; x < W; x++, i++) {
                    int cur = solid[i] ? SOLID : value[i], prev = 0;
                    int ox = x + sx, oy = y + sy, oz = z + sz;
                    if (old != null && ox >= 0 && oy >= 0 && oz >= 0 && ox < W && oy < H && oz < W) {
                        int o = index(ox, oy, oz) * 2, b = old[o] & 255, a = old[o + 1] & 255;
                        if (b != SOLID) prev = a == SOLID ? b : Math.round(a + (b - a) * t);
                    }
                    out[i * 2] = (byte) cur;
                    out[i * 2 + 1] = (byte) prev;
                }
            }
        }
    }

    private static void take(long now) {
        byte[] shown = field;
        field = next;
        next = shown;
        originX = jobX;
        originY = jobY;
        originZ = jobZ;
        since = now;
        ready = true;
        empty = lights == 0;
        version++;
    }

    private static float fade(long now) {
        return Math.min(1f, (now - since) / (FADE_SECONDS * 1e9f));
    }

    /** Whether a light at this place is in the map and so not in the shader's list. */
    static boolean holds(double x, double y, double z) {
        return ready && inside(x - originX, y - originY, z - originZ);
    }

    /** Block light levels from the map at a place; the same sum as pb_map in lantern_light.glsl. */
    public static float at(double px, double py, double pz) {
        if (!ready) return 0f;
        double x = px - originX - 0.5, y = py - originY - 0.5, z = pz - originZ - 0.5;
        int bx = Mth.floor(x), by = Mth.floor(y), bz = Mth.floor(z);
        if (bx < 0 || by < 0 || bz < 0 || bx >= W - 1 || by >= H - 1 || bz >= W - 1) return 0f;
        float fx = (float) (x - bx), fy = (float) (y - by), fz = (float) (z - bz), t = fade(System.nanoTime()), sum = 0f, weight = 0f;
        for (int n = 0; n < 8; n++) {
            int v = index(bx + (n & 1), by + (n >> 2), bz + (n >> 1 & 1)) * 2, cur = field[v] & 255, prev = field[v + 1] & 255;
            if (cur == SOLID) continue;
            float w = ((n & 1) == 0 ? 1 - fx : fx) * (n < 4 ? 1 - fy : fy) * ((n & 2) == 0 ? 1 - fz : fz) + 1e-5f;
            sum += w * ((prev == SOLID ? cur : prev) * (1 - t) + cur * t) / 16f;
            weight += w;
        }
        return weight > 0f ? sum / weight : 0f;
    }

    /** The same for a block's own place. Where the map has a full block, the brightest beside it: a copy of a block shows a side there. */
    static float at(BlockPos pos) {
        int x = pos.getX() - originX, y = pos.getY() - originY, z = pos.getZ() - originZ;
        if (!ready || !inside(x, y, z)) return 0f;
        float t = fade(System.nanoTime()), here = cell(x, y, z, t);
        return here >= 0f ? here : Math.max(0f, Math.max(Math.max(cell(x + 1, y, z, t), cell(x - 1, y, z, t)),
            Math.max(Math.max(cell(x, y + 1, z, t), cell(x, y - 1, z, t)), Math.max(cell(x, y, z + 1, t), cell(x, y, z - 1, t)))));
    }

    /** Below zero: a full block. */
    private static float cell(int x, int y, int z, float t) {
        int v = index(x, y, z) * 2, cur = field[v] & 255, prev = field[v + 1] & 255;
        return cur == SOLID ? -1f : ((prev == SOLID ? cur : prev) * (1 - t) + cur * t) / 16f;
    }

    /** Whether the shader has anything to read. */
    public static boolean shining() {
        return ready && !(empty && fade(System.nanoTime()) >= 1f);
    }

    public static float blend() {
        return fade(System.nanoTime());
    }

    public static int version() {
        return version;
    }

    public static byte[] field() {
        return field;
    }

    public static int originX() {
        return originX;
    }

    public static int originY() {
        return originY;
    }

    public static int originZ() {
        return originZ;
    }
}
