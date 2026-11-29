package com.kltyton.eden_realm.client.particle;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.kltyton.eden_realm.common.entity.passive.unicorn.UnicornVariant;
import com.kltyton.lumenfx.client.resource.EffectJson;
import com.kltyton.lumenfx.client.resource.texture.EffectTextureLoader;
import com.kltyton.lumenfx.effect.EffectDefinition;
import com.kltyton.lumenfx.effect.EmitterDefinition;
import com.kltyton.lumenfx.effect.MaterialDefinition;
import com.kltyton.lumenfx.effect.noise.VectorFieldFile;
import com.kltyton.lumenfx.effect.noise.VectorFieldVolume;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;

public final class UnicornVfxAssetsCheck {
    private UnicornVfxAssetsCheck() { }

    public static void main(String[] args) throws IOException {
        if (UnicornVfxAssetsCheck.class.getResource("/assets/eden_realm/lumenfx/effects/pegasus/aurora_trail.json") != null) {
            throw new AssertionError("Legacy pegasus/aurora_trail.json must be removed");
        }
        Map<Identifier, VectorFieldVolume> loadedFields = new HashMap<>();
        Set<Identifier> checkedShaders = new HashSet<>();
        Set<Identifier> checkedTextures = new HashSet<>();
        int effectCount = 0;
        for (UnicornVariant variant : UnicornVariant.values()) {
            for (String removed : new String[]{"_horn.json", "_wing.json"}) {
                String path = "/assets/eden_realm/lumenfx/effects/unicorn/" + variant.id() + removed;
                if (UnicornVfxAssetsCheck.class.getResource(path) != null) {
                    throw new AssertionError("Unicorn horn/wing VFX must be removed: " + path);
                }
            }
            checkEffect(variant.hoofEffectId(), 8, loadedFields, checkedShaders, checkedTextures);
            effectCount++;
        }
        if (effectCount != 7 || checkedShaders.size() < 7 || loadedFields.isEmpty() || checkedTextures.size() < 18) {
            throw new AssertionError("Unexpected unicorn VFX asset counts: effects=" + effectCount
                    + " shaders=" + checkedShaders.size() + " fields=" + loadedFields.size()
                    + " textures=" + checkedTextures.size());
        }
        System.out.println("Unicorn themed LumenFX assets passed native EffectJson + EffectTextureLoader parsing: "
                + effectCount + " hoof effects (no horn/wing), " + checkedShaders.size() + " shaders, "
                + checkedTextures.size() + " textures, " + loadedFields.size() + " 3D vector field(s)");
    }

    private static void checkEffect(
            Identifier effectId,
            int expectedEmitters,
            Map<Identifier, VectorFieldVolume> loadedFields,
            Set<Identifier> checkedShaders,
            Set<Identifier> checkedTextures) throws IOException {
        String resourcePath = "/assets/" + effectId.getNamespace() + "/lumenfx/effects/" + effectId.getPath() + ".json";
        try (var stream = UnicornVfxAssetsCheck.class.getResourceAsStream(resourcePath)) {
            if (stream == null) throw new AssertionError("Missing unicorn LumenFX effect: " + resourcePath);
            JsonObject root = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
            EffectDefinition definition = EffectJson.read(root, id -> loadedFields.computeIfAbsent(id, UnicornVfxAssetsCheck::loadField));
            if (definition.materials().isEmpty()) {
                throw new AssertionError("Parsed EffectDefinition has no materials: " + resourcePath);
            }
            if (definition.emitters().size() != expectedEmitters) {
                throw new AssertionError("Expected " + expectedEmitters + " emitters in " + resourcePath
                        + ", found " + definition.emitters().size());
            }
            for (MaterialDefinition material : definition.materials().values()) {
                Identifier shaderId = material.fragmentShader();
                if (checkedShaders.add(shaderId)) {
                    checkShader(shaderId);
                }
                for (Identifier texId : material.textures().values()) {
                    if (checkedTextures.add(texId)) {
                        checkTexture(texId);
                    }
                }
            }
            for (EmitterDefinition emitter : definition.emitters()) {
                if (emitter.renderer().usesMaterial() && !definition.materials().containsKey(emitter.material())) {
                    throw new AssertionError("Emitter " + emitter.name() + " references unknown material "
                            + emitter.material() + " in " + resourcePath);
                }
            }
        }
    }

    private static VectorFieldVolume loadField(Identifier id) {
        String path = "/assets/" + id.getNamespace() + "/lumenfx/vector_fields/" + id.getPath() + ".lfvf";
        try (var stream = UnicornVfxAssetsCheck.class.getResourceAsStream(path)) {
            if (stream == null) throw new AssertionError("Missing vector field: " + path);
            return VectorFieldFile.read(stream.readAllBytes());
        } catch (IOException error) {
            throw new UncheckedIOException(error);
        }
    }

    private static void checkTexture(Identifier texId) throws IOException {
        String pngPath = "/assets/" + texId.getNamespace() + "/" + texId.getPath();
        if (UnicornVfxAssetsCheck.class.getResource(pngPath) == null) {
            throw new AssertionError("Missing unicorn VFX texture: " + pngPath);
        }
        ResourceManager manager = (ResourceManager) Proxy.newProxyInstance(
                ResourceManager.class.getClassLoader(),
                new Class<?>[]{ResourceManager.class},
                (proxy, method, args) -> {
                    if ("getResource".equals(method.getName()) && args != null && args.length == 1
                            && args[0] instanceof Identifier id) {
                        String path = "/assets/" + id.getNamespace() + "/" + id.getPath();
                        if (UnicornVfxAssetsCheck.class.getResource(path) == null) {
                            return Optional.empty();
                        }
                        return Optional.of(new Resource(null, () -> {
                            InputStream stream = UnicornVfxAssetsCheck.class.getResourceAsStream(path);
                            if (stream == null) throw new IOException("Missing resource " + path);
                            return stream;
                        }));
                    }
                    throw new UnsupportedOperationException("Unexpected ResourceManager method: " + method.getName());
                });
        EffectTextureLoader.prepare(texId, manager);
    }

    private static void checkShader(Identifier shaderId) throws IOException {
        String path = "/assets/" + shaderId.getNamespace() + "/shaders/" + shaderId.getPath() + ".fsh";
        try (var stream = UnicornVfxAssetsCheck.class.getResourceAsStream(path)) {
            if (stream == null) throw new AssertionError("Missing unicorn VFX fragment shader: " + path);
            String source = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
            if (!source.contains("#version 330")
                    || !source.contains("#moj_import <lumenfx:material_fog.glsl>")
                    || !source.contains("layout(std140) uniform EffectFrame")
                    || !source.contains("in vec2 effectUV;")
                    || !source.contains("in vec4 effectColor;")
                    || !source.contains("lfx_apply_material_fog(")
                    || !source.contains("fragColor")) {
                throw new AssertionError("Invalid LumenFX Core GLSL shader contract in " + path);
            }
            if (source.contains("vUv") || source.contains("vColor") || source.contains("uTime")) {
                throw new AssertionError("Unsupported standalone shader variables (vUv/vColor/uTime) in " + path);
            }
        }
    }
}
