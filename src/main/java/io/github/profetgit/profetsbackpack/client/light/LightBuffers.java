package io.github.profetgit.profetsbackpack.client.light;

import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import com.mojang.renderpearl.api.pipeline.UniformType;
import java.nio.ByteBuffer;
import java.util.List;
import net.minecraft.client.renderer.MappableRingBuffer;
import net.minecraft.world.phys.Vec3;

/** What lantern_light.glsl reads: a small block and the map, written only while a lantern shines. From DynLights. */
public final class LightBuffers {
    private static final String LIGHTS = "PbLanterns", MAP = "PbLanternMap";
    public static final BindGroupLayout LAYOUT = BindGroupLayout.builder().withUniform(LIGHTS, UniformType.UNIFORM_BUFFER)
        .withUniform(MAP, UniformType.TEXEL_BUFFER, GpuFormat.R32_UINT).build();
    private static final int MOST = 16, SIZE = 48 + MOST * 16;

    private static MappableRingBuffer ring, mapRing;
    private static GpuBufferSlice lights, map; // kept so that binding them makes no new ones for every pass
    private static boolean lit;
    private static int mapSent;

    private LightBuffers() {}

    public static void upload(Vec3 camera) {
        uploadMap();
        List<LanternLight.Glow> glows = LanternLight.glows();
        boolean shines = !glows.isEmpty() || LightMap.shining();
        if (ring == null) ring = new MappableRingBuffer(() -> LIGHTS, GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_MAP_WRITE, SIZE);
        else if (!shines && !lit) return; // the last one written says the same
        else ring.rotate();
        lit = shines;
        GpuBuffer buffer = ring.currentBuffer();
        lights = buffer.slice();
        try (GpuBufferSlice.MappedView view = buffer.map(0, SIZE, false, true)) {
            ByteBuffer out = view.data();
            int at = out.position(), count = 0;
            for (int i = 0; i < glows.size() && count < MOST; i++) {
                LanternLight.Glow g = glows.get(i);
                if (g.shown <= 0f || LightMap.holds(g.x, g.y, g.z)) continue;
                int to = at + 48 + count++ * 16;
                out.putFloat(to, (float) (g.x - camera.x)).putFloat(to + 4, (float) (g.y - camera.y)).putFloat(to + 8, (float) (g.z - camera.z)).putFloat(to + 12, g.shown);
            }
            out.putInt(at, count).putInt(at + 4, 0).putInt(at + 8, 0).putInt(at + 12, 0);
            out.putFloat(at + 16, (float) (camera.x - LightMap.originX())).putFloat(at + 20, (float) (camera.y - LightMap.originY()))
                .putFloat(at + 24, (float) (camera.z - LightMap.originZ())).putFloat(at + 28, LightMap.shining() ? 1f : 0f);
            out.putFloat(at + 32, LightMap.blend()).putFloat(at + 36, 0f).putFloat(at + 40, 0f).putFloat(at + 44, 0f);
        }
    }

    private static void uploadMap() {
        if (mapRing == null) mapRing = new MappableRingBuffer(() -> MAP, GpuBuffer.USAGE_UNIFORM_TEXEL_BUFFER | GpuBuffer.USAGE_MAP_WRITE, LightMap.CELLS * 2);
        else if (!LightMap.shining() || LightMap.version() == mapSent) return;
        else mapRing.rotate();
        mapSent = LightMap.version();
        GpuBuffer buffer = mapRing.currentBuffer();
        map = buffer.slice();
        try (GpuBufferSlice.MappedView view = buffer.map(0, LightMap.CELLS * 2, false, true)) {
            ByteBuffer out = view.data();
            out.put(out.position(), LightMap.field());
        }
    }

    /** Passes that don't use them ignore them. */
    public static void bind(RenderPass pass) {
        if (lights != null) pass.setUniform(LIGHTS, lights);
        if (map != null) pass.setUniform(MAP, map); // null only before the first level frame, which has no terrain
    }
}
