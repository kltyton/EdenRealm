package com.kltyton.eden_realm.client.particle;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.LinkedHashSet;
import java.util.Set;
import javax.imageio.ImageIO;

public final class PegasusAuroraTrailAssetsCheck {
    private static final String EFFECT_RESOURCE = "/assets/eden_realm/lumenfx/effects/pegasus/aurora_trail.json";
    private static final String VECTOR_FIELD_RESOURCE = "/assets/eden_realm/lumenfx/vector_fields/unreal/tilingcurl32.lfvf";
    private static final String EXPECTED_BLANK_WHITE_SAMPLER = "eden_realm:textures/lumenfx/pegasus/aurora_trail/t_ev_blankwhite_01.png";

    private PegasusAuroraTrailAssetsCheck() { }

    public static void main(String[] args) throws Exception {
        JsonObject effect = readJson(EFFECT_RESOURCE);

        JsonArray emitters = effect.getAsJsonArray("emitters");
        if (emitters == null || emitters.size() != 8) {
            throw new AssertionError("Expected 8 emitters in aurora_trail, found " + (emitters == null ? 0 : emitters.size()));
        }
        int ribbonCount = 0;
        int spriteCount = 0;
        for (JsonElement element : emitters) {
            String renderer = element.getAsJsonObject().get("renderer").getAsString();
            if ("ribbon".equals(renderer)) {
                ribbonCount++;
            } else if ("sprite".equals(renderer)) {
                spriteCount++;
            } else {
                throw new AssertionError("Unexpected aurora_trail emitter renderer: " + renderer);
            }
        }
        if (ribbonCount != 3 || spriteCount != 5) {
            throw new AssertionError("Expected 3 ribbon and 5 sprite emitters, found ribbon=" + ribbonCount + " sprite=" + spriteCount);
        }

        JsonObject materials = effect.getAsJsonObject("materials");
        if (materials == null || materials.size() != 7) {
            throw new AssertionError("Expected 7 materials in aurora_trail, found " + (materials == null ? 0 : materials.size()));
        }

        Set<String> referencedTextures = new LinkedHashSet<>();
        for (int i = 0; i < 7; i++) {
            String key = "material_" + i;
            JsonObject mat = materials.getAsJsonObject(key);
            if (mat == null) {
                throw new AssertionError("Missing material " + key);
            }
            String pass = mat.get("translucency_pass").getAsString();
            if (!"after_dof".equals(pass)) {
                throw new AssertionError("Expected after_dof translucency_pass for " + key + ", found " + pass);
            }
            String shaderId = mat.get("fragment_shader").getAsString();
            String shaderPath = toResourcePath("shaders", shaderId, ".fsh");
            if (readBytes(shaderPath).length == 0) {
                throw new AssertionError("Empty fragment shader: " + shaderPath);
            }
            JsonObject textures = mat.getAsJsonObject("textures");
            if (textures == null || textures.isEmpty()) {
                throw new AssertionError("Missing textures map for " + key);
            }
            if (i == 6) {
                String sampler0 = textures.get("Sampler0").getAsString();
                if (!EXPECTED_BLANK_WHITE_SAMPLER.equals(sampler0)) {
                    throw new AssertionError("Expected material_6/Sampler0 = " + EXPECTED_BLANK_WHITE_SAMPLER + ", found " + sampler0);
                }
            }
            for (String slot : textures.keySet()) {
                referencedTextures.add(textures.get(slot).getAsString());
            }
        }

        if (referencedTextures.size() != 12) {
            throw new AssertionError("Expected 12 unique textures across TW materials, found " + referencedTextures.size());
        }

        for (String textureId : referencedTextures) {
            verifyTextureTriplet(textureId);
        }

        verifyBlankWhitePng("/assets/eden_realm/textures/lumenfx/pegasus/aurora_trail/t_ev_blankwhite_01.png");

        byte[] vectorField = readBytes(VECTOR_FIELD_RESOURCE);
        if (vectorField.length != 262192) {
            throw new AssertionError("Expected 262192 bytes for " + VECTOR_FIELD_RESOURCE + ", found " + vectorField.length);
        }

        System.out.println("Pegasus aurora_trail assets passed offline checks (8 emitters, 7 materials, 12 encoded texture triplets, 1 vector field).");
    }

    private static void verifyTextureTriplet(String textureId) throws IOException, NoSuchAlgorithmException {
        if (!textureId.startsWith("eden_realm:textures/") || !textureId.endsWith(".png")) {
            throw new AssertionError("Unexpected texture identifier: " + textureId);
        }
        String relNoExt = textureId.substring("eden_realm:textures/".length(), textureId.length() - ".png".length());
        String pngPath = "/assets/eden_realm/textures/" + relNoExt + ".png";
        String sidecarPath = "/assets/eden_realm/textures/" + relNoExt + ".lftex.json";
        String lftxPath = "/assets/eden_realm/textures/" + relNoExt + ".lftx";

        byte[] pngBytes = readBytes(pngPath);
        String pngSha256 = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(pngBytes));

        JsonObject sidecar = readJson(sidecarPath);
        String expectedPngSha = sidecar.get("png_sha256").getAsString();
        if (!pngSha256.equalsIgnoreCase(expectedPngSha)) {
            throw new AssertionError("Sidecar png_sha256 mismatch for " + pngPath + ": " + expectedPngSha + " != " + pngSha256);
        }
        String expectedMipData = "eden_realm:textures/" + relNoExt + ".lftx";
        String actualMipData = sidecar.get("mip_data").getAsString();
        if (!expectedMipData.equals(actualMipData)) {
            throw new AssertionError("Unexpected mip_data in " + sidecarPath + ": " + actualMipData);
        }

        byte[] lftxBytes = readBytes(lftxPath);
        if (lftxBytes.length <= 4
                || lftxBytes[0] != 'L' || lftxBytes[1] != 'F' || lftxBytes[2] != 'T' || lftxBytes[3] != 'R') {
            throw new AssertionError("Invalid LFTR encoded texture header: " + lftxPath);
        }
    }

    private static void verifyBlankWhitePng(String pngPath) throws IOException {
        try (InputStream stream = openResource(pngPath)) {
            BufferedImage img = ImageIO.read(stream);
            if (img == null || img.getWidth() != 4 || img.getHeight() != 4) {
                throw new AssertionError("Expected 4x4 image for " + pngPath);
            }
            for (int y = 0; y < 4; y++) {
                for (int x = 0; x < 4; x++) {
                    if (img.getRGB(x, y) != 0xFFFFFFFF) {
                        throw new AssertionError("Expected opaque white pixel at (" + x + "," + y + ") in " + pngPath);
                    }
                }
            }
        }
    }

    private static String toResourcePath(String category, String namespacedId, String suffix) {
        int colon = namespacedId.indexOf(':');
        String namespace = namespacedId.substring(0, colon);
        String path = namespacedId.substring(colon + 1);
        return "/assets/" + namespace + "/" + category + "/" + path + suffix;
    }

    private static JsonObject readJson(String path) throws IOException {
        try (InputStream stream = openResource(path);
             var reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        }
    }

    private static byte[] readBytes(String path) throws IOException {
        try (InputStream stream = openResource(path)) {
            return stream.readAllBytes();
        }
    }

    private static InputStream openResource(String path) {
        InputStream stream = PegasusAuroraTrailAssetsCheck.class.getResourceAsStream(path);
        if (stream == null) {
            throw new AssertionError("Missing classpath resource: " + path);
        }
        return stream;
    }
}
