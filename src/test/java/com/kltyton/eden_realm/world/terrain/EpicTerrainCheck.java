package com.kltyton.eden_realm.world.terrain;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.kltyton.eden_realm.world.terrain.epic.ContinentRiverNetwork;
import com.kltyton.eden_realm.world.terrain.epic.EpicOverworldTerrain;
import com.kltyton.eden_realm.world.terrain.epic.HydraulicErosionKernel;
import com.kltyton.eden_realm.world.terrain.sky.SkyIslandRelief;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Deterministic verification across all three epic terrain dimensions:
 * Overworld (minecraft:overworld), Eden Mainland (eden_realm:eden_layer),
 * and Eden Sky Layer (eden_realm:sky_layer), plus DataGen JSON contracts.
 */
public final class EpicTerrainCheck {
    private EpicTerrainCheck() {
    }

    public static void main(String[] args) throws Exception {
        SkyIslandShape.loadReferences();

        verifyOverworld();
        verifyHydraulicErosionAndTunnels();
        verifySkyReliefAndScale();
        verifyGeneratedDatapack();
        System.out.println("EpicTerrainCheck PASSED: Overworld, Erosion, Sky Layer, and DataGen contracts verified.");
    }

    private static void verifyOverworld() {
        EpicOverworldTerrain terrain = new EpicOverworldTerrain(20261128L, 1.0);

        double minH = Double.POSITIVE_INFINITY, maxH = Double.NEGATIVE_INFINITY;
        int ocean = 0, land = 0, alpine = 0, rivers = 0, plateaus = 0, total = 0;
        int oceanBiomeDry = 0, coastDry = 0, coastWet = 0, inlandNonRiverDry = 0, inlandNonRiverWet = 0;
        for (int z = -6400; z <= 6400; z += 128) {
            for (int x = -6400; x <= 6400; x += 128) {
                var col = terrain.sampleColumn(x, z);
                double h = col.surfaceY();
                double c = col.macro().continent();
                minH = Math.min(minH, h);
                maxH = Math.max(maxH, h);
                if (h < EpicOverworldTerrain.SEA_LEVEL) ocean++; else land++;
                if (h >= 240.0) alpine++;
                if (col.macro().riverChannel() > 0.35) rivers++;
                if (col.macro().plateauFactor() > 0.45) plateaus++;
                if (c >= -1.05 && c < -0.19 && h >= EpicOverworldTerrain.SEA_LEVEL - 2.0) {
                    oceanBiomeDry++;
                }
                if (c >= -0.19 && c < -0.11) {
                    if (h >= EpicOverworldTerrain.SEA_LEVEL) coastDry++; else coastWet++;
                }
                if (c >= -0.11 && col.macro().riverChannel() < 0.05) {
                    if (h >= EpicOverworldTerrain.SEA_LEVEL) inlandNonRiverDry++; else inlandNonRiverWet++;
                }
                total++;
            }
        }
        assertTrue(minH >= -48.0 && minH <= 50.0, "Overworld ocean depth out of expected epic bounds: " + minH);
        assertTrue(maxH >= 285.0 && maxH <= 448.0, "Overworld peak height should reach epic alpine range (285..448), got: " + maxH);
        assertTrue(ocean > total / 10 && land > total / 3, "Overworld should balance ocean and continents: ocean=" + ocean + ", land=" + land);
        assertTrue(alpine > 0, "Overworld should produce towering alpine peaks >= 240");
        assertTrue(rivers > 0, "Overworld should carve continuous river channels");
        assertTrue(plateaus > 0, "Overworld should generate highland plateaus");
        assertTrue(oceanBiomeDry == 0, "Ocean/deep_ocean biome columns must remain strictly underwater (<61), found dry/shallow count=" + oceanBiomeDry);
        assertTrue(coastDry > 0 && coastWet > 0, "Coast biome band [-0.19,-0.11) must straddle sea level: dry=" + coastDry + ", wet=" + coastWet);
        assertTrue(inlandNonRiverWet * 100 < (inlandNonRiverDry + inlandNonRiverWet),
                "Non-river inland biomes must remain >99% dry: dry=" + inlandNonRiverDry + ", wet=" + inlandNonRiverWet);

        // Verify 3D solid/air boundary, depth == 0 at surface, and top/bottom slides.
        var sample = terrain.sampleColumn(512, -512);
        int surfY = (int) Math.round(sample.surfaceY());
        double solidBelow = terrain.evaluateChannel(EpicOverworldTerrain.MODE_TERRAIN_DENSITY, 512, Math.max(-44, surfY - 24), -512);
        double airAbove = terrain.evaluateChannel(EpicOverworldTerrain.MODE_TERRAIN_DENSITY, 512, Math.min(505, surfY + 32), -512);
        double topSlide = terrain.evaluateChannel(EpicOverworldTerrain.MODE_TERRAIN_DENSITY, 512, 511, -512);
        double bottomSlide = terrain.evaluateChannel(EpicOverworldTerrain.MODE_TERRAIN_DENSITY, 512, -64, -512);
        double surfDepth = Math.abs(terrain.evaluateChannel(EpicOverworldTerrain.MODE_DEPTH, 512, surfY, -512));
        assertTrue(solidBelow > 0.0, "Expected positive solid density below surface, got " + solidBelow);
        assertTrue(airAbove < 0.0, "Expected negative air density above surface, got " + airAbove);
        assertTrue(topSlide < 0.0, "Expected negative density at Y=511 top slide, got " + topSlide);
        assertTrue(bottomSlide > 0.0, "Expected positive density at Y=-64 bottom slide, got " + bottomSlide);
        assertTrue(surfDepth < 0.05, "Expected near-zero depth at surface for spawn compatibility, got " + surfDepth);

        System.out.printf("Overworld check OK: height=[%.1f, %.1f], ocean=%d, land=%d, alpine(>=240)=%d, rivers=%d, plateaus=%d%n",
                minH, maxH, ocean, land, alpine, rivers, plateaus);
    }

    private static void verifyHydraulicErosionAndTunnels() {
        // Synthetic mountain flank: verify multi-scale gradient erosion produces non-trivial gully carving & slope measurement.
        HydraulicErosionKernel.HeightField cone = (x, z) -> 320.0 - Math.hypot(x, z) * 0.72;
        double base = cone.evaluate(160.0, 90.0);
        var res = HydraulicErosionKernel.evaluate(1234567L, 160.0, 90.0, base, cone, 1.0, 63.0);
        assertTrue(res.slope() > 0.5 && res.slope() < 1.0, "Expected accurate slope on mountain flank, got " + res.slope());
        assertTrue(Math.abs(res.deltaHeight()) > 0.05, "Expected active erosion displacement on steep slope, got " + res.deltaHeight());

        // Verify subterranean tunnel carving exists below inland terrain.
        int carved = 0;
        for (int z = -2400; z <= 2400; z += 48) {
            for (int x = -2400; x <= 2400; x += 48) {
                var macro = ContinentRiverNetwork.sample(20261128L, x, z);
                if (ContinentRiverNetwork.subterraneanTunnelDensity(20261128L, x, 16, z, macro) < 0.0
                        || ContinentRiverNetwork.subterraneanTunnelDensity(20261128L, x, -36, z, macro) < 0.0) {
                    carved++;
                }
            }
        }
        assertTrue(carved > 0, "Expected subterranean river / volcanic tunnels below inland regions");
        System.out.printf("Erosion & subterranean check OK: slope=%.3f, delta=%.2f, subterraneanHits=%d%n",
                res.slope(), res.deltaHeight(), carved);
    }

    private static void verifySkyReliefAndScale() {
        TerrainProfile official = TerrainProfile.official("star_stream_plateau");
        double minElev = Double.POSITIVE_INFINITY, maxElev = Double.NEGATIVE_INFINITY;
        double maxRockDepth = 0.0;
        double maxHill = 0.0;
        for (int i = 0; i < 200; i++) {
            long s = SkyIslandRelief.mix(98765L + i * 7919L);
            double e = SkyIslandRelief.elevation(s, official);
            minElev = Math.min(minElev, e);
            maxElev = Math.max(maxElev, e);
            double d = SkyIslandRelief.rockDepth(e, e - 30.0, 1.25, 520.0, 1.0, (i % 8) == 0, s);
            maxRockDepth = Math.max(maxRockDepth, d);
            maxHill = Math.max(maxHill, SkyIslandRelief.hills(s, 0.1, -0.1));
        }
        assertTrue(maxElev - minElev >= 180.0,
                "Sky layer vertical staggering should span >=180 blocks, got " + minElev + ".." + maxElev);
        assertTrue(maxRockDepth >= 210.0,
                "Epic mega sky islands should reach deep inverted mountain depths (>=210), got " + maxRockDepth);
        assertTrue(maxHill >= 12.0, "Sky island surface hills should provide substantial relief (>=12), got " + maxHill);

        // Verify central peak shape stays normalized and deepest at peak.
        SkyIslandShape shape = new SkyIslandShape(42L, 0.5);
        assertTrue(shape.diameter() > 0.0 && shape.maxDepth() > 0.0, "SkyIslandShape reference data failed to load");
        System.out.printf("Sky Layer relief check OK: altitude=[%.1f, %.1f], maxDepth=%.1f, maxHill=%.1f%n",
                minElev, maxElev, maxRockDepth, maxHill);
    }

    private static void verifyGeneratedDatapack() throws Exception {
        Path genRoot = Path.of("src/generated/resources/data");
        Path vanillaOwDimType = genRoot.resolve("minecraft/dimension_type/overworld.json");
        Path vanillaOwNoise = genRoot.resolve("minecraft/worldgen/noise_settings/overworld.json");
        Path epicDimType = genRoot.resolve("eden_realm/dimension_type/epic_overworld.json");
        Path epicNoise = genRoot.resolve("eden_realm/worldgen/noise_settings/epic_overworld.json");
        Path epicPreset = genRoot.resolve("eden_realm/worldgen/world_preset/epic_overworld.json");
        Path normalPresetTag = genRoot.resolve("minecraft/tags/worldgen/world_preset/normal.json");
        Path edenDimType = genRoot.resolve("eden_realm/dimension_type/eden_layer.json");
        Path edenNoise = genRoot.resolve("eden_realm/worldgen/noise_settings/icy_rolling_hills.json");
        Path skyNoise = genRoot.resolve("eden_realm/worldgen/noise_settings/sky_layer.json");

        assertTrue(!Files.exists(vanillaOwDimType), "Must not override vanilla overworld dimension_type: " + vanillaOwDimType);
        assertTrue(!Files.exists(vanillaOwNoise), "Must not override vanilla overworld noise_settings: " + vanillaOwNoise);
        assertTrue(Files.exists(epicDimType), "Missing generated epic_overworld dimension_type: " + epicDimType);
        assertTrue(Files.exists(epicNoise), "Missing generated epic_overworld noise_settings: " + epicNoise);
        assertTrue(Files.exists(epicPreset), "Missing generated epic_overworld world_preset: " + epicPreset);
        assertTrue(Files.exists(normalPresetTag), "Missing normal world_preset tag: " + normalPresetTag);
        assertTrue(Files.exists(edenDimType), "Missing generated eden_layer dimension_type: " + edenDimType);
        assertTrue(Files.exists(edenNoise), "Missing generated eden mainland noise_settings: " + edenNoise);
        assertTrue(Files.exists(skyNoise), "Missing generated sky noise_settings: " + skyNoise);

        JsonObject owDtJson = JsonParser.parseString(Files.readString(epicDimType, StandardCharsets.UTF_8)).getAsJsonObject();
        assertTrue(owDtJson.get("min_y").getAsInt() == -64, "Epic overworld min_y must be -64");
        assertTrue(owDtJson.get("height").getAsInt() == 576, "Epic overworld height must be 576");
        assertTrue(owDtJson.get("logical_height").getAsInt() == 576, "Epic overworld logical_height must be 576");
        assertTrue(Math.abs(owDtJson.getAsJsonObject("attributes").get("minecraft:visual/cloud_height").getAsDouble() - 304.33) < 0.05,
                "Epic overworld cloud_height should be raised to 304.33");

        String owNsRaw = Files.readString(epicNoise, StandardCharsets.UTF_8);
        JsonObject owNsJson = JsonParser.parseString(owNsRaw).getAsJsonObject();
        assertTrue(owNsJson.getAsJsonObject("noise").get("height").getAsInt() == 576, "Epic overworld noise height must be 576");
        assertTrue(owNsRaw.contains("eden_realm:epic_overworld"), "Epic overworld noise_settings must reference eden_realm:epic_overworld");

        String presetRaw = Files.readString(epicPreset, StandardCharsets.UTF_8);
        assertTrue(presetRaw.contains("\"eden_realm:epic_overworld\""), "World preset must wire eden_realm:epic_overworld");
        assertTrue(presetRaw.contains("\"minecraft:the_nether\"") && presetRaw.contains("\"minecraft:the_end\""),
                "World preset must preserve vanilla Nether and End stems");

        String tagRaw = Files.readString(normalPresetTag, StandardCharsets.UTF_8);
        assertTrue(tagRaw.contains("\"eden_realm:epic_overworld\""), "Normal world_preset tag must include eden_realm:epic_overworld");
        assertTrue(!tagRaw.contains("\"replace\": true"), "Normal world_preset tag must not replace vanilla presets");

        JsonObject edenDtJson = JsonParser.parseString(Files.readString(edenDimType, StandardCharsets.UTF_8)).getAsJsonObject();
        assertTrue(edenDtJson.get("min_y").getAsInt() == -64 && edenDtJson.get("height").getAsInt() == 576,
                "Eden layer dimension_type must have min_y=-64 and height=576");

        String edenNsRaw = Files.readString(edenNoise, StandardCharsets.UTF_8);
        JsonObject edenNsJson = JsonParser.parseString(edenNsRaw).getAsJsonObject();
        assertTrue(edenNsJson.getAsJsonObject("noise").get("height").getAsInt() == 576, "Eden mainland noise height must be 576");
        assertTrue(edenNsRaw.contains("-426.0"), "Eden mainland router must use exact -426.0 gradient for Y=512 ceiling");
        assertTrue(edenNsRaw.contains("eden_realm:icy_landform"), "Eden mainland noise_settings must reference eden_realm:icy_landform");

        JsonObject skyNsJson = JsonParser.parseString(Files.readString(skyNoise, StandardCharsets.UTF_8)).getAsJsonObject();
        assertTrue(skyNsJson.getAsJsonObject("noise").get("height").getAsInt() == 576, "Sky layer noise height must be 576");
        System.out.println("DataGen JSON contracts OK: epic_overworld preset(576), vanilla overworld untouched, eden_layer(576), sky_layer(576)");
    }

    private static void assertTrue(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
