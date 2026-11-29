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
    return 0.58 + 0.42 * cos(6.2831853 * (phase + vec3(0.00, 0.33, 0.67)));
}

void main() {
    float boost = max(MaterialParameters.x, 1.0);
    float twinkleSpeed = max(MaterialParameters.y, 1.0);
    float rainbowMix = clamp(MaterialParameters.z, 0.0, 1.0);
    float preserveChroma = clamp(MaterialParameters.w, 0.0, 1.0);

    vec4 tex = texture(Sampler0, effectUV);
    float luma = max(tex.r, max(tex.g, tex.b));
    if (luma < 0.015) discard;

    float seed = effectParticle.y * 6.2831853;
    float twinkle = 0.68 + 0.32 * sin(EffectClock.x * twinkleSpeed * 5.2 + seed * 3.7);
    float intensity = luma * twinkle;

    vec3 tint = effectColor.rgb;
    if (rainbowMix > 0.01) {
        tint = mix(tint, prismSpectrum(effectParticle.y + EffectClock.x * 0.35 + effectParticle.x * 0.6), rainbowMix);
    }

    // Preserve chromatic dispersion inside t_fx_jmm006 while tinting white rays cleanly
    vec3 chromaTex = mix(vec3(luma), tex.rgb, preserveChroma);
    vec3 col = mix(chromaTex * tint, vec3(1.0) * luma, clamp(pow(luma, 2.4) * 0.58, 0.0, 0.65));
    float alpha = clamp(intensity * effectColor.a, 0.0, 1.0);
    fragColor = lfx_apply_material_fog(vec4(col * boost * twinkle, alpha));
}
