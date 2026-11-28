#version 330
#moj_import <lumenfx:material_fog.glsl>
uniform sampler2D Sampler0;
uniform sampler2D Sampler1;
uniform sampler2D Sampler2;
float lfx_positive_pow(float b, float e) { return b <= 2.980233e-8 ? 0.0 : pow(b, e); }
vec2 lfx_positive_pow(vec2 b, vec2 e) { return vec2(lfx_positive_pow(b.x, e.x), lfx_positive_pow(b.y, e.y)); }
vec3 lfx_positive_pow(vec3 b, vec3 e) { return vec3(lfx_positive_pow(b.x, e.x), lfx_positive_pow(b.y, e.y), lfx_positive_pow(b.z, e.z)); }
vec4 lfx_positive_pow(vec4 b, vec4 e) { return vec4(lfx_positive_pow(b.x, e.x), lfx_positive_pow(b.y, e.y), lfx_positive_pow(b.z, e.z), lfx_positive_pow(b.w, e.w)); }
vec4 lfx_sample_Sampler0(vec2 uv) { return texture(Sampler0, uv); }
vec4 lfx_sample_Sampler1(vec2 uv) { return texture(Sampler1, uv); }
vec4 lfx_sample_Sampler2(vec2 uv) { return texture(Sampler2, uv); }
layout(std140) uniform EffectFrame { vec4 EffectClock; vec4 MaterialParameters; };
in vec2 effectUV; in vec2 effectUV1; in vec4 effectColor; in vec4 effectParticle; in vec4 effectCustom;
out vec4 fragColor;
float lfx_fmod(float x, float y) { return x - y * trunc(x / y); }
float lfx_smoothstep(float a, float b, float x) { float t = clamp((x-a)/(b-a), 0.0, 1.0); return t*t*(3.0-2.0*t); }
vec4 lfx_custom_0(vec2 UV, sampler2D Tex1, float Rotator, float Tiling_X, float Tiling_Y, float Offset_X, float Offset_Y, vec2 Speed) {
vec2 UV_Rev = vec2(UV.y, 1-UV.x);
vec2 UV_Trans = mix(UV, UV_Rev, Rotator);
vec2 UV_Main = vec2((UV_Trans.x + Offset_X) * Tiling_X , (UV_Trans.y + Offset_Y) * Tiling_Y);
UV = lfx_fmod(EffectClock.x, 100) * Speed + UV_Main;
vec4 Tex_Main = lfx_sample_Sampler0( UV);

return Tex_Main;
}
vec4 lfx_custom_1(vec2 UV, sampler2D Tex1, float Rotator, float Tiling_X, float Tiling_Y, float Offset_X, float Offset_Y, vec2 Speed) {
vec2 UV_Rev = vec2(UV.y, 1-UV.x);
vec2 UV_Trans = mix(UV, UV_Rev, Rotator);
vec2 UV_Main = vec2((UV_Trans.x + Offset_X) * Tiling_X , (UV_Trans.y + Offset_Y) * Tiling_Y);
UV = lfx_fmod(EffectClock.x, 100) * Speed + UV_Main;
vec4 Tex_Main = lfx_sample_Sampler1( UV);

return Tex_Main;
}
float lfx_custom_2(float Value, float Min, float Max) {
return lfx_smoothstep(Min,Max,Value);
}
vec4 lfx_custom_3(vec2 UV, sampler2D Tex1, float Rotator, float Tiling_X, float Tiling_Y, float Offset_X, float Offset_Y, vec2 Speed) {
vec2 UV_Rev = vec2(UV.y, 1-UV.x);
vec2 UV_Trans = mix(UV, UV_Rev, Rotator);
vec2 UV_Main = vec2((UV_Trans.x + Offset_X) * Tiling_X , (UV_Trans.y + Offset_Y) * Tiling_Y);
UV = lfx_fmod(EffectClock.x, 100) * Speed + UV_Main;
vec4 Tex_Main = lfx_sample_Sampler2( UV);

return Tex_Main;
}
void main() {
    vec3 lfx_value_0 = (vec4(0.25, 0.25, 0.25, 0.0)).rgb;
    vec3 lfx_value_1 = (vec4(1.0, 1.0, 1.0, 1.0)).rgb;
    vec2 lfx_value_2 = (effectUV * vec2(1.0, 1.0));
    float lfx_value_3 = (vec4(1.0, 1.0, 0.0, 0.0)).r;
    float lfx_value_4 = (vec4(1.0, 1.0, 0.0, 0.0)).g;
    float lfx_value_5 = (vec4(1.0, 1.0, 0.0, 0.0)).b;
    float lfx_value_6 = (vec4(1.0, 1.0, 0.0, 0.0)).a;
    vec2 lfx_value_7 = vec2(-0.783999979496002, 0.0);
    vec4 lfx_value_8 = lfx_custom_0(lfx_value_2, Sampler0, 0.0, lfx_value_3, lfx_value_4, lfx_value_5, lfx_value_6, lfx_value_7);
    vec3 lfx_value_9 = (vec4(1.0, 0.0, 0.0, 0.0)).rgb;
    float lfx_value_10 = (vec4(1.0, 0.0, 0.0, 0.0)).a;
    vec4 lfx_value_11 = lfx_value_8;
    vec4 lfx_value_12 = lfx_value_11;
    vec3 lfx_value_13 = (lfx_value_9).rgb;
    float lfx_value_14 = lfx_value_10;
    vec4 lfx_value_15 = vec4(lfx_value_13, lfx_value_14);
    vec4 lfx_value_16 = lfx_value_15;
    float lfx_value_17 = dot(lfx_value_12, lfx_value_16);
    vec4 lfx_value_18 = lfx_value_12;
    float lfx_value_19 = (lfx_value_18).r;
    float lfx_value_20 = lfx_value_19;
    float lfx_value_21 = lfx_value_20;
    float lfx_value_22 = (lfx_value_16).r;
    float lfx_value_23 = lfx_value_22;
    float lfx_value_24 = lfx_value_23;
    float lfx_value_25 = (lfx_value_21 * lfx_value_24);
    float lfx_value_26 = (lfx_value_16).g;
    float lfx_value_27 = lfx_value_26;
    float lfx_value_28 = lfx_value_27;
    float lfx_value_29 = (lfx_value_18).g;
    float lfx_value_30 = lfx_value_29;
    float lfx_value_31 = lfx_value_30;
    float lfx_value_32 = (lfx_value_28 * lfx_value_31);
    vec2 lfx_value_33 = vec2(lfx_value_25, lfx_value_32);
    float lfx_value_34 = (lfx_value_18).b;
    float lfx_value_35 = lfx_value_34;
    float lfx_value_36 = lfx_value_35;
    float lfx_value_37 = (lfx_value_16).b;
    float lfx_value_38 = lfx_value_37;
    float lfx_value_39 = lfx_value_38;
    float lfx_value_40 = (lfx_value_36 * lfx_value_39);
    vec3 lfx_value_41 = vec3(lfx_value_33, lfx_value_40);
    float lfx_value_42 = (lfx_value_24 * lfx_value_28);
    float lfx_value_43 = (lfx_value_42 * lfx_value_39);
    float lfx_value_44 = ceil(lfx_value_43);
    float lfx_value_45 = (1.0 - lfx_value_44);
    vec3 lfx_value_46 = mix(lfx_value_41, vec3(dot(lfx_value_41, vec3(1.0, 1.0, 1.0))), lfx_value_45);
    float lfx_value_47 = clamp(lfx_value_44, 0.0, 1.0);
    vec3 lfx_value_48 = mix(vec3(lfx_value_17), lfx_value_46, lfx_value_47);
    vec3 lfx_value_49 = (lfx_value_48 + vec3(0.0));
    vec3 lfx_value_50 = clamp(lfx_value_49, 0.0, 1.0);
    vec3 lfx_value_51 = lfx_value_50;
    vec3 lfx_value_52 = lfx_value_51;
    vec2 lfx_value_53 = vec2(-0.721000015735626, 0.0);
    vec4 lfx_value_54 = lfx_custom_1(lfx_value_2, Sampler1, 0.0, lfx_value_3, lfx_value_4, lfx_value_5, lfx_value_6, lfx_value_53);
    vec4 lfx_value_55 = vec4((lfx_value_9).rgb, lfx_value_10);
    float lfx_value_56 = dot(lfx_value_54, lfx_value_55);
    float lfx_value_57 = lfx_value_56;
    vec3 lfx_value_58 = (lfx_value_52 * vec3(lfx_value_57));
    vec3 lfx_value_59 = mix((lfx_value_0).rgb, (lfx_value_1).rgb, lfx_value_58);
    vec3 lfx_value_60 = effectColor.rgb;
    vec3 lfx_value_61 = (lfx_value_59 * (lfx_value_60).rgb);
    vec2 lfx_value_62 = (effectUV1 * vec2(1.0, 1.0));
    float lfx_value_63 = (lfx_value_62).r;
    float lfx_value_64 = lfx_custom_2(lfx_value_63, 1.0, 0.0);
    float lfx_value_65 = clamp(lfx_value_64, 0.0, 1.0);
    float lfx_value_66 = dot(lfx_value_12, lfx_value_15);
    float lfx_value_67 = clamp(lfx_value_66, 0.0, 1.0);
    float lfx_value_68 = lfx_value_67;
    float lfx_value_69 = lfx_value_68;
    vec2 lfx_value_70 = vec2(-0.439999997615814, 0.0);
    vec4 lfx_value_71 = lfx_custom_3(lfx_value_2, Sampler2, 0.0, lfx_value_3, lfx_value_4, lfx_value_5, lfx_value_6, lfx_value_70);
    vec4 lfx_value_72 = lfx_value_71;
    vec4 lfx_value_73 = lfx_value_72;
    float lfx_value_74 = dot(lfx_value_73, lfx_value_15);
    float lfx_value_75 = clamp(lfx_value_74, 0.0, 1.0);
    float lfx_value_76 = lfx_value_75;
    float lfx_value_77 = lfx_value_76;
    float lfx_value_78 = (lfx_value_69 * lfx_value_77);
    float lfx_value_79 = (lfx_value_69 + lfx_value_77);
    float lfx_value_80 = (lfx_value_78 + lfx_value_79);
    float lfx_value_81 = (lfx_value_80 * lfx_value_57);
    float lfx_value_82 = lfx_value_81;
    float lfx_value_83 = (lfx_value_65 * lfx_value_82);
    float lfx_value_84 = effectColor.a;
    float lfx_value_85 = (lfx_value_83 * lfx_value_84);
    vec3 emission = lfx_value_61;
    float opacity = clamp(lfx_value_85, 0.0, 1.0);
    fragColor = lfx_apply_material_fog(vec4(emission, opacity));
}
