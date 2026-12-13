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
    return 0.56 + 0.44 * cos(6.2831853 * (phase + vec3(0.00, 0.33, 0.67)));
}

void main() {
    float boost = max(MaterialParameters.x, 1.0);
    float speed = max(MaterialParameters.y, 0.5);
    float rainbowMix = clamp(MaterialParameters.z, 0.0, 1.0);
    float warpAmt = max(MaterialParameters.w, 0.08);
    float t = EffectClock.x * speed;

    // Sample flowing distortion noise & veil textures (UE5-style multi-layer aurora ribbon)
    vec2 flowUv = vec2(fract(effectUV.x * 1.65 - t * 0.85), effectUV.y);
    vec2 energyUv = vec2(fract(effectUV.x * 2.15 - t * 1.25), effectUV.y);
    vec2 mistUv = vec2(fract(effectUV.x * 1.15 - t * 0.52), effectUV.y);

    vec4 mistSample = texture(Sampler2, mistUv);
    vec2 distortedUv = vec2(fract(flowUv.x + (mistSample.r - 0.5) * warpAmt), clamp(flowUv.y + (mistSample.a - 0.5) * warpAmt * 0.75, 0.02, 0.98));

    vec4 silk = texture(Sampler0, distortedUv);
    vec4 braided = texture(Sampler1, energyUv);

    float silkMask = max(silk.a, silk.r * 0.85);
    float energyStrand = pow(clamp(braided.r, 0.0, 1.0), 1.35);
    float softVeil = max(mistSample.a, mistSample.r * 0.6) * 0.55;

    // Smooth head/tail & lateral feathering without hard cuts
    float edgeFade = smoothstep(0.0, 0.16, effectUV.y) * smoothstep(1.0, 0.84, effectUV.y);
    float headFade = smoothstep(0.0, 0.07, effectUV.x);
    float tailFade = smoothstep(1.0, 0.14, effectUV.x);
    float shimmer = 0.84 + 0.16 * sin(effectUV.x * 18.0 - t * 6.5 + effectUV.y * 5.0);

    float density = clamp((silkMask * 0.95 + energyStrand * 0.95 + softVeil * 0.45) * edgeFade * headFade * tailFade * shimmer, 0.0, 1.6);
    if (density < 0.015) discard;

    vec3 baseCol = effectColor.rgb;
    if (rainbowMix > 0.01) {
        vec3 spectrum = prismSpectrum(effectUV.x * 1.45 - t * 0.48 + (effectUV.y - 0.5) * 0.35 + energyStrand * 0.18);
        baseCol = mix(baseCol, spectrum, rainbowMix);
    }

    // Incandescent core along the braided aurora ridge
    float ridgeHighlight = clamp(energyStrand * silkMask * 1.15, 0.0, 0.78);
    vec3 col = mix(baseCol, vec3(1.0), ridgeHighlight * 0.62);
    float alpha = clamp(density * effectColor.a, 0.0, 1.0);
    fragColor = lfx_apply_material_fog(vec4(col * density * boost, alpha));
}
