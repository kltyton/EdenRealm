package com.kltyton.eden_realm.data.worldgen;

import net.minecraft.core.RegistrySetBuilder;
import net.minecraft.core.registries.Registries;

public final class ERWorldgenProvider {
    public static final RegistrySetBuilder REGISTRIES = new RegistrySetBuilder()
            .add(Registries.DIMENSION_TYPE, context -> {
                EpicOverworldWorldgen.dimensionTypes(context);
                IcyBiomeWorldgen.dimensionTypes(context);
                SkyBiomeWorldgen.dimensionTypes(context);
            })
            .add(Registries.CONFIGURED_FEATURE, context -> {
                MainlandSubsurfaceWorldgen.configuredFeatures(context);
                IcyBiomeWorldgen.configuredFeatures(context);
                SkyBiomeWorldgen.configuredFeatures(context);
                TreeWorldgen.configuredFeatures(context);
            })
            .add(Registries.PLACED_FEATURE, context -> {
                MainlandSubsurfaceWorldgen.placedFeatures(context);
                IcyBiomeWorldgen.placedFeatures(context);
                SkyBiomeWorldgen.placedFeatures(context);
                TreeWorldgen.placedFeatures(context);
            })
            .add(Registries.BIOME, context -> {
                IcyBiomeWorldgen.biomes(context);
                SkyBiomeWorldgen.biomes(context);
            })
            .add(Registries.NOISE_SETTINGS, context -> {
                EpicOverworldWorldgen.noiseSettings(context);
                IcyBiomeWorldgen.noiseSettings(context);
                SkyBiomeWorldgen.noiseSettings(context);
            })
            .add(Registries.LEVEL_STEM, context -> {
                IcyBiomeWorldgen.dimensions(context);
                SkyBiomeWorldgen.dimensions(context);
            })
            .add(Registries.WORLD_PRESET, EpicOverworldWorldgen::worldPresets);

    private ERWorldgenProvider() {
    }
}
