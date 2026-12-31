package io.github.profetgit.profetsbackpack.client.light;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.blaze3d.pipeline.ShaderSource;
import com.mojang.renderpearl.api.pipeline.ShaderType;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

/** The anchors against the real 26.4 terrain shaders: a Minecraft update that moves one fails here, not in the game. */
class ShaderPatcherTest {
    private static final Identifier TERRAIN = Identifier.withDefaultNamespace("core/terrain");

    private static String vanilla(String file) throws IOException {
        try (InputStream in = ShaderPatcherTest.class.getResourceAsStream("/assets/minecraft/shaders/core/" + file)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static ShaderPatcher.Patching patching(String text) {
        return new ShaderPatcher.Patching(new ShaderSource() {
            @Override public String getShader(Identifier id, ShaderType type) { return text; }
            @Override public CachedIncludeSource getInclude(Identifier id) { return null; }
            @Override public void close() {}
        });
    }

    @Test
    void patchesVanillaTerrain() throws IOException {
        var vertex = patching(vanilla("terrain.vsh"));
        String lit = "vertexColor = vertexData.color * sample_lightmap(Sampler2, vertexData.UV2);";
        // the game's own line stays, right after ours: Decocraft looks for it
        assertTrue(vertex.getShader(TERRAIN, ShaderType.VERTEX).contains("vertexData.UV2 = pb_raise(pos, vertexData.UV2);\n" + lit));
        assertFalse(vertex.missed);
        String untouched = vanilla("terrain.fsh");
        assertEquals(untouched, patching(untouched).getShader(TERRAIN, ShaderType.FRAGMENT));
    }

    @Test
    void leavesAnUnknownShaderAlone() {
        String other = "void main() { fragColor = vec4(1.0); }";
        var p = patching(other);
        assertEquals(other, p.getShader(TERRAIN, ShaderType.VERTEX));
        assertTrue(p.missed);
    }
}
