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
    float lfx_value_3 = (vec4(0.5, 0.699999988079071, 0.0, 0.200000002980232)).r;
    float lfx_value_4 = (vec4(0.5, 0.699999988079071, 0.0, 0.200000002980232)).g;
    float lfx_value_5 = (vec4(0.5, 0.699999988079071, 0.0, 0.200000002980232)).b;
    float lfx_value_6 = (vec4(0.5, 0.699999988079071, 0.0, 0.200000002980232)).a;
    vec2 lfx_value_7 = vec2(-0.786417007446289, 0.0);
    vec4 lfx_value_8 = lfx_custom_0(lfx_value_2, Sampler0, 0.0, lfx_value_3, lfx_value_4, lfx_value_5, lfx_value_6, lfx_value_7);
    vec3 lfx_value_9 = (vec4(1.0, 0.0, 0.0, 0.0)).rgb;
    float lfx_value_10 = (vec4(1.0, 0.0, 0.0, 0.0)).a;
    vec3 lfx_value_11 = (vec4(0.0, 1.0, 0.0, 0.0)).rgb;
    float lfx_value_12 = (vec4(0.0, 1.0, 0.0, 0.0)).a;
    vec4 lfx_value_13 = lfx_value_8;
    vec4 lfx_value_14 = lfx_value_13;
    vec3 lfx_value_15 = (lfx_value_9).rgb;
    float lfx_value_16 = lfx_value_10;
    vec4 lfx_value_17 = vec4(lfx_value_15, lfx_value_16);
    vec4 lfx_value_18 = lfx_value_17;
    float lfx_value_19 = dot(lfx_value_14, lfx_value_18);
    vec4 lfx_value_20 = lfx_value_14;
    float lfx_value_21 = (lfx_value_20).r;
    float lfx_value_22 = lfx_value_21;
    float lfx_value_23 = lfx_value_22;
    float lfx_value_24 = (lfx_value_18).r;
    float lfx_value_25 = lfx_value_24;
    float lfx_value_26 = lfx_value_25;
    float lfx_value_27 = (lfx_value_23 * lfx_value_26);
    float lfx_value_28 = (lfx_value_18).g;
    float lfx_value_29 = lfx_value_28;
    float lfx_value_30 = lfx_value_29;
    float lfx_value_31 = (lfx_value_20).g;
    float lfx_value_32 = lfx_value_31;
    float lfx_value_33 = lfx_value_32;
    float lfx_value_34 = (lfx_value_30 * lfx_value_33);
    vec2 lfx_value_35 = vec2(lfx_value_27, lfx_value_34);
    float lfx_value_36 = (lfx_value_20).b;
    float lfx_value_37 = lfx_value_36;
    float lfx_value_38 = lfx_value_37;
    float lfx_value_39 = (lfx_value_18).b;
    float lfx_value_40 = lfx_value_39;
    float lfx_value_41 = lfx_value_40;
    float lfx_value_42 = (lfx_value_38 * lfx_value_41);
    vec3 lfx_value_43 = vec3(lfx_value_35, lfx_value_42);
    float lfx_value_44 = (lfx_value_26 * lfx_value_30);
    float lfx_value_45 = (lfx_value_44 * lfx_value_41);
    float lfx_value_46 = ceil(lfx_value_45);
    float lfx_value_47 = (1.0 - lfx_value_46);
    vec3 lfx_value_48 = mix(lfx_value_43, vec3(dot(lfx_value_43, vec3(1.0, 1.0, 1.0))), lfx_value_47);
    float lfx_value_49 = clamp(lfx_value_46, 0.0, 1.0);
    vec3 lfx_value_50 = mix(vec3(lfx_value_19), lfx_value_48, lfx_value_49);
    vec3 lfx_value_51 = (lfx_value_50 + vec3(0.0));
    vec3 lfx_value_52 = clamp(lfx_value_51, 0.0, 1.0);
    vec3 lfx_value_53 = lfx_value_52;
    vec3 lfx_value_54 = lfx_value_53;
    float lfx_value_55 = (vec4(0.600000023841858, 0.699999988079071, 0.0, 0.200000002980232)).r;
    float lfx_value_56 = (vec4(0.600000023841858, 0.699999988079071, 0.0, 0.200000002980232)).g;
    float lfx_value_57 = (vec4(0.600000023841858, 0.699999988079071, 0.0, 0.200000002980232)).b;
    float lfx_value_58 = (vec4(0.600000023841858, 0.699999988079071, 0.0, 0.200000002980232)).a;
    vec2 lfx_value_59 = vec2(-1.10211801528931, 0.0);
    vec4 lfx_value_60 = lfx_custom_1(lfx_value_2, Sampler1, 0.0, lfx_value_55, lfx_value_56, lfx_value_57, lfx_value_58, lfx_value_59);
    vec3 lfx_value_61 = (vec4(0.0, 0.200000002980232, 0.0, 0.0)).rgb;
    float lfx_value_62 = (vec4(0.0, 0.200000002980232, 0.0, 0.0)).a;
    vec4 lfx_value_63 = vec4((lfx_value_61).rgb, lfx_value_62);
    float lfx_value_64 = dot(lfx_value_60, lfx_value_63);
    float lfx_value_65 = lfx_value_64;
    vec3 lfx_value_66 = (lfx_value_54 * vec3(lfx_value_65));
    vec3 lfx_value_67 = mix((lfx_value_0).rgb, (lfx_value_1).rgb, lfx_value_66);
    vec3 lfx_value_68 = effectColor.rgb;
    vec3 lfx_value_69 = (lfx_value_67 * (lfx_value_68).rgb);
    vec2 lfx_value_70 = (effectUV1 * vec2(1.0, 1.0));
    float lfx_value_71 = (lfx_value_70).r;
    float lfx_value_72 = lfx_custom_2(lfx_value_71, 1.0, 0.360000014305115);
    float lfx_value_73 = clamp(lfx_value_72, 0.0, 1.0);
    vec3 lfx_value_74 = (lfx_value_11).rgb;
    float lfx_value_75 = lfx_value_12;
    vec4 lfx_value_76 = vec4(lfx_value_74, lfx_value_75);
    float lfx_value_77 = dot(lfx_value_14, lfx_value_76);
    float lfx_value_78 = clamp(lfx_value_77, 0.0, 1.0);
    float lfx_value_79 = lfx_value_78;
    float lfx_value_80 = lfx_value_79;
    float lfx_value_81 = (vec4(0.437999993562698, 1.0, 0.0, 0.0)).r;
    float lfx_value_82 = (vec4(0.437999993562698, 1.0, 0.0, 0.0)).g;
    float lfx_value_83 = (vec4(0.437999993562698, 1.0, 0.0, 0.0)).b;
    float lfx_value_84 = (vec4(0.437999993562698, 1.0, 0.0, 0.0)).a;
    vec2 lfx_value_85 = vec2(-0.970000028610229, 0.0);
    vec4 lfx_value_86 = lfx_custom_3(lfx_value_2, Sampler2, 0.0, lfx_value_81, lfx_value_82, lfx_value_83, lfx_value_84, lfx_value_85);
    vec3 lfx_value_87 = (vec4(1.0, 1.0, 1.0, 0.0)).rgb;
    float lfx_value_88 = (vec4(1.0, 1.0, 1.0, 0.0)).a;
    vec4 lfx_value_89 = lfx_value_86;
    vec4 lfx_value_90 = lfx_value_89;
    vec3 lfx_value_91 = (lfx_value_87).rgb;
    float lfx_value_92 = lfx_value_88;
    vec4 lfx_value_93 = vec4(lfx_value_91, lfx_value_92);
    float lfx_value_94 = dot(lfx_value_90, lfx_value_93);
    float lfx_value_95 = clamp(lfx_value_94, 0.0, 1.0);
    float lfx_value_96 = lfx_value_95;
    float lfx_value_97 = lfx_value_96;
    float lfx_value_98 = (lfx_value_80 * lfx_value_97);
    float lfx_value_99 = (lfx_value_80 + lfx_value_97);
    float lfx_value_100 = (lfx_value_98 + lfx_value_99);
    float lfx_value_101 = (lfx_value_100 * lfx_value_65);
    float lfx_value_102 = lfx_value_101;
    float lfx_value_103 = (lfx_value_73 * lfx_value_102);
    float lfx_value_104 = effectColor.a;
    float lfx_value_105 = (lfx_value_103 * lfx_value_104);
    vec3 emission = lfx_value_69;
    float opacity = clamp(lfx_value_105, 0.0, 1.0);
    fragColor = lfx_apply_material_fog(vec4(emission, opacity));
}
