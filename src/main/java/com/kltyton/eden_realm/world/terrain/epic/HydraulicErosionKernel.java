package com.kltyton.eden_realm.world.terrain.epic;

/**
 * Multi-scale gradient-driven hydraulic and thermal erosion approximation inspired by
 * EpicTerrain's finite-difference water-erosion fields and NeoTerraForged's slope/sediment filters.
 *
 * <p>Evaluates macroscopic height gradients at rotated stencils to avoid axis-aligned artifacts,
 * carving dendritic mountain gullies on steep flanks while smoothing talus aprons at foothills.</p>
 */
public final class HydraulicErosionKernel {
    @FunctionalInterface
    public interface HeightField {
        double evaluate(double x, double z);
    }

    public record Result(double deltaHeight, double slope, double erosionStrength, double sediment) {
    }

    // Slightly rotated basis (cos/sin ~22 deg) prevents cardinal-axis gully banding.
    private static final double COS_A = 0.9271838545667874;
    private static final double SIN_A = 0.374606593415912;

    private HydraulicErosionKernel() {
    }

    /**
     * Computes erosion displacement for a macro height field.
     *
     * @param seed       world-bound seed
     * @param x          world X
     * @param z          world Z
     * @param baseHeight precomputed macro height at (x, z)
     * @param field      macro height evaluator (should be fast and smooth)
     * @param strength   overall amplitude multiplier (1.0 for Overworld, 0.7..1.2 for custom dimensions)
     * @param seaLevel   reference water level below which subaerial erosion attenuates
     */
    public static Result evaluate(long seed, double x, double z, double baseHeight,
                                  HeightField field, double strength, double seaLevel) {
        if (strength <= 0.0) {
            return new Result(0.0, 0.0, 0.0, 0.0);
        }
        // Coarse stencil (36 blocks) captures valley slope & concave catchment curvature.
        double hC = baseHeight;
        double d1 = 36.0;
        double dx1 = COS_A * d1;
        double dz1 = SIN_A * d1;
        double hPx = field.evaluate(x + dx1, z + dz1);
        double hNx = field.evaluate(x - dx1, z - dz1);
        double hPz = field.evaluate(x - dz1, z + dx1);
        double hNz = field.evaluate(x + dz1, z - dx1);

        double gradU1 = (hPx - hNx) / (2.0 * d1);
        double gradV1 = (hPz - hNz) / (2.0 * d1);
        double coarseSlope = Math.hypot(gradU1, gradV1);
        double laplacian = ((hPx + hNx + hPz + hNz) * 0.25 - hC) / d1; // >0 concave valley, <0 convex ridge

        // Medium stencil (14 blocks) captures steep ridge flanks and cliff shoulders.
        double d2 = 14.0;
        double dx2 = COS_A * d2;
        double dz2 = SIN_A * d2;
        double mPx = field.evaluate(x + dx2, z + dz2);
        double mNx = field.evaluate(x - dx2, z - dz2);
        double mPz = field.evaluate(x - dz2, z + dx2);
        double mNz = field.evaluate(x + dz2, z - dx2);
        double gradU2 = (mPx - mNx) / (2.0 * d2);
        double gradV2 = (mPz - mNz) / (2.0 * d2);
        double medSlope = Math.hypot(gradU2, gradV2);

        double slope = Math.max(coarseSlope * 0.85, medSlope);
        double aboveSea = EpicNoiseMath.smoothstep(baseHeight - seaLevel, -6.0, 26.0);
        double alpineFactor = EpicNoiseMath.smoothstep(baseHeight - seaLevel, 32.0, 190.0);

        // Direction perpendicular to steepest descent gives contour-crossing gully alignment.
        double invLen = medSlope > 1.0e-5 ? 1.0 / medSlope : 0.0;
        double dirX = (gradU2 * COS_A - gradV2 * SIN_A) * invLen;
        double dirZ = (gradU2 * SIN_A + gradV2 * COS_A) * invLen;

        // Flow-aligned coordinate warping creates natural branching mountain rills & chutes.
        double flowShift = 18.0 * EpicNoiseMath.clamp(slope * 1.4, 0.0, 1.0);
        double ex = x + dirX * flowShift;
        double ez = z + dirZ * flowShift;

        // Primary dendritic gully carving (strongest on mid-to-steep mountain flanks).
        double slopeWindow = EpicNoiseMath.smoothstep(slope, 0.14, 0.52)
                * (1.0 - 0.35 * EpicNoiseMath.smoothstep(slope, 1.4, 2.6));
        double gullyPrimary = 1.0 - Math.abs(EpicNoiseMath.grad2(seed ^ 0x1A2B3C4D5E6F7081L, ex * 0.0115, ez * 0.0115));
        double gullyBranch = 1.0 - Math.abs(EpicNoiseMath.grad2(seed ^ 0x2F3E4D5C6B7A8990L,
                ex * 0.028 + gullyPrimary * 1.25, ez * 0.028 - gullyPrimary * 1.25));
        double gullyMask = Math.pow(gullyPrimary, 2.2) * 0.65 + Math.pow(gullyBranch, 2.4) * 0.35;

        double carvingDepth = (10.0 + 28.0 * alpineFactor) * slopeWindow * aboveSea * gullyMask;

        // Secondary tectonic rock strata / wind-carved ribs on high crags.
        double weather = EpicNoiseMath.weathering(seed ^ 0x4C5D6E7F8091A2B3L, x, z, 0.019);
        double cliffRibs = (weather - 0.45) * (6.0 + 12.0 * alpineFactor)
                * EpicNoiseMath.smoothstep(slope, 0.45, 1.25) * aboveSea;

        // Thermal talus / alluvial deposition inside concave foothills & valley floors.
        double concavity = EpicNoiseMath.smoothstep(laplacian, 0.04, 0.55);
        double gentleMask = 1.0 - EpicNoiseMath.smoothstep(slope, 0.35, 1.15);
        double sediment = concavity * gentleMask * aboveSea;
        double deposition = sediment * (5.0 + 12.0 * EpicNoiseMath.clamp(coarseSlope * 1.6, 0.0, 1.0));

        // Subtle stepped sedimentary strata terraces on broad mid-altitude slopes.
        double terraceMask = EpicNoiseMath.smoothstep(baseHeight - seaLevel, 25.0, 120.0)
                * (1.0 - alpineFactor * 0.7) * EpicNoiseMath.smoothstep(slope, 0.18, 0.65);
        double strataWave = Math.sin(baseHeight * 0.24 + EpicNoiseMath.grad2(seed ^ 0x7711223344556677L, x * 0.008, z * 0.008) * 2.2);
        double strataDelta = strataWave * 1.8 * terraceMask;

        double delta = (deposition - carvingDepth + cliffRibs + strataDelta) * strength;
        double erosionStrength = EpicNoiseMath.clamp(slopeWindow * gullyMask * aboveSea, 0.0, 1.0);
        return new Result(delta, slope, erosionStrength, sediment);
    }

    /**
     * Lightweight erosion detail term for high-throughput or island surface relief
     * where a full multi-stencil evaluation is unnecessary.
     */
    public static double lightSurfaceErosion(long seed, double x, double z, double slopeHint, double amplitude) {
        double g1 = 1.0 - Math.abs(EpicNoiseMath.grad2(seed ^ 0x33445566778899AAL, x * 0.018, z * 0.018));
        double g2 = 1.0 - Math.abs(EpicNoiseMath.grad2(seed ^ 0x9988776655443322L, x * 0.041, z * 0.041));
        double rills = Math.pow(g1, 2.0) * 0.68 + Math.pow(g2, 2.2) * 0.32;
        return (0.35 - rills) * amplitude * EpicNoiseMath.clamp(slopeHint, 0.0, 1.0);
    }
}
