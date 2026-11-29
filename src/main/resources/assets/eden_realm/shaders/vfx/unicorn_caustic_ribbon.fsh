#version 330
#moj_import <lumenfx:material_fog.glsl>
uniform sampler2D Sampler0;
uniform sampler2D Sampler1;
uniform sampler2D Sampler2;
layout(std140) uniform EffectFrame { vec4 EffectClock; vec4 MaterialParameters; };
in vec2 effectUV;
in vec2 effectUV1;
in vec4 effectColor;
in vec4 effectParticle;
in vec4 effectCustom;
out vec4 fragColor;

vec3 prismSpectrum(float phase) {
    return 0.56 + 0.44 * cos(6.2831853 * (phase + vec3(0.16, 0.49, 0.83)));
}

void main() {
    float boost = max(MaterialParameters.x, 1.0);
    float speed = max(MaterialParameters.y, 0.5);
    float rainbowMix = clamp(MaterialParameters.z, 0.0, 1.0);
    float coreWeight = clamp(MaterialParameters.w, 0.0, 1.5);
    float t = EffectClock.x * speed;

    vec2 uvCaustic = vec2(fract(effectUV.x * 1.9 - t * 1.15), effectUV.y);
    vec2 uvCore = vec2(fract(effectUV.x * 1.35 - t * 1.45), effectUV.y);
    vec2 uvVeil = vec2(fract(effectUV.x * 1.25 - t * 0.68), 1.0 - effectUV.y);

    vec4 caustic = texture(Sampler0, uvCaustic);
    vec4 coreBand = texture(Sampler1, uvCore);
    vec4 veil = texture(Sampler2, uvVeil);

    float causticMask = max(caustic.a, caustic.r) * (0.65 + 0.75 * caustic.r);
    float coreLine = pow(clamp(coreBand.r, 0.0, 1.0), 1.5) * coreWeight;
    float veilRipple = max(veil.a, veil.r * 0.75) * 0.68;

    float edgeFade = smoothstep(0.0, 0.14, effectUV.y) * smoothstep(1.0, 0.86, effectUV.y);
    float headFade = smoothstep(0.0, 0.06, effectUV.x);
    float tailFade = smoothstep(1.0, 0.12, effectUV.x);

    float intensity = clamp((causticMask * 0.82 + coreLine * 0.95 + veilRipple * 0.60) * edgeFade * headFade * tailFade, 0.0, 1.65);
    if (intensity < 0.015) discard;

    vec3 baseCol = effectColor.rgb;
    if (rainbowMix > 0.01) {
        vec3 spectrum = prismSpectrum(effectUV.x * 1.75 - t * 0.62 + veilRipple * 0.25);
        baseCol = mix(baseCol, spectrum, rainbowMix);
    }

    float hot = clamp(coreLine * 0.75 + pow(caustic.r, 2.2) * 0.45, 0.0, 0.85);
    vec3 col = mix(baseCol, vec3(1.0), hot * 0.68);
    float alpha = clamp(intensity * effectColor.a, 0.0, 1.0);
    fragColor = lfx_apply_material_fog(vec4(col * intensity * boost, alpha));
}
