package io.github.profetgit.profetsbackpack.client.light;

import io.github.profetgit.profetsbackpack.client.ProfetsBackpackClient;
import io.github.profetgit.profetsbackpack.platform.Platform;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.List;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL31;

/**
 * {@link ShaderPatcher} and {@link LightBuffers} for the games that still speak plain OpenGL (before 26): the terrain shaders of the
 * game, Sodium and Embeddium get lantern_light.glsl as their text goes to the driver. A shader that looks different or doesn't
 * compile with it goes in untouched, and the server's light blocks do it instead.
 */
public final class OldLight {
    private static final String LIGHTS = "PbLanterns", MAP = "PbLanternMap", MAIN = "void main()";
    private static final int MOST = 16, SIZE = 48 + MOST * 16;

    private record Patch(boolean sodium, String lit, String patched, String sample) {}

    private static final List<Patch> PATCHES = List.of(
        // the game's own; what isn't terrain (falling blocks, pistons) has no offset and is lit block by block already
        new Patch(false, "vertexColor = Color * minecraft_sample_lightmap(Sampler2, UV2);",
            "vertexColor = Color * (ChunkOffset == vec3(0.0) ? minecraft_sample_lightmap(Sampler2, UV2) : pb_lightmap(pos, vec2(UV2) / 256.0));",
            "texture(Sampler2, clamp(uv, vec2(0.5 / 16.0), vec2(15.5 / 16.0)))"),
        // the same after Traveler's Lantern added its own light
        new Patch(false, "vertexColor = Color * minecraft_sample_lightmap(Sampler2, ivec2(max(UV2.x, int(tl_level(pos) * 16.0 + 0.5)), UV2.y));",
            "vertexColor = Color * (ChunkOffset == vec3(0.0) ? minecraft_sample_lightmap(Sampler2, ivec2(max(UV2.x, int(tl_level(pos) * 16.0 + 0.5)), UV2.y)) : pb_lightmap(pos, vec2(max(float(UV2.x), tl_level(pos) * 16.0), UV2.y) / 256.0));",
            "texture(Sampler2, clamp(uv, vec2(0.5 / 16.0), vec2(15.5 / 16.0)))"),
        new Patch(true, "v_Color = _vert_color * texture(u_LightTex, _vert_tex_light_coord);",
            "v_Color = _vert_color * pb_lightmap(position, _vert_tex_light_coord);", "texture(u_LightTex, uv)"),
        new Patch(true, "v_Color = _vert_color * _sample_lightmap(u_LightTex, _vert_tex_light_coord);",
            "v_Color = _vert_color * pb_lightmap(position, vec2(_vert_tex_light_coord) / 256.0);",
            "texture(u_LightTex, clamp(uv, vec2(0.5 / 16.0), vec2(15.5 / 16.0)))"));
    /** Entities look their light up in whole levels; between two levels this blends, on a level it is the same. */
    private static final String STEPPED = "texelFetch(Sampler2, UV2 / 16, 0)", SMOOTH = "texture(Sampler2, (vec2(UV2) + 8.0) / 256.0)";

    private static String include;
    /** It keeps a colour where the game has the light level, and draws it with shaders of its own: light blocks there, it colours those. */
    private static final boolean COLOURED = OldLight.class.getClassLoader().getResource("colorful_lighting.mixins.json") != null;
    private static boolean game, sodium, failed = COLOURED;
    private static int block, map, mapTexture, unit, binding;
    private static boolean lit;
    private static int mapSent = -1;
    private static ByteBuffer blockData, mapData;

    private OldLight() {}

    static boolean failed() {
        return failed;
    }

    /** Whether the shader that draws the terrain has the light in it. */
    static boolean works() {
        Platform p = Platform.get();
        return !failed && (p.isModLoaded("sodium") || p.isModLoaded("embeddium") || p.isModLoaded("rubidium") ? sodium : game);
    }

    /** The text of a shader on its way to the driver, with the light in it if it draws terrain. */
    public static String patch(String text) {
        if (COLOURED) return text;
        if (text.contains(STEPPED)) return text.replace(STEPPED, SMOOTH);
        for (Patch p : PATCHES) {
            if (!text.contains(p.lit)) continue;
            String out = once(text, MAIN) && once(text, p.lit) && room() ? add(text, p) : null;
            if (out != null && compiles(out)) return out;
            if (!failed) ProfetsBackpackClient.LOG.warn("Lantern light falls back to light blocks: the {} terrain shader can't take it", p.sodium ? "Sodium" : "game's");
            failed = true;
            return text;
        }
        return text;
    }

    private static String add(String text, Patch p) {
        return text.replace(MAIN, "\n#define PB_LEVEL vec2(16.0 / 256.0, 0.0)\n#define PB_SAMPLE(uv) " + p.sample + "\n" + include() + "\n\n" + MAIN).replace(p.lit, p.patched);
    }

    private static String include() {
        if (include == null) {
            try (InputStream in = OldLight.class.getResourceAsStream("/assets/profets_backpack/shaders/include/lantern_light.glsl")) {
                include = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            } catch (IOException e) {
                throw new IllegalStateException(e);
            }
        }
        return include;
    }

    private static boolean once(String text, String anchor) {
        int at = text.indexOf(anchor);
        return at >= 0 && text.indexOf(anchor, at + anchor.length()) < 0;
    }

    private static boolean room() {
        return GL11.glGetInteger(GL31.GL_MAX_TEXTURE_BUFFER_SIZE) >= LightMap.CELLS / 2;
    }

    private static boolean compiles(String text) {
        int shader = GL20.glCreateShader(GL20.GL_VERTEX_SHADER);
        GL20.glShaderSource(shader, text);
        GL20.glCompileShader(shader);
        boolean ok = GL20.glGetShaderi(shader, GL20.GL_COMPILE_STATUS) != 0;
        if (!ok) ProfetsBackpackClient.LOG.warn("Terrain shader with lantern light: {}", GL20.glGetShaderInfoLog(shader));
        GL20.glDeleteShader(shader);
        return ok;
    }

    /** A program was linked: one of ours learns where its light is kept. */
    public static void linked(int program, boolean bySodium) {
        int index = GL31.glGetUniformBlockIndex(program, LIGHTS);
        if (index == GL31.GL_INVALID_INDEX) return;
        prepare();
        GL31.glUniformBlockBinding(program, index, binding);
        int before = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM);
        GL20.glUseProgram(program);
        GL20.glUniform1i(GL20.glGetUniformLocation(program, MAP), unit);
        GL20.glUseProgram(before);
        if (bySodium) sodium = true;
        else game = true;
    }

    /** The last texture unit and the last block binding: nothing else in the game counts that far. */
    private static void prepare() {
        if (block != 0) return;
        unit = GL11.glGetInteger(GL20.GL_MAX_COMBINED_TEXTURE_IMAGE_UNITS) - 1;
        binding = GL11.glGetInteger(GL31.GL_MAX_UNIFORM_BUFFER_BINDINGS) - 1;
        blockData = BufferUtils.createByteBuffer(SIZE);
        mapData = BufferUtils.createByteBuffer(LightMap.CELLS * 2);
        block = GL15.glGenBuffers();
        map = GL15.glGenBuffers();
        mapTexture = GL11.glGenTextures();
        write(GL31.GL_UNIFORM_BUFFER, block, blockData);
        write(GL31.GL_TEXTURE_BUFFER, map, mapData);
        bind(true);
    }

    private static void write(int target, int buffer, ByteBuffer data) {
        int before = GL11.glGetInteger(target == GL31.GL_UNIFORM_BUFFER ? GL31.GL_UNIFORM_BUFFER_BINDING : GL31.GL_TEXTURE_BUFFER);
        GL15.glBindBuffer(target, buffer);
        GL15.glBufferData(target, data, GL15.GL_STREAM_DRAW);
        GL15.glBindBuffer(target, before);
    }

    private static void bind(boolean first) {
        int before = GL11.glGetInteger(GL31.GL_UNIFORM_BUFFER_BINDING);
        GL30.glBindBufferBase(GL31.GL_UNIFORM_BUFFER, binding, block);
        GL15.glBindBuffer(GL31.GL_UNIFORM_BUFFER, before);
        int active = GL11.glGetInteger(GL13.GL_ACTIVE_TEXTURE);
        GL13.glActiveTexture(GL13.GL_TEXTURE0 + unit);
        GL11.glBindTexture(GL31.GL_TEXTURE_BUFFER, mapTexture);
        if (first) GL31.glTexBuffer(GL31.GL_TEXTURE_BUFFER, GL30.GL_R32UI, map);
        GL13.glActiveTexture(active);
    }

    /** Writes this frame's lights before the terrain is drawn; nothing while no lantern shines. */
    public static void upload(Vec3 camera) {
        if (block == 0) return;
        List<LanternLight.Glow> glows = LanternLight.glows();
        boolean shines = !glows.isEmpty() || LightMap.shining();
        if (!shines && !lit) return; // the last one written says the same
        lit = shines;
        if (LightMap.shining() && LightMap.version() != mapSent) {
            mapSent = LightMap.version();
            mapData.clear();
            mapData.put(LightMap.field()).flip();
            write(GL31.GL_TEXTURE_BUFFER, map, mapData);
        }
        ByteBuffer out = blockData;
        int count = 0;
        for (int i = 0; i < glows.size() && count < MOST; i++) {
            LanternLight.Glow g = glows.get(i);
            if (g.shown <= 0f || LightMap.holds(g.x, g.y, g.z)) continue;
            int to = 48 + count++ * 16;
            out.putFloat(to, (float) (g.x - camera.x)).putFloat(to + 4, (float) (g.y - camera.y)).putFloat(to + 8, (float) (g.z - camera.z)).putFloat(to + 12, g.shown);
        }
        out.putInt(0, count);
        out.putFloat(16, (float) (camera.x - LightMap.originX())).putFloat(20, (float) (camera.y - LightMap.originY()))
            .putFloat(24, (float) (camera.z - LightMap.originZ())).putFloat(28, LightMap.shining() ? 1f : 0f);
        out.putFloat(32, LightMap.blend());
        write(GL31.GL_UNIFORM_BUFFER, block, out);
        bind(false);
    }
}
