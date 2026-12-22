package io.github.profetgit.profetsbackpack.client.light;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.ShaderSource;
import com.mojang.renderpearl.api.pipeline.CompiledRenderPipeline;
import com.mojang.renderpearl.api.pipeline.ShaderType;
import io.github.profetgit.profetsbackpack.client.ProfetsBackpackClient;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import net.minecraft.resources.Identifier;

/**
 * Adds the lantern light to the terrain shaders while they compile. 26.4 turns every shader's GLSL into SPIR-V before
 * either backend sees it, so one text patch serves Vulkan and OpenGL. A shader whose anchors are missing (a resource
 * pack, a newer Sodium) or that stops compiling with the patch is compiled untouched: light blocks instead, no crash. From DynLights.
 */
public final class ShaderPatcher {
    private static final String MAIN = "void main()";

    /** What a vertex shader does to light a corner, the same with our light in it, and how it counts and looks up light. */
    private record Patch(String lit, String patched, String level, String sample) {}

    private static final Map<Identifier, Patch> PATCHES = Map.of(
        Identifier.withDefaultNamespace("core/terrain"), new Patch(
//? if >=26.4 {
            "vertexColor = vertexData.color * sample_lightmap(Sampler2, vertexData.UV2);",
            "vertexColor = vertexData.color * pb_lightmap(pos, vertexData.UV2);",
            "vec2(16.0 / 255.0, 0.0)", "sample_lightmap(Sampler2, uv)"),
//?} else {
/*            "vertexColor = Color * sample_lightmap(Sampler2, UV2);",
            "vertexColor = Color * pb_lightmap(pos, vec2(UV2) / 256.0 + vec2(0.5 / 16.0));",
            "vec2(16.0 / 256.0, 0.5 / 16.0)", "texture(Sampler2, clamp(uv, vec2(0.5 / 16.0), vec2(15.5 / 16.0)))"),
*///?}
        Identifier.fromNamespaceAndPath("sodium", "blocks/block_layer_opaque"), new Patch(
            "v_Color = _vert_color * texture(u_LightTex, _vert_tex_light_coord);",
            "v_Color = _vert_color * pb_lightmap(position, _vert_tex_light_coord);",
            "vec2(16.0 / 256.0, 8.0 / 256.0)", "texture(u_LightTex, uv)"));

    /** Shaders compiled with the light in, and the ones given up on. Filled from the compile threads. */
    public static final Set<String> PATCHED = ConcurrentHashMap.newKeySet();
    public static final Set<String> SKIPPED = ConcurrentHashMap.newKeySet();

    private ShaderPatcher() {}

    static boolean failed() {
        return !SKIPPED.isEmpty();
    }

    /** Whether the shader that draws the terrain has the light in it. */
    static boolean works(boolean sodium) {
        return SKIPPED.isEmpty() && PATCHED.contains(sodium ? "sodium:blocks/block_layer_opaque" : "minecraft:core/terrain");
    }

    public static boolean wants(Identifier fragmentShader) {
        return fragmentShader != null && PATCHES.containsKey(fragmentShader);
    }

//? if >=26.4 {
    public static CompiledRenderPipeline.Pending compile(RenderPipeline pipeline, ShaderSource source,
                                                         Function<ShaderSource, CompiledRenderPipeline.Pending> compiler) {
        Identifier shader = pipeline.getShaders().get(ShaderType.FRAGMENT);
        if (!wants(shader) || SKIPPED.contains(shader.toString())) return compiler.apply(source);
        Patching patching = new Patching(source);
        CompiledRenderPipeline.Pending pending = compiler.apply(patching);
        if (!patching.missed && pending != CompiledRenderPipeline.Pending.NULL) {
            PATCHED.add(shader.toString());
            return pending;
        }
        SKIPPED.add(shader.toString());
        ProfetsBackpackClient.LOG.warn("Lantern light falls back to light blocks: {} {}", shader,
            patching.missed ? "doesn't look like the shader this version knows" : "did not compile with the light added");
        return compiler.apply(source);
    }
//?} else {
/*    public static java.util.concurrent.CompletableFuture<CompiledRenderPipeline.Pending> compile(RenderPipeline pipeline, ShaderSource source,
            Function<ShaderSource, java.util.concurrent.CompletableFuture<CompiledRenderPipeline.Pending>> compiler) {
        Identifier shader = pipeline.getShaders().get(ShaderType.FRAGMENT);
        if (!wants(shader) || SKIPPED.contains(shader.toString())) return compiler.apply(source);
        Patching patching = new Patching(source);
        return compiler.apply(patching).thenCompose(pending -> {
            if (!patching.missed && pending != CompiledRenderPipeline.Pending.NULL) {
                PATCHED.add(shader.toString());
                return java.util.concurrent.CompletableFuture.completedFuture(pending);
            }
            SKIPPED.add(shader.toString());
            ProfetsBackpackClient.LOG.warn("Lantern light falls back to light blocks: {} {}", shader,
                patching.missed ? "doesn't look like the shader this version knows" : "did not compile with the light added");
            return compiler.apply(source);
        });
    }
*///?}

    static String vertex(String text, Patch p) {
        if (!once(text, MAIN) || !once(text, p.lit)) return null;
        return text.replace(MAIN, """
            #define PB_LEVEL %s
            #define PB_SAMPLE(uv) %s
            #include <profets_backpack:lantern_light.glsl>

            """.formatted(p.level, p.sample) + MAIN).replace(p.lit, p.patched);
    }

    private static boolean once(String text, String anchor) {
        int at = text.indexOf(anchor);
        return at >= 0 && text.indexOf(anchor, at + anchor.length()) < 0;
    }

    static final class Patching implements ShaderSource {
        private final ShaderSource source;
        boolean missed;

        Patching(ShaderSource source) {
            this.source = source;
        }

        @Override
        public String getShader(Identifier id, ShaderType type) {
            String text = source.getShader(id, type);
            Patch patch = text == null ? null : PATCHES.get(id);
            if (patch == null) return text;
            String out = type == ShaderType.VERTEX ? vertex(text, patch) : text;
            if (out == null) missed = true;
            return out == null ? text : out;
        }

        @Override
        public CachedIncludeSource getInclude(Identifier id) {
            return source.getInclude(id);
        }

        @Override
        public void close() {} // the wrapped source belongs to the caller
    }
}
