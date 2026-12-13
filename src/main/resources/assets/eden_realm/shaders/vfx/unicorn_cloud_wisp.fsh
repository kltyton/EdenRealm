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

void main() {
    // Soft atmospheric cloud wisp (sunset clouds, frosty mist, dawn haze, cosmic nebula)
    float boost = max(MaterialParameters.x, 0.8);
    float driftSpeed = max(MaterialParameters.y, 0.3);
    float rimWarmth = clamp(MaterialParameters.z, 0.0, 1.0);
    float softness = max(MaterialParameters.w, 0.6);

    float seed = effectParticle.y * 6.2831853;
    float t = EffectClock.x * driftSpeed;

    // Gentle internal cloud billowing via slight dual-sample warp
    vec2 centered = effectUV - 0.5;
    float radial = smoothstep(0.50, 0.16, length(centered));
    vec2 uvA = effectUV + vec2(sin(t + seed), cos(t * 0.8 + seed)) * 0.035;
    vec2 uvB = 1.0 - effectUV + vec2(cos(t * 0.7 - seed), sin(t * 0.9 + seed)) * 0.035;

    vec4 cA = texture(Sampler0, clamp(uvA, 0.01, 0.99));
    vec4 cB = texture(Sampler0, clamp(uvB, 0.01, 0.99));
    float density = pow(clamp((cA.a * 0.68 + cB.a * 0.48) * radial, 0.0, 1.0), softness);
    float alpha = density * effectColor.a;
    if (alpha < 0.012) discard;

    // Lit cloud rim vs deeper core creates authentic sunset/nebula depth
    float rim = smoothstep(0.12, 0.62, density) * (1.0 - smoothstep(0.55, 0.95, density));
    vec3 coreCol = effectColor.rgb * (0.72 + 0.32 * cA.r);
    vec3 rimCol = mix(effectColor.rgb * 1.35 + vec3(0.18), vec3(1.0, 0.84, 0.62), rimWarmth);
    vec3 col = mix(coreCol, rimCol, clamp(rim * 0.85, 0.0, 0.85)) * boost;
    fragColor = lfx_apply_material_fog(vec4(col, clamp(alpha, 0.0, 1.0)));
}
