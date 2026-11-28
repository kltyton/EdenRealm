#version 330
#moj_import <lumenfx:material_fog.glsl>
uniform sampler2D Sampler0;
float lfx_positive_pow(float b, float e) { return b <= 2.980233e-8 ? 0.0 : pow(b, e); }
vec2 lfx_positive_pow(vec2 b, vec2 e) { return vec2(lfx_positive_pow(b.x, e.x), lfx_positive_pow(b.y, e.y)); }
vec3 lfx_positive_pow(vec3 b, vec3 e) { return vec3(lfx_positive_pow(b.x, e.x), lfx_positive_pow(b.y, e.y), lfx_positive_pow(b.z, e.z)); }
vec4 lfx_positive_pow(vec4 b, vec4 e) { return vec4(lfx_positive_pow(b.x, e.x), lfx_positive_pow(b.y, e.y), lfx_positive_pow(b.z, e.z), lfx_positive_pow(b.w, e.w)); }
vec4 lfx_sample_Sampler0(vec2 uv) { return texture(Sampler0, uv); }
layout(std140) uniform EffectFrame { vec4 EffectClock; vec4 MaterialParameters; };
in vec2 effectUV; in vec2 effectUV1; in vec4 effectColor; in vec4 effectParticle; in vec4 effectCustom;
in vec2 effectNextUV;
out vec4 fragColor;
float lfx_fmod(float x, float y) { return x - y * trunc(x / y); }
float lfx_smoothstep(float a, float b, float x) { float t = clamp((x-a)/(b-a), 0.0, 1.0); return t*t*(3.0-2.0*t); }
void main() {
    vec2 lfx_value_0 = (effectNextUV * vec2(1.0, 1.0));
    vec3 lfx_value_1 = (vec4(1.0, 1.0, 0.0, 0.0)).rgb;
    float lfx_value_2 = (vec4(1.0, 1.0, 0.0, 0.0)).a;
    vec2 lfx_value_3 = lfx_value_0;
    vec3 lfx_value_4 = (lfx_value_1).rgb;
    vec3 lfx_value_5 = lfx_value_4;
    float lfx_value_6 = (lfx_value_5).b;
    float lfx_value_7 = lfx_value_6;
    float lfx_value_8 = lfx_value_7;
    float lfx_value_9 = floor(lfx_value_8);
    float lfx_value_10 = (lfx_value_9 / 360.0);
    vec2 lfx_value_11 = (vec4(0.5, 0.5, 0.0, 1.0)).xy;
    vec2 lfx_value_12 = (lfx_value_11 * vec2(-1.0));
    vec2 lfx_value_13 = lfx_value_3;
    vec2 lfx_value_14 = (lfx_value_12 + lfx_value_13);
    float lfx_value_15 = lfx_value_10;
    float lfx_value_16 = cos(lfx_value_15 * 6.28318530717959);
    float lfx_value_17 = sin(lfx_value_15 * 6.28318530717959);
    float lfx_value_18 = (lfx_value_17 * -1.0);
    vec2 lfx_value_19 = vec2(lfx_value_16, lfx_value_18);
    float lfx_value_20 = dot(lfx_value_14, lfx_value_19);
    vec2 lfx_value_21 = vec2(lfx_value_17, lfx_value_16);
    float lfx_value_22 = dot(lfx_value_14, lfx_value_21);
    vec2 lfx_value_23 = vec2(lfx_value_20, lfx_value_22);
    vec2 lfx_value_24 = (lfx_value_11 + lfx_value_23);
    vec2 lfx_value_25 = lfx_value_24;
    vec2 lfx_value_26 = lfx_value_25;
    float lfx_value_27 = (lfx_value_5).r;
    float lfx_value_28 = lfx_value_27;
    float lfx_value_29 = lfx_value_28;
    vec2 lfx_value_30 = (lfx_value_26 * vec2(lfx_value_29));
    float lfx_value_31 = sin(lfx_value_8 * 6.28318530717959);
    float lfx_value_32 = cos(lfx_value_8 * 6.28318530717959);
    vec2 lfx_value_33 = vec2(lfx_value_31, lfx_value_32);
    vec2 lfx_value_34 = clamp(lfx_value_33, vec2(-1.0), vec2(1.0));
    float lfx_value_35 = lfx_value_2;
    float lfx_value_36 = mod(EffectClock.x, 4096.0);
    float lfx_value_37 = lfx_value_36;
    float lfx_value_38 = (lfx_value_35 * lfx_value_37);
    float lfx_value_39 = lfx_value_38;
    float lfx_value_40 = lfx_value_39;
    vec2 lfx_value_41 = (lfx_value_34 * vec2(lfx_value_40));
    vec2 lfx_value_42 = (lfx_value_30 + lfx_value_41);
    vec2 lfx_value_43 = lfx_value_42;
    vec2 lfx_value_44 = lfx_value_43;
    float lfx_value_45 = (lfx_value_44).r;
    float lfx_value_46 = (lfx_value_5).g;
    float lfx_value_47 = lfx_value_46;
    float lfx_value_48 = lfx_value_47;
    vec2 lfx_value_49 = (lfx_value_26 * vec2(lfx_value_48));
    vec2 lfx_value_50 = (lfx_value_49 + lfx_value_41);
    vec2 lfx_value_51 = lfx_value_50;
    vec2 lfx_value_52 = lfx_value_51;
    float lfx_value_53 = (lfx_value_52).g;
    vec2 lfx_value_54 = vec2(lfx_value_45, lfx_value_53);
    vec2 lfx_value_55 = (effectUV * vec2(0.0, 0.0));
    vec2 lfx_value_56 = lfx_value_55;
    vec2 lfx_value_57 = (lfx_value_54 + lfx_value_56);
    vec2 lfx_value_58 = lfx_value_57;
    vec2 lfx_value_59 = lfx_value_58;
    vec4 lfx_value_60 = lfx_sample_Sampler0(lfx_value_59);
    float lfx_value_61 = (lfx_value_60).r;
    vec3 lfx_value_62 = vec3(lfx_value_61);
    vec3 lfx_value_63 = effectColor.rgb;
    vec3 lfx_value_64 = (lfx_value_62 * (lfx_value_63).rgb);
    vec3 lfx_value_65 = lfx_value_64;
    vec3 lfx_value_66 = lfx_value_65;
    float lfx_value_67 = effectColor.a;
    float lfx_value_68 = lfx_value_61;
    float lfx_value_69 = (lfx_value_67 * lfx_value_68);
    float lfx_value_70 = lfx_value_69;
    float lfx_value_71 = lfx_value_70;
    vec3 emission = lfx_value_66;
    float opacity = clamp(lfx_value_71, 0.0, 1.0);
    fragColor = lfx_apply_material_fog(vec4(emission, opacity));
}
