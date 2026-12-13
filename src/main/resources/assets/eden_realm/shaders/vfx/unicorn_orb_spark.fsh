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
    vec2 p = effectUV * 2.0 - 1.0;
    float r = length(p);
    if (r > 1.0) discard;

    float boost = max(MaterialParameters.x, 1.0);
    float pulseSpeed = max(MaterialParameters.y, 1.0);
    float rainbowMix = clamp(MaterialParameters.z, 0.0, 1.0);
    float ringWeight = clamp(MaterialParameters.w, 0.0, 1.2);
    float seed = effectParticle.y * 6.2831853;

    // Soft glowing bokeh orb + subtle bokeh ring + starlight glint from Sampler0
    float core = exp(-r * r * 6.5);
    float bokehRing = exp(-pow((r - 0.62) * 11.0, 2.0)) * ringWeight;
    float star = texture(Sampler0, effectUV).r * 0.72;

    float pulse = 0.74 + 0.26 * sin(EffectClock.x * pulseSpeed * 4.5 + seed * 3.1);
    float mask = clamp((core * 0.92 + bokehRing * 0.68 + star) * smoothstep(1.0, 0.45, r) * pulse, 0.0, 1.45);
    if (mask < 0.015) discard;

    vec3 tint = effectColor.rgb;
    if (rainbowMix > 0.01) {
        tint = mix(tint, prismSpectrum(effectParticle.y + EffectClock.x * 0.42), rainbowMix);
    }

    vec3 col = mix(tint, vec3(1.0), clamp(core * 0.65, 0.0, 0.75));
    float alpha = clamp(mask * effectColor.a, 0.0, 1.0);
    fragColor = lfx_apply_material_fog(vec4(col * mask * boost, alpha));
}
