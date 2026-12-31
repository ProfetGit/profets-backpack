#ifndef PB_LANTERN_LIGHT_GLSL
#define PB_LANTERN_LIGHT_GLSL

// The light of worn lanterns, in the vertex stage of the terrain shaders: it raises the block light a corner already has,
// and the one lightmap lookup the shader does anyway turns that into brightness. The including shader defines PB_LEVEL
// (how its lightmap coordinate counts levels: scale, offset) and, for pb_lightmap, PB_SAMPLE (its lookup). Positions are
// relative to the camera. client/light/LightBuffers writes the block, client/light/LightMap the map.

#ifndef OIT_ALPHA_ONLY

const int PB_MAX_LANTERNS = 16;

layout(std140) uniform PbLanterns {
    ivec4 pbMeta;  // x = lanterns outside the map
    vec4 pbCamera; // the camera from the map's low corner, w = 1 while the map has light in it
    vec4 pbFade;   // x = how far the last map has faded into this one
    vec4 pbLantern[PB_MAX_LANTERNS]; // position, level
};

const ivec3 PB_MAP = ivec3(64, 40, 64);
uniform usamplerBuffer PbLanternMap; // per block 16 bits: the light that reaches it now and before, in sixteenths, 255 = solid

/** The open blocks around a corner of the mesh, averaged like smooth lighting. */
float pb_map(vec3 pos) {
    vec3 p = pos + pbCamera.xyz - 0.5;
    ivec3 base = ivec3(floor(p));
    if (any(lessThan(base, ivec3(0))) || any(greaterThanEqual(base, PB_MAP - 1))) return 0.0;
    vec3 f = p - vec3(base);
    float sum = 0.0, weight = 0.0;
    for (int n = 0; n < 8; n++) {
        ivec3 o = ivec3(n & 1, n >> 2, n >> 1 & 1), c = base + o;
        int i = (c.y * PB_MAP.z + c.z) * PB_MAP.x + c.x;
        uint v = texelFetch(PbLanternMap, i >> 1).x >> uint((i & 1) * 16);
        uint cur = v & 255u, prev = v >> 8 & 255u;
        if (cur == 255u) continue;
        vec3 side = mix(1.0 - f, f, vec3(o));
        float w = side.x * side.y * side.z + 1e-5;
        sum += w * mix(float(prev == 255u ? cur : prev), float(cur), pbFade.x) / 16.0;
        weight += w;
    }
    return weight > 0.0 ? sum / weight : 0.0;
}

/** The lightmap coordinate of a corner with the lanterns' light in it. */
vec2 pb_raise(vec3 pos, vec2 uv) {
    if (pbMeta.x == 0 && pbCamera.w <= 0.0) return uv;
    float level = pbCamera.w > 0.0 ? pb_map(pos) : 0.0;
    for (int n = 0; n < pbMeta.x; n++) level = max(level, pbLantern[n].w - max(distance(pos, pbLantern[n].xyz) - 0.25, 0.0));
    return vec2(max(uv.x, level * PB_LEVEL.x + PB_LEVEL.y), uv.y);
}

#ifdef PB_SAMPLE
vec4 pb_lightmap(vec3 pos, vec2 uv) {
    vec2 raised = pb_raise(pos, uv);
    return PB_SAMPLE(raised);
}
#endif

#endif
#endif
