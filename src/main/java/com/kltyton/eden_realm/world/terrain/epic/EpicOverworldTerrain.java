package com.kltyton.eden_realm.world.terrain.epic;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Pure, framework-independent Overworld terrain computation kernel (Y = -64..511, sea level 63).
 * Shared by {@link EpicOverworldDensity} at runtime and offline verification without requiring FML bootstrap.
 */
public final class EpicOverworldTerrain {
    public static final int MIN_Y = -64;
    public static final int HEIGHT = 576;
    public static final int MAX_Y = MIN_Y + HEIGHT;
    public static final int SEA_LEVEL = 63;

    public static final int MODE_CONTINENTS = 0;
    public static final int MODE_EROSION = 1;
    public static final int MODE_RIDGES = 2;
    public static final int MODE_DEPTH = 3;
    public static final int MODE_SURFACE_Y = 4;
    public static final int MODE_TERRAIN_DENSITY = 5;
    public static final int MODE_TEMPERATURE_BIAS = 6;
    public static final int MODE_SUBTERRANEAN = 7;

    private final long seed;
    private final double verticalScale;
    private final ThreadLocal<ColumnCache> columnCache = ThreadLocal.withInitial(ColumnCache::new);

    public record ColumnSample(
            ContinentRiverNetwork.MacroSample macro,
            double surfaceY,
            double erosionParam,
            double cliffWeight,
            double slope
    ) {
    }

    private static final class ColumnCache extends LinkedHashMap<Long, ColumnSample> {
        ColumnCache() {
            super(256, 0.75f, true);
        }

        @Override
        protected boolean removeEldestEntry(Map.Entry<Long, ColumnSample> eldest) {
            return size() > 4096;
        }
    }

    public EpicOverworldTerrain(long seed, double verticalScale) {
        this.seed = seed;
        this.verticalScale = verticalScale;
    }

    public double evaluateChannel(int mode, int x, int y, int z) {
        ColumnSample col = sampleColumn(x, z);
        return switch (mode) {
            case MODE_CONTINENTS -> col.macro().continent();
            case MODE_EROSION -> col.erosionParam();
            case MODE_RIDGES -> col.macro().weirdness();
            case MODE_DEPTH -> EpicNoiseMath.clamp((col.surfaceY() - y) / 128.0, -2.5, 2.5);
            case MODE_SURFACE_Y -> col.surfaceY();
            case MODE_TERRAIN_DENSITY -> computeTerrainDensity(x, y, z, col);
            case MODE_TEMPERATURE_BIAS -> computeTemperatureBias(col);
            case MODE_SUBTERRANEAN -> ContinentRiverNetwork.subterraneanTunnelDensity(seed, x, y, z, col.macro());
            default -> 0.0;
        };
    }

    public ColumnSample sampleColumn(int x, int z) {
        long key = ((long) x << 32) | (z & 0xffffffffL);
        return columnCache.get().computeIfAbsent(key, ignored -> evaluateColumn(x, z));
    }

    private ColumnSample evaluateColumn(double x, double z) {
        ContinentRiverNetwork.MacroSample macro = ContinentRiverNetwork.sample(seed, x, z);
        double c = macro.continent();
        double macroH = evaluateMacroHeight(x, z, macro);

        // Subaerial land mask: strictly 0 across all ocean/deep_ocean columns (c in [-1.05, -0.19)).
        double subaerialMask = c < -1.05
                ? EpicNoiseMath.smoothstep(-c, 1.05, 1.09)
                : EpicNoiseMath.smoothstep(c, -0.19, -0.12);

        double erosionStrength = 0.92 * verticalScale * subaerialMask;
        HydraulicErosionKernel.Result erosion = HydraulicErosionKernel.evaluate(
                seed ^ 0x5EED1234ABCD0001L,
                x, z, macroH,
                this::evaluateMacroHeightFast,
                erosionStrength,
                SEA_LEVEL
        );

        double surfaceY = macroH + erosion.deltaHeight();

        // Multi-scale organic surface relief so beaches, lowlands, and coastal plains never form concentric contour rings.
        double nonRiverMask = 1.0 - EpicNoiseMath.smoothstep(macro.riverChannel(), 0.04, 0.32);
        double inlandReliefMask = (c < -1.05
                ? EpicNoiseMath.smoothstep(-c, 1.06, 1.11)
                : EpicNoiseMath.smoothstep(c, -0.105, 0.02)) * nonRiverMask;

        double mediumUndulation = EpicNoiseMath.fbm2(
                seed ^ 0x3C6EF372FE94F82BL, x * 0.0052, z * 0.0052, 3, 2.04, 0.54)
                * (12.0 + 10.0 * macro.rollingFactor()) * inlandReliefMask;

        double beachRippleMask = (c >= -0.175 && c < -0.10)
                ? EpicNoiseMath.smoothstep(c, -0.175, -0.14) * nonRiverMask
                : 0.0;
        double beachRipple = beachRippleMask > 0.0
                ? EpicNoiseMath.fbm2(seed ^ 0x62A8F19C3D4B7E21L, x * 0.026, z * 0.026, 3, 2.1, 0.55) * 2.2 * beachRippleMask
                : 0.0;

        double localDryMask = subaerialMask * EpicNoiseMath.smoothstep(surfaceY - SEA_LEVEL, -0.5, 4.5) * nonRiverMask;
        double micro = EpicNoiseMath.fbm2(
                seed ^ 0x9981726354453627L, x * 0.021, z * 0.021, 3, 2.08, 0.55)
                * (5.2 + 5.8 * macro.mountainChain()) * localDryMask;

        // Subtle organic seabed variation strictly underwater (stays well below SEA_LEVEL=63).
        double seabedMask = (c >= -1.05 && c < -0.19)
                ? EpicNoiseMath.smoothstep(-c, 0.195, 0.28) * EpicNoiseMath.smoothstep(c, -1.05, -0.98)
                : 0.0;
        double seabedDetail = seabedMask > 0.0
                ? EpicNoiseMath.fbm2(seed ^ 0x4E6D8C2B1A3F5907L, x * 0.012, z * 0.012, 3, 2.02, 0.5) * 3.4 * seabedMask
                : 0.0;

        surfaceY += mediumUndulation + beachRipple + micro + seabedDetail;
        if (c >= -1.05 && c < -0.19) {
            // Hard safety ceiling so seabed noise can never lift an ocean biome column to sea level.
            surfaceY = Math.min(surfaceY, SEA_LEVEL - 3.5);
        } else if (c >= -0.105 && macro.riverChannel() < 0.04) {
            // Keep dry inland plains/swamps reliably above sea level outside carved rivers.
            surfaceY = Math.max(surfaceY, SEA_LEVEL + 1.2);
        }

        if (macro.riverBank() > 0.001) {
            double riverBed = SEA_LEVEL - 4.0 - 5.5 * macro.riverChannel()
                    + EpicNoiseMath.grad2(seed ^ 0x71A2B3C4D5E6F708L, x * 0.03, z * 0.03) * 1.6;
            double bankHeight = EpicNoiseMath.lerp(macro.mountainChain(), SEA_LEVEL + 4.0, SEA_LEVEL + 18.0);
            double canyonFactor = EpicNoiseMath.smoothstep(surfaceY, SEA_LEVEL + 45.0, SEA_LEVEL + 180.0);
            double bankBlend = macro.riverBank() * EpicNoiseMath.lerp(canyonFactor, 0.58, 0.32);
            surfaceY = EpicNoiseMath.lerp(bankBlend, surfaceY, Math.min(surfaceY, bankHeight));
            surfaceY = EpicNoiseMath.lerp(macro.riverChannel(), surfaceY, Math.min(surfaceY, riverBed));
        }

        surfaceY = EpicNoiseMath.clamp(surfaceY, -46.0, 448.0);

        double altPush = EpicNoiseMath.smoothstep(surfaceY, 180.0, 320.0) * 0.52;
        double slopePush = EpicNoiseMath.smoothstep(erosion.slope(), 0.55, 1.45) * 0.25;
        double erosionParam = EpicNoiseMath.clamp(macro.macroErosion() - altPush - slopePush, -0.99, 0.97);

        double cliffWeight = EpicNoiseMath.smoothstep(erosion.slope(), 0.42, 1.35)
                * EpicNoiseMath.smoothstep(surfaceY, SEA_LEVEL + 20.0, SEA_LEVEL + 110.0)
                * (1.0 - EpicNoiseMath.smoothstep(macro.riverChannel(), 0.05, 0.35));

        return new ColumnSample(macro, surfaceY, erosionParam, cliffWeight, erosion.slope());
    }

    private double evaluateMacroHeightFast(double x, double z) {
        return evaluateMacroHeight(x, z, ContinentRiverNetwork.sample(seed, x, z));
    }

    private double evaluateMacroHeight(double x, double z, ContinentRiverNetwork.MacroSample macro) {
        double c = macro.continent();

        // Ocean floor profile aligned with vanilla OverworldBiomeBuilder bands:
        //   deep_ocean: [-1.05, -0.455] -> Y ~ 18..46
        //   ocean:      [-0.455, -0.19] -> Y ~ 46..58.5 (strictly underwater; never exposes dry ocean biomes)
        double oceanDepth;
        if (c < -0.19) {
            double deepShelf = EpicNoiseMath.smootherstep(c, -1.00, -0.455);
            double shallowT = EpicNoiseMath.clamp((c + 0.455) / (0.455 - 0.19), 0.0, 1.0);
            double shallowShelf = shallowT * 0.55 + (shallowT * shallowT * (3.0 - 2.0 * shallowT)) * 0.45;
            double abyssalRidge = EpicNoiseMath.ridged2(
                    seed ^ 0x61C8864680B583EBL, macro.warpedX() * 0.0015, macro.warpedZ() * 0.0015, 3, 2.0, 0.5);
            double deepFloor = EpicNoiseMath.lerp(deepShelf, 18.0, 45.0) + abyssalRidge * 11.0 * (1.0 - deepShelf);
            oceanDepth = c < -0.455 ? deepFloor : EpicNoiseMath.lerp(shallowShelf, 45.0, 58.5);
        } else {
            oceanDepth = 58.5;
        }

        // Mushroom Fields (c < -1.05): rises smoothly out of deep ocean into dry mushroom islands.
        if (c < -1.05) {
            double mushRise = EpicNoiseMath.smootherstep(-c, 1.05, 1.12);
            double mushHills = EpicNoiseMath.fbm2(
                    seed ^ 0x517CC1B727220A95L, x * 0.006, z * 0.006, 3, 2.0, 0.5) * 9.0 * mushRise;
            double mushHeight = 56.0 + mushRise * 24.0 + mushHills;
            return EpicNoiseMath.lerp(mushRise, oceanDepth, mushHeight);
        }

        // Strict guarantee: all ocean & deep_ocean columns (c in [-1.05, -0.19)) stay below sea level.
        if (c <= -0.19) {
            return oceanDepth;
        }

        // Coast [-0.19, -0.11] crosses SEA_LEVEL=63 around c=-0.135 so underwater shallow sand stays submerged and
        // dry sandy beaches stay a gentle 2.5-block shoreline ramp (Y=63..65.5) hugging real water.
        double beachRise = EpicNoiseMath.smoothstep(c, -0.19, -0.11);
        double inlandRise = EpicNoiseMath.smootherstep(c, -0.11, 0.48);
        double coastalPlains = 58.5 + beachRise * 7.2 + inlandRise * 31.0;

        double landFeatureMask = EpicNoiseMath.smoothstep(c, -0.11, 0.01);
        double rolling = macro.rollingFactor() * (24.0 + 34.0 * EpicNoiseMath.smoothstep(c, 0.02, 0.55));

        double plateauShelf = EpicNoiseMath.smoothstep(macro.plateauFactor(), 0.18, 0.65);
        double plateauTier = Math.floor(plateauShelf * 3.0) / 3.0
                + EpicNoiseMath.smoothstep((plateauShelf * 3.0) % 1.0, 0.58, 0.96) / 3.0;
        double plateauLift = plateauTier * 112.0;

        double m = macro.mountainChain();
        double foothillRamp = Math.pow(m, 1.15) * 145.0;
        double alpineSpire = Math.pow(EpicNoiseMath.smoothstep(m, 0.28, 0.98), 1.65) * 205.0;
        double titanMask = EpicNoiseMath.smoothstep(
                EpicNoiseMath.grad2(seed ^ 0xABCDEF0123456789L, macro.warpedX() * 0.00052, macro.warpedZ() * 0.00052),
                0.28, 0.78);
        double titanLift = titanMask * Math.pow(m, 2.0) * 68.0;

        // Oceanic archipelago volcanic relief applies strictly on inland island cores (islandBoost == 0 for c <= -0.10).
        double islandPeak = Math.pow(macro.islandBoost(), 1.35) * 95.0;

        return coastalPlains + landFeatureMask * (rolling + plateauLift + foothillRamp + alpineSpire + titanLift + islandPeak) * verticalScale;
    }

    public double computeTerrainDensity(int x, int y, int z, ColumnSample col) {
        double distFromSurface = col.surfaceY() - y;

        double density;
        if (distFromSurface < -42.0 || distFromSurface > 48.0) {
            density = distFromSurface / 32.0;
        } else {
            double overhang = 0.0;
            if (col.cliffWeight() > 0.01) {
                double n3 = EpicNoiseMath.grad3(seed ^ 0x55AA33CC11EE7799L, x * 0.022, y * 0.042, z * 0.022);
                double strata = Math.sin(y * 0.19 + n3 * 2.1) * 0.35 + n3 * 0.65;
                double envelope = Math.exp(-(distFromSurface * distFromSurface) / (18.0 * 18.0));
                overhang = strata * 9.5 * col.cliffWeight() * envelope;
            }
            // Subtle 3D organic surface articulation on dry inland land breaks up flat 2D isoline steps.
            double c = col.macro().continent();
            double organic3dMask = (c < -1.05
                    ? EpicNoiseMath.smoothstep(-c, 1.07, 1.12)
                    : EpicNoiseMath.smoothstep(c, -0.10, 0.04))
                    * EpicNoiseMath.smoothstep(col.surfaceY() - SEA_LEVEL, 1.0, 9.0)
                    * (1.0 - EpicNoiseMath.smoothstep(col.macro().riverChannel(), 0.05, 0.35));
            double organic3d = 0.0;
            if (organic3dMask > 0.01 && Math.abs(distFromSurface) < 16.0) {
                double n3 = EpicNoiseMath.grad3(seed ^ 0x294B6D8FA1C3E507L, x * 0.036, y * 0.055, z * 0.036);
                double env = Math.exp(-(distFromSurface * distFromSurface) / (7.0 * 7.0));
                organic3d = n3 * 2.2 * organic3dMask * env;
            }
            density = (distFromSurface + overhang + organic3d) / 32.0;
        }

        if (y > 472) {
            double t = EpicNoiseMath.smoothstep(y, 472.0, 511.0);
            density = EpicNoiseMath.lerp(t, density, -1.5);
        }
        if (y < -48) {
            double b = EpicNoiseMath.smoothstep(y, -64.0, -48.0);
            density = EpicNoiseMath.lerp(b, 2.5, density);
        }
        return EpicNoiseMath.clamp(density, -16.0, 16.0);
    }

    public static double computeTemperatureBias(ColumnSample col) {
        double high = EpicNoiseMath.smoothstep(col.surfaceY(), 195.0, 355.0);
        return -0.52 * high;
    }
}
