#version 330
#moj_import <lumenfx:material_fog.glsl>
uniform sampler2D Sampler0;
layout(std140) uniform EffectFrame { vec4 EffectClock; vec4 MaterialParameters; };
in vec2 effectUV;
in vec2 effectUV1;
in vec4 effectColor;
in vec4 effectParticle;
in vec4 effectCustom;
out vec4 fragColor;

vec3 prismSpectrum(float phase) {
    return 0.62 + 0.38 * cos(6.2831853 * (phase + vec3(0.00, 0.33, 0.67)));
}

void main() {
    // Rich shaded motif sprite (sakura petals, feathers, leaves, snowflakes, ice shards, crescent moons)
    // Uses alpha blending so colors stay vibrant and crisp instead of blowing out to flat white.
    float emissive = max(MaterialParameters.x, 1.0);
    float shimmerSpeed = max(MaterialParameters.y, 0.5);
    float rainbowMix = clamp(MaterialParameters.z, 0.0, 1.0);
    float sheenAmount = clamp(MaterialParameters.w, 0.0, 1.0);

    vec4 tex = texture(Sampler0, effectUV);
    float alpha = tex.a * effectColor.a;
    if (alpha < 0.015) discard;

    float seed = effectParticle.y * 6.2831853;
    float shimmer = 0.88 + 0.12 * sin(EffectClock.x * shimmerSpeed * 4.5 + seed * 3.1 + effectUV.y * 3.0);

    vec3 tint = effectColor.rgb;
    if (rainbowMix > 0.01) {
        tint = mix(tint, prismSpectrum(effectParticle.y + EffectClock.x * 0.32 + effectUV.x * 0.35), rainbowMix);
    }

    // Subtle specular sheen across the motif surface so petals/feathers/crystals catch magical light
    float highlight = smoothstep(0.68, 0.98, max(tex.r, max(tex.g, tex.b))) * sheenAmount;
    vec3 col = tex.rgb * tint * emissive * shimmer + vec3(1.0) * highlight * 0.42;
    fragColor = lfx_apply_material_fog(vec4(col, clamp(alpha, 0.0, 1.0)));
}
