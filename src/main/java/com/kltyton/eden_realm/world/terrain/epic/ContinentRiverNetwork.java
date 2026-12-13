package com.kltyton.eden_realm.world.terrain.epic;

/**
 * Continental plate, tectonic mountain belt, highland plateau, ocean shelf, and continuous
 * braided/meandering river topology inspired by NeoTerraForged, Tectonic, and JJThunder.
 */
public final class ContinentRiverNetwork {
    public record MacroSample(
            double continent,        // [-1.18, 1.0] aligned with vanilla OverworldBiomeBuilder bands
            double islandBoost,      // [0, 1] volcanic / oceanic archipelago boost
            double mountainChain,    // [0, 1] tectonic orogeny mountain belt intensity
            double plateauFactor,    // [0, 1] flat-topped grand plateau / mesa intensity
            double rollingFactor,    // [0, 1] broad hills & foothills
            double riverChannel,     // [0, 1] 1.0 at river center, 0.0 outside riverbanks
            double riverBank,        // [0, 1] broader alluvial floodplain / canyon shoulder
            double riverWidth,       // effective half-width in blocks
            double weirdness,        // [-1, 1] biome ridge/valley parameter (0 in river, +-0.67 on peaks)
            double macroErosion,     // [-1, 1] aligned with OverworldBiomeBuilder erosion slices
            double warpedX,
            double warpedZ
    ) {
    }

    private ContinentRiverNetwork() {
    }

    /**
     * Evaluates macro continental, tectonic, plateau, and river structure at world (x, z).
     */
    public static MacroSample sample(long seed, double x, double z) {
        // Large-scale plate domain warp (~2600 block tectonic arcs + ~520 block coastal detail).
        double wx = EpicNoiseMath.warpX(seed ^ 0x1029384756AFBECDL, x, z, 0.00038, 420.0, 0.0018, 85.0);
        double wz = EpicNoiseMath.warpZ(seed ^ 0x1029384756AFBECDL, x, z, 0.00038, 420.0, 0.0018, 85.0);

        // 1. Continents & Ocean Basins (wavelength ~3800 blocks + medium coastal articulation).
        double contBase = EpicNoiseMath.fbm2(seed ^ 0x243F6A8885A308D3L, wx * 0.00027, wz * 0.00027, 4, 2.04, 0.48);
        double coastDetail = EpicNoiseMath.fbm2(seed ^ 0x73E9120A5B4C8D6FL, wx * 0.00135, wz * 0.00135, 2, 2.05, 0.5) * 0.075;
        // Gentle bias toward balanced land (~62% land, ~38% ocean/coast) so players spawn comfortably inland.
        double contShaped = contBase * 1.18 + coastDetail + 0.14;

        // Oceanic archipelagos in deep ocean: raise continent itself smoothly across ocean -> coast -> inland
        // so island land ALWAYS receives proper coast/land biomes instead of dry ocean biomes.
        double oceanMask = EpicNoiseMath.smoothstep(-contShaped, 0.30, 0.72);
        double islandNoise = EpicNoiseMath.fbm2(seed ^ 0x13198A2E03707344L, wx * 0.00135, wz * 0.00135, 3, 2.1, 0.5);
        double islandRaw = oceanMask * EpicNoiseMath.smoothstep(islandNoise, 0.44, 0.80);
        double liftedRaw = islandRaw > 0.0
                ? EpicNoiseMath.lerp(islandRaw, contShaped, Math.max(contShaped, 0.26))
                : contShaped;

        // Steepens continental transition across the coast band [-0.19, -0.11] (~3.6x faster crossing) so beaches stay
        // a natural ~18-45 blocks hugging real water instead of sprawling 200+ blocks or forming dry inland sand bowls.
        double liftedCont = sharpenCoast(liftedRaw);

        // Deep-ocean mushroom island pocket (rare, smoothly enters [-1.18, -1.05] for OverworldBiomeBuilder).
        double deepOceanMask = EpicNoiseMath.smoothstep(-contShaped, 0.44, 0.72)
                * (1.0 - EpicNoiseMath.smoothstep(islandRaw, 0.0, 0.08));
        double mushroomNoise = EpicNoiseMath.fbm2(seed ^ 0xA4093822299F31D0L, wx * 0.00095, wz * 0.00095, 2, 2.0, 0.5);
        double mushroomFactor = deepOceanMask * EpicNoiseMath.smoothstep(mushroomNoise, 0.44, 0.74);

        double continent = mushroomFactor > 0.0
                ? EpicNoiseMath.lerp(mushroomFactor, liftedCont, -1.16)
                : liftedCont;

        // Island volcanic relief activates strictly once continent has crossed into inland land (> -0.10).
        double islandBoost = islandRaw * EpicNoiseMath.smoothstep(continent, -0.10, 0.06);

        double inlandMask = EpicNoiseMath.smoothstep(continent, -0.13, 0.24);
        double deepInland = EpicNoiseMath.smoothstep(continent, 0.08, 0.52);

        // 2. Tectonic Orogeny Mountain Chains (Tectonic noiseshift ridges + NeoTerraForged alpine belts).
        double rx = EpicNoiseMath.warpX(seed ^ 0x082EFA98EC4E6C89L, wx, wz, 0.00085, 260.0, 0.0031, 42.0);
        double rz = EpicNoiseMath.warpZ(seed ^ 0x082EFA98EC4E6C89L, wx, wz, 0.00085, 260.0, 0.0031, 42.0);

        // Tectonic belt mask concentrates towering ranges into dramatic continental chains instead of uniform noise.
        double beltNoise = EpicNoiseMath.fbm2(seed ^ 0x452821E638D01377L, wx * 0.00046, wz * 0.00046, 3, 2.02, 0.5);
        double beltMask = EpicNoiseMath.smoothstep(beltNoise, -0.04, 0.55);
        double primaryRidge = EpicNoiseMath.ridged2(seed ^ 0xBE5466CF34E90C6CL, rx * 0.00105, rz * 0.00105, 5, 2.06, 0.52);
        double secondarySpur = EpicNoiseMath.ridged2(seed ^ 0xC0AC29B7C97C50DDL, rx * 0.0024, rz * 0.0024, 4, 2.1, 0.48);

        double rawMountain = Math.pow(primaryRidge, 1.55) * 0.78 + Math.pow(secondarySpur, 1.8) * 0.22;
        double coastalRange = EpicNoiseMath.smoothstep(continent, -0.06, 0.16) * (1.0 - deepInland * 0.5)
                * EpicNoiseMath.smoothstep(beltNoise, 0.25, 0.72) * 0.65;
        double mountainChain = EpicNoiseMath.clamp(rawMountain * (beltMask * deepInland * 1.15 + coastalRange + islandBoost * 0.55), 0.0, 1.0);

        // 3. Grand Highland Plateaus & Mesas (JJThunder / NeoTerraForged flat-topped steppes and dramatic escarpments).
        double plateauSignal = EpicNoiseMath.fbm2(seed ^ 0x3F84D5B5B5470917L, wx * 0.00068, wz * 0.00068, 3, 2.0, 0.48);
        double plateauFactor = inlandMask * (1.0 - EpicNoiseMath.smoothstep(mountainChain, 0.45, 0.85))
                * EpicNoiseMath.smoothstep(plateauSignal, 0.16, 0.56);

        // 4. Rolling Hills & Valleys.
        double hillsNoise = EpicNoiseMath.billow2(seed ^ 0x9216D5D98979FB1BL, wx * 0.0016, wz * 0.0016, 3);
        double rollingFactor = inlandMask * hillsNoise;

        // 5. Continuous Meandering River Network (NeoTerraForged / Tectonic dual-order rivers).
        // Zero-crossings of warped low-frequency fields form continuous infinite river systems flowing to the coast.
        double rvx = EpicNoiseMath.warpX(seed ^ 0xD1310BA698DFB5ACL, x, z, 0.00055, 280.0, 0.0023, 46.0);
        double rvz = EpicNoiseMath.warpZ(seed ^ 0xD1310BA698DFB5ACL, x, z, 0.00055, 280.0, 0.0023, 46.0);

        double majorField = Math.abs(EpicNoiseMath.fbm2(seed ^ 0x2FFD72DBD01ADFB7L, rvx * 0.00048, rvz * 0.00048, 3, 2.02, 0.45));
        double tribField = Math.abs(EpicNoiseMath.fbm2(seed ^ 0xB8E1AFED6A267E96L, rvx * 0.00095 + 31.7, rvz * 0.00095 - 17.3, 3, 2.05, 0.45));

        // Rivers widen organically as they approach the coast (estuaries) and narrow into gorges in high mountains.
        double coastWidening = 1.0 + 0.85 * (1.0 - deepInland);
        double mountainNarrowing = 1.0 - 0.35 * EpicNoiseMath.smoothstep(mountainChain, 0.35, 0.85);
        double majorThreshold = 0.022 * coastWidening * mountainNarrowing;
        double tribThreshold = 0.014 * coastWidening * mountainNarrowing;

        double landRiverMask = EpicNoiseMath.smoothstep(continent, -0.17, -0.04);
        double majorChannel = (1.0 - EpicNoiseMath.smootherstep(majorField, majorThreshold * 0.35, majorThreshold)) * landRiverMask;
        double majorBank = (1.0 - EpicNoiseMath.smootherstep(majorField, majorThreshold * 0.65, majorThreshold * 3.4)) * landRiverMask;

        double tribChannel = (1.0 - EpicNoiseMath.smootherstep(tribField, tribThreshold * 0.32, tribThreshold)) * landRiverMask * 0.85;
        double tribBank = (1.0 - EpicNoiseMath.smootherstep(tribField, tribThreshold * 0.60, tribThreshold * 2.9)) * landRiverMask * 0.85;

        double riverChannel = Math.max(majorChannel, tribChannel);
        double riverBank = Math.max(majorBank, tribBank);
        double riverWidth = majorChannel >= tribChannel ? 24.0 * coastWidening : 13.0 * coastWidening;

        // 6. Biome-compatible weirdness (ridges) & erosion mapping for OverworldBiomeBuilder.
        // In vanilla OverworldBiomeBuilder:
        //   |weirdness| < 0.05  -> river / valley slice
        //   0.40..0.93          -> high / peak slice (peaksAndValleys peaks at +-0.667)
        //   erosion < -0.375    -> mountain peaks & slopes
        //   erosion -0.375..0.05-> plateaus & highlands
        //   erosion > 0.05      -> rolling hills, plains, forests, swamps
        double signWave = Math.tanh(EpicNoiseMath.grad2(seed ^ 0xBA7C9045F12C7F99L, wx * 0.0007, wz * 0.0007) * 3.5);
        double ridgeMag = EpicNoiseMath.lerp(mountainChain, 0.22, 0.72);
        double ridgeWeirdness = (signWave >= 0.0 ? 1.0 : -1.0) * Math.max(0.16, Math.abs(signWave) * ridgeMag);

        // Along non-mountain coastlines, steer coast biome cleanly into beach/snowy_beach (erosions[4], weirdness<0)
        // instead of oscillating across erosions[5] (which placed green grass strips in front of sand beaches).
        double coastMask = (1.0 - EpicNoiseMath.smoothstep(Math.abs(continent + 0.15), 0.02, 0.08))
                * (1.0 - EpicNoiseMath.smoothstep(mountainChain, 0.12, 0.30));
        ridgeWeirdness = EpicNoiseMath.lerp(coastMask, ridgeWeirdness, -0.18);

        // Pull weirdness smoothly toward 0.0 along actual rivers so vanilla places River/Frozen River biomes accurately.
        double weirdness = EpicNoiseMath.clamp(ridgeWeirdness * (1.0 - EpicNoiseMath.smoothstep(riverChannel, 0.10, 0.45)), -1.0, 1.0);

        double erosionBase = 0.58
                - mountainChain * 1.48
                - plateauFactor * 0.62
                - rollingFactor * 0.25
                + riverBank * 0.28;
        erosionBase = EpicNoiseMath.lerp(coastMask, erosionBase, 0.26);
        // Occasional windswept / shattered cliffs near high erosion pockets.
        double macroErosion = EpicNoiseMath.clamp(erosionBase, -0.98, 0.96);

        return new MacroSample(
                continent, islandBoost, mountainChain, plateauFactor, rollingFactor,
                riverChannel, riverBank, riverWidth, weirdness, macroErosion, wx, wz
        );
    }

    private static double sharpenCoast(double raw) {
        double d = raw + 0.15;
        return EpicNoiseMath.clamp(raw + 0.11 * Math.tanh(d / 0.042), -1.04, 1.0);
    }

    /**
     * Tectonic-inspired subterranean rivers & deep magma cavern tunnels.
     * Returns a positive value outside tunnels and negative values (carving air/fluid) inside tunnels.
     */
    public static double subterraneanTunnelDensity(long seed, double x, double y, double z, MacroSample macro) {
        // Only carve well below surface & above bedrock.
        if (y < -54.0 || y > 58.0 || macro.continent() < -0.15) {
            return 1.0;
        }
        // Underground river network around Y = 8..34 under inland highlands.
        double urX = x * 0.0022;
        double urZ = z * 0.0022;
        double riverLine = Math.abs(EpicNoiseMath.fbm2(seed ^ 0x24A19947B3916CF7L, urX, urZ, 2, 2.0, 0.5));
        double riverY = 18.0 + EpicNoiseMath.grad2(seed ^ 0x0801F2E2858EFC16L, x * 0.004, z * 0.004) * 14.0;
        double riverVert = Math.abs(y - riverY) / 9.5;
        double urDist = Math.hypot(riverLine / 0.032, riverVert);
        double undergroundRiver = (urDist - 1.0) * 1.6;

        // Deep volcanic lava caverns around Y = -46..-24 under tectonic mountain belts.
        double magmaMask = EpicNoiseMath.smoothstep(macro.mountainChain(), 0.25, 0.68);
        double lavaTunnel = 1.0;
        if (magmaMask > 0.01 && y < -14.0) {
            double ltLine = Math.abs(EpicNoiseMath.fbm2(seed ^ 0x636920D871574E69L, x * 0.0028, z * 0.0028, 2, 2.0, 0.5));
            double ltY = -36.0 + EpicNoiseMath.grad2(seed ^ 0xA458FEA3F4933D7EL, x * 0.005, z * 0.005) * 8.0;
            double ltDist = Math.hypot(ltLine / (0.036 * magmaMask), Math.abs(y - ltY) / 10.5);
            lavaTunnel = (ltDist - 1.0) * 1.8;
        }
        return Math.min(undergroundRiver, lavaTunnel);
    }
}
