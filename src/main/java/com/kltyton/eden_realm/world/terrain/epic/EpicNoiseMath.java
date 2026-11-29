package com.kltyton.eden_realm.world.terrain.epic;

import net.minecraft.world.level.levelgen.DensityFunction.NoiseHolder;

/**
 * Allocation-free deterministic noise, domain-warp, ridged multifractal, and weathering primitives
 * shared across Overworld, Eden Mainland, and Eden Sky Layer terrain generators.
 */
public final class EpicNoiseMath {
    private static final double SQRT2 = 1.4142135623730951;
    private static final long GOLDEN_GAMMA = 0x9E3779B97F4A7C15L;

    private EpicNoiseMath() {
    }

    /**
     * Derives a stable 64-bit world seed fingerprint from a bound {@link NoiseHolder}.
     * Falls back to a deterministic constant when evaluated outside a seeded RandomState (e.g. datagen).
     */
    public static long seedFingerprint(NoiseHolder holder, long salt) {
        if (holder == null || holder.noise() == null) {
            return mix64(0x6A09E667F3BCC909L ^ salt);
        }
        long h = salt ^ 0xBB67AE8584CAA73BL;
        h = mix64(h ^ Double.doubleToLongBits(holder.getValue(17.25, 3.5, -29.75)));
        h = mix64(h ^ Double.doubleToLongBits(holder.getValue(-113.5, 11.25, 83.125)));
        h = mix64(h ^ Double.doubleToLongBits(holder.getValue(401.75, -7.5, 211.625)));
        return h;
    }

    public static long mix64(long z) {
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }

    public static double unit(long hash) {
        return (hash >>> 11) * 0x1.0p-53;
    }

    public static double clamp(double value, double min, double max) {
        return value < min ? min : (Math.min(value, max));
    }

    public static double lerp(double t, double a, double b) {
        return a + (b - a) * t;
    }

    public static double smoothstep(double value, double edge0, double edge1) {
        double t = clamp((value - edge0) / (edge1 - edge0), 0.0, 1.0);
        return t * t * (3.0 - 2.0 * t);
    }

    public static double smootherstep(double value, double edge0, double edge1) {
        double t = clamp((value - edge0) / (edge1 - edge0), 0.0, 1.0);
        return t * t * t * (t * (t * 6.0 - 15.0) + 10.0);
    }

    /** Polynomial smooth minimum for natural valley/ridge junctions. */
    public static double smoothMin(double a, double b, double k) {
        if (k <= 0.0) return Math.min(a, b);
        double h = clamp(0.5 + 0.5 * (b - a) / k, 0.0, 1.0);
        return lerp(h, b, a) - k * h * (1.0 - h);
    }

    /** Polynomial smooth maximum for blending overlapping mountain massifs. */
    public static double smoothMax(double a, double b, double k) {
        return -smoothMin(-a, -b, k);
    }

    /** Fast 2D gradient noise in [-1, 1] using quintic fade. */
    public static double grad2(long seed, double x, double z) {
        int ix = (int) Math.floor(x);
        int iz = (int) Math.floor(z);
        double fx = x - ix;
        double fz = z - iz;
        double ux = fx * fx * fx * (fx * (fx * 6.0 - 15.0) + 10.0);
        double uz = fz * fz * fz * (fz * (fz * 6.0 - 15.0) + 10.0);

        double n00 = dot2(hash2(seed, ix, iz), fx, fz);
        double n10 = dot2(hash2(seed, ix + 1, iz), fx - 1.0, fz);
        double n01 = dot2(hash2(seed, ix, iz + 1), fx, fz - 1.0);
        double n11 = dot2(hash2(seed, ix + 1, iz + 1), fx - 1.0, fz - 1.0);

        double nx0 = n00 + ux * (n10 - n00);
        double nx1 = n01 + ux * (n11 - n01);
        return clamp((nx0 + uz * (nx1 - nx0)) * SQRT2, -1.0, 1.0);
    }

    /** Fast 3D gradient noise in [-1, 1] for cliff overhangs, strata, and cave tunnels. */
    public static double grad3(long seed, double x, double y, double z) {
        int ix = (int) Math.floor(x);
        int iy = (int) Math.floor(y);
        int iz = (int) Math.floor(z);
        double fx = x - ix;
        double fy = y - iy;
        double fz = z - iz;
        double ux = fx * fx * fx * (fx * (fx * 6.0 - 15.0) + 10.0);
        double uy = fy * fy * fy * (fy * (fy * 6.0 - 15.0) + 10.0);
        double uz = fz * fz * fz * (fz * (fz * 6.0 - 15.0) + 10.0);

        double n000 = dot3(hash3(seed, ix, iy, iz), fx, fy, fz);
        double n100 = dot3(hash3(seed, ix + 1, iy, iz), fx - 1.0, fy, fz);
        double n010 = dot3(hash3(seed, ix, iy + 1, iz), fx, fy - 1.0, fz);
        double n110 = dot3(hash3(seed, ix + 1, iy + 1, iz), fx - 1.0, fy - 1.0, fz);
        double n001 = dot3(hash3(seed, ix, iy, iz + 1), fx, fy, fz - 1.0);
        double n101 = dot3(hash3(seed, ix + 1, iy, iz + 1), fx - 1.0, fy, fz - 1.0);
        double n011 = dot3(hash3(seed, ix, iy + 1, iz + 1), fx, fy - 1.0, fz - 1.0);
        double n111 = dot3(hash3(seed, ix + 1, iy + 1, iz + 1), fx - 1.0, fy - 1.0, fz - 1.0);

        double x00 = n000 + ux * (n100 - n000);
        double x10 = n010 + ux * (n110 - n010);
        double x01 = n001 + ux * (n101 - n001);
        double x11 = n011 + ux * (n111 - n011);
        double y0 = x00 + uy * (x10 - x00);
        double y1 = x01 + uy * (x11 - x01);
        return clamp((y0 + uz * (y1 - y0)) * 1.15, -1.0, 1.0);
    }

    /** Multi-octave 2D fBm normalized to approximately [-1, 1]. */
    public static double fbm2(long seed, double x, double z, int octaves, double lacunarity, double gain) {
        double sum = 0.0;
        double amp = 1.0;
        double freq = 1.0;
        double norm = 0.0;
        long s = seed;
        for (int i = 0; i < octaves; i++) {
            sum += grad2(s, x * freq, z * freq) * amp;
            norm += amp;
            amp *= gain;
            freq *= lacunarity;
            s = mix64(s + GOLDEN_GAMMA);
        }
        return norm == 0.0 ? 0.0 : sum / norm;
    }

    /**
     * Ridged multifractal in [0, 1] inspired by Tectonic / NeoTerraForged alpine ranges.
     * Higher octaves are weighted by previous ridge sharpness so crests remain crisp while valleys stay clean.
     */
    public static double ridged2(long seed, double x, double z, int octaves, double lacunarity, double gain) {
        double sum = 0.0;
        double amp = 0.5;
        double freq = 1.0;
        double weight = 1.0;
        double norm = 0.0;
        long s = seed;
        for (int i = 0; i < octaves; i++) {
            double n = 1.0 - Math.abs(grad2(s, x * freq, z * freq));
            n = n * n * weight;
            weight = clamp(n * 1.85, 0.15, 1.0);
            sum += n * amp;
            norm += amp;
            amp *= gain;
            freq *= lacunarity;
            s = mix64(s + GOLDEN_GAMMA);
        }
        return norm == 0.0 ? 0.0 : clamp(sum / norm, 0.0, 1.0);
    }

    /** Billow / rolling landform noise in [0, 1]. */
    public static double billow2(long seed, double x, double z, int octaves) {
        double sum = 0.0;
        double amp = 1.0;
        double freq = 1.0;
        double norm = 0.0;
        long s = seed;
        for (int i = 0; i < octaves; i++) {
            sum += Math.abs(grad2(s, x * freq, z * freq)) * amp;
            norm += amp;
            amp *= 0.5;
            freq *= 2.03;
            s = mix64(s + GOLDEN_GAMMA);
        }
        return norm == 0.0 ? 0.0 : clamp(sum / norm, 0.0, 1.0);
    }

    /**
     * Tectonic-style sharp rock weathering factor in [0, 1].
     * Produces fractured ridges and eroded chutes on steep alpine rock.
     */
    public static double weathering(long seed, double x, double z, double scale) {
        double raw = Math.abs(grad2(seed, x * scale, z * scale));
        double secondary = Math.abs(grad2(mix64(seed + 131L), x * scale * 2.15, z * scale * 2.15));
        double combined = raw * 0.7 + secondary * 0.3;
        return 1.0 - smoothstep(combined, 0.03, 0.65);
    }

    /** Computes domain-warped X coordinate using two-stage tectonic flow warp. */
    public static double warpX(long seed, double x, double z, double coarseScale, double coarseAmp,
                               double fineScale, double fineAmp) {
        double wx = fbm2(seed, x * coarseScale, z * coarseScale, 2, 2.05, 0.5) * coarseAmp;
        if (fineAmp != 0.0) {
            wx += grad2(mix64(seed + 37L), (x + wx) * fineScale, z * fineScale) * fineAmp;
        }
        return x + wx;
    }

    /** Computes domain-warped Z coordinate paired with {@link #warpX}. */
    public static double warpZ(long seed, double x, double z, double coarseScale, double coarseAmp,
                               double fineScale, double fineAmp) {
        long s2 = mix64(seed + 0x517CC1B727220A95L);
        double wz = fbm2(s2, x * coarseScale + 19.3, z * coarseScale - 41.7, 2, 2.05, 0.5) * coarseAmp;
        if (fineAmp != 0.0) {
            wz += grad2(mix64(s2 + 59L), x * fineScale - 7.1, (z + wz) * fineScale + 13.4) * fineAmp;
        }
        return z + wz;
    }

    private static long hash2(long seed, int x, int z) {
        long h = seed ^ (x * 0x9E3779B97F4A7C15L) ^ (z * 0xC2B2AE3D27D4EB4FL);
        return mix64(h);
    }

    private static long hash3(long seed, int x, int y, int z) {
        long h = seed ^ (x * 0x9E3779B97F4A7C15L) ^ (y * 0xD6E8FEB86659FD93L) ^ (z * 0xC2B2AE3D27D4EB4FL);
        return mix64(h);
    }

    private static double dot2(long hash, double dx, double dz) {
        return switch ((int) (hash & 7L)) {
            case 0 -> dx + dz;
            case 1 -> -dx + dz;
            case 2 -> dx - dz;
            case 3 -> -dx - dz;
            case 4 -> dx * SQRT2;
            case 5 -> -dx * SQRT2;
            case 6 -> dz * SQRT2;
            default -> -dz * SQRT2;
        };
    }

    private static double dot3(long hash, double dx, double dy, double dz) {
        return switch ((int) (hash & 15L)) {
            case 0, 12 -> dx + dy;
            case 1, 13 -> -dx + dy;
            case 2 -> dx - dy;
            case 3 -> -dx - dy;
            case 4 -> dx + dz;
            case 5 -> -dx + dz;
            case 6 -> dx - dz;
            case 7 -> -dx - dz;
            case 8 -> dy + dz;
            case 9, 14 -> -dy + dz;
            case 10 -> dy - dz;
            case 11, 15 -> -dy - dz;
            default -> 0.0;
        };
    }
}
