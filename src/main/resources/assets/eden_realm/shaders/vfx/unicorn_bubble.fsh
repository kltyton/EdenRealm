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

vec3 iridescence(float phase) {
    return 0.56 + 0.44 * cos(6.2831853 * (phase + vec3(0.00, 0.33, 0.67)));
}

void main() {
    // Iridescent soap/prism bubble with thin-film rainbow rim and crisp specular crescent
    float boost = max(MaterialParameters.x, 1.0);
    float speed = max(MaterialParameters.y, 0.8);
    float seed = effectParticle.y;

    vec4 tex = texture(Sampler0, effectUV);
    float alpha = tex.a * effectColor.a;
    if (alpha < 0.015) discard;

    vec2 p = effectUV * 2.0 - 1.0;
    float r = length(p);
    float ang = atan(p.y, p.x);

    vec3 film = iridescence(r * 1.45 + ang * 0.16 + EffectClock.x * speed * 0.45 + seed * 2.0);
    float spec = smoothstep(0.75, 0.98, tex.r);
    vec3 col = mix(film * (0.85 + 0.35 * effectColor.rgb), vec3(1.0), spec * 0.85) * boost;
    fragColor = lfx_apply_material_fog(vec4(col, clamp(alpha, 0.0, 1.0)));
}
