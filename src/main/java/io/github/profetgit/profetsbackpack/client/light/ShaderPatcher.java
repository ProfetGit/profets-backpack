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

    /**
     * The line that lights a corner, what goes before and after it, how its coordinate counts light levels, and what the
     * shader needs besides. The line itself stays as it is: other mods (Decocraft) look for it after us and change only
     * the fragment shader when it is gone, which then fits no vertex shader.
     */
    private record Patch(String lit, String before, String after, String level, String extra) {}

    private static final Map<Identifier, Patch> PATCHES = Map.of(
        Identifier.withDefaultNamespace("core/terrain"), new Patch(
//? if >=26.4 {
            "vertexColor = vertexData.color * sample_lightmap(Sampler2, vertexData.UV2);",
            "vertexData.UV2 = pb_raise(pos, vertexData.UV2);\n", "", "vec2(16.0 / 255.0, 0.0)", ""),
//?} else {
/*            "vertexColor = Color * sample_lightmap(Sampler2, UV2);",
            "vec2 pb_uv = pb_raise(pos, vec2(UV2));\n#define UV2 pb_uv\n", "\n#undef UV2\n", "vec2(16.0, 0.0)", """
            #ifndef OIT_ALPHA_ONLY
            vec4 sample_lightmap(sampler2D lightMap, vec2 uv) {
                return texture(lightMap, clamp(uv / 256.0 + 0.5 / 16.0, vec2(0.5 / 16.0), vec2(15.5 / 16.0)));
            }
            #endif
            """),
*///?}
        Identifier.fromNamespaceAndPath("sodium", "blocks/block_layer_opaque"), new Patch(
            "v_Color = _vert_color * texture(u_LightTex, _vert_tex_light_coord);",
            "_vert_tex_light_coord = pb_raise(position, _vert_tex_light_coord);\n", "",
            "vec2(16.0 / 256.0, 8.0 / 256.0)", ""));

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
        if (!patching.missed && !patching.failed && pending != CompiledRenderPipeline.Pending.NULL) {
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
            if (!patching.missed && !patching.failed && pending != CompiledRenderPipeline.Pending.NULL) {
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

    /** This source did not compile. */
    public static void failed(ShaderSource source) {
        if (source instanceof Patching patching) patching.failed = true;
    }

    static String vertex(String text, Patch p) {
        if (!once(text, MAIN) || !once(text, p.lit)) return null;
        return text.replace(MAIN, """
            #define PB_LEVEL %s
            #include <profets_backpack:lantern_light.glsl>
            %s
            """.formatted(p.level, p.extra) + MAIN).replace(p.lit, p.before + p.lit + p.after);
    }

    private static boolean once(String text, String anchor) {
        int at = text.indexOf(anchor);
        return at >= 0 && text.indexOf(anchor, at + anchor.length()) < 0;
    }

    static final class Patching implements ShaderSource {
        private final ShaderSource source;
        boolean missed;
        /** Set by PipelineBuilderMixin: Iris wraps what a failed compile returns, so Pending.NULL never comes out. */
        volatile boolean failed;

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
