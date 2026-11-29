package com.kltyton.eden_realm.world.terrain.epic;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;

/**
 * DensityFunction adapter for {@link EpicOverworldTerrain} registered as {@code eden_realm:epic_overworld}.
 */
public final class EpicOverworldDensity implements DensityFunction.SimpleFunction {
    public static final int MIN_Y = EpicOverworldTerrain.MIN_Y;
    public static final int HEIGHT = EpicOverworldTerrain.HEIGHT;
    public static final int MAX_Y = EpicOverworldTerrain.MAX_Y;
    public static final int SEA_LEVEL = EpicOverworldTerrain.SEA_LEVEL;

    public static final int MODE_CONTINENTS = EpicOverworldTerrain.MODE_CONTINENTS;
    public static final int MODE_EROSION = EpicOverworldTerrain.MODE_EROSION;
    public static final int MODE_RIDGES = EpicOverworldTerrain.MODE_RIDGES;
    public static final int MODE_DEPTH = EpicOverworldTerrain.MODE_DEPTH;
    public static final int MODE_SURFACE_Y = EpicOverworldTerrain.MODE_SURFACE_Y;
    public static final int MODE_TERRAIN_DENSITY = EpicOverworldTerrain.MODE_TERRAIN_DENSITY;
    public static final int MODE_TEMPERATURE_BIAS = EpicOverworldTerrain.MODE_TEMPERATURE_BIAS;
    public static final int MODE_SUBTERRANEAN = EpicOverworldTerrain.MODE_SUBTERRANEAN;

    private static final MapCodec<EpicOverworldDensity> DATA_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            NoiseHolder.CODEC.fieldOf("seed_noise").forGetter(d -> d.seedNoise),
            Codec.intRange(MODE_CONTINENTS, MODE_SUBTERRANEAN).fieldOf("mode").forGetter(d -> d.mode),
            Codec.doubleRange(0.5, 2.0).optionalFieldOf("vertical_scale", 1.0).forGetter(d -> d.verticalScale)
    ).apply(instance, EpicOverworldDensity::new));
    public static final KeyDispatchDataCodec<EpicOverworldDensity> CODEC = KeyDispatchDataCodec.of(DATA_CODEC);

    private final NoiseHolder seedNoise;
    private final int mode;
    private final double verticalScale;
    private final EpicOverworldTerrain kernel;

    public EpicOverworldDensity(NoiseHolder seedNoise, int mode, double verticalScale) {
        this.seedNoise = seedNoise;
        this.mode = mode;
        this.verticalScale = verticalScale;
        long seed = EpicNoiseMath.seedFingerprint(seedNoise, 0x4544454E5F4F5731L);
        this.kernel = new EpicOverworldTerrain(seed, verticalScale);
    }

    public EpicOverworldDensity(NoiseHolder seedNoise, int mode) {
        this(seedNoise, mode, 1.0);
    }

    @Override
    public double compute(FunctionContext context) {
        return kernel.evaluateChannel(mode, context.blockX(), context.blockY(), context.blockZ());
    }

    @Override
    public DensityFunction mapChildren(Visitor visitor) {
        NoiseHolder mapped = visitor.visitNoise(seedNoise);
        return mapped == seedNoise ? this : new EpicOverworldDensity(mapped, mode, verticalScale);
    }

    @Override
    public double minValue() {
        return switch (mode) {
            case MODE_CONTINENTS -> -1.2;
            case MODE_EROSION, MODE_RIDGES -> -1.0;
            case MODE_DEPTH -> -2.5;
            case MODE_SURFACE_Y -> -64.0;
            case MODE_TEMPERATURE_BIAS -> -0.6;
            case MODE_SUBTERRANEAN -> -4.0;
            default -> -16.0;
        };
    }

    @Override
    public double maxValue() {
        return switch (mode) {
            case MODE_CONTINENTS, MODE_EROSION, MODE_RIDGES -> 1.0;
            case MODE_DEPTH -> 2.5;
            case MODE_SURFACE_Y -> 460.0;
            case MODE_TEMPERATURE_BIAS -> 0.0;
            case MODE_SUBTERRANEAN -> 4.0;
            default -> 16.0;
        };
    }

    @Override
    public KeyDispatchDataCodec<? extends DensityFunction> codec() {
        return CODEC;
    }
}
