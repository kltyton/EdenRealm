package com.kltyton.eden_realm.data.worldgen;

import com.kltyton.eden_realm.ERConstants;
import com.kltyton.eden_realm.registry.content.block.ERTerrainBlocks;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.data.worldgen.features.FeatureUtils;
import net.minecraft.data.worldgen.placement.OrePlacements;
import net.minecraft.data.worldgen.placement.PlacementUtils;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.level.biome.BiomeGenerationSettings;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.VerticalAnchor;
import net.minecraft.world.level.levelgen.blockpredicates.BlockPredicate;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.LakeFeature;
import net.minecraft.world.level.levelgen.feature.configurations.MultifaceGrowthConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.SpringConfiguration;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;
import net.minecraft.world.level.levelgen.heightproviders.UniformHeight;
import net.minecraft.world.level.levelgen.heightproviders.VeryBiasedToBottomHeight;
import net.minecraft.world.level.levelgen.placement.BiomeFilter;
import net.minecraft.world.level.levelgen.placement.CountPlacement;
import net.minecraft.world.level.levelgen.placement.EnvironmentScanPlacement;
import net.minecraft.world.level.levelgen.placement.HeightRangePlacement;
import net.minecraft.world.level.levelgen.placement.InSquarePlacement;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.placement.RarityFilter;
import net.minecraft.world.level.levelgen.placement.SurfaceRelativeThresholdFilter;
import net.minecraft.world.level.material.Fluids;

/** Mainland versions of vanilla features whose stone contracts are block-specific. */
final class MainlandSubsurfaceWorldgen {
    private static final ResourceKey<ConfiguredFeature<?, ?>> LAVA_LAKE = configured("mainland_lava_lake");
    private static final ResourceKey<ConfiguredFeature<?, ?>> WATER_SPRING = configured("mainland_water_spring");
    private static final ResourceKey<ConfiguredFeature<?, ?>> LAVA_SPRING = configured("mainland_lava_spring");
    private static final ResourceKey<ConfiguredFeature<?, ?>> GLOW_LICHEN = configured("mainland_glow_lichen");
    private static final ResourceKey<PlacedFeature> LAVA_LAKE_PLACED = placed("mainland_lava_lake");
    private static final ResourceKey<PlacedFeature> WATER_SPRING_PLACED = placed("mainland_water_spring");
    private static final ResourceKey<PlacedFeature> LAVA_SPRING_PLACED = placed("mainland_lava_spring");
    private static final ResourceKey<PlacedFeature> GLOW_LICHEN_PLACED = placed("mainland_glow_lichen");

    private MainlandSubsurfaceWorldgen() { }

    static void configuredFeatures(BootstrapContext<ConfiguredFeature<?, ?>> context) {
        Block rawRock = ERTerrainBlocks.RAW_ROCK.get();
        FeatureUtils.register(context, LAVA_LAKE, Feature.LAKE, new LakeFeature.Configuration(
                BlockStateProvider.simple(Blocks.LAVA), BlockStateProvider.simple(rawRock),
                BlockPredicate.alwaysTrue(), BlockPredicate.not(BlockPredicate.matchesTag(BlockTags.FEATURES_CANNOT_REPLACE)),
                BlockPredicate.not(BlockPredicate.matchesTag(BlockTags.LAVA_POOL_STONE_CANNOT_REPLACE))));
        FeatureUtils.register(context, LAVA_SPRING, Feature.SPRING, new SpringConfiguration(
                Fluids.LAVA.defaultFluidState(), true, 4, 1,
                HolderSet.direct(Block::builtInRegistryHolder, Blocks.STONE, Blocks.GRANITE, Blocks.DIORITE,
                        Blocks.ANDESITE, Blocks.DEEPSLATE, Blocks.TUFF, Blocks.CALCITE, Blocks.DIRT, rawRock)));
        FeatureUtils.register(context, WATER_SPRING, Feature.SPRING, new SpringConfiguration(
                Fluids.WATER.defaultFluidState(), true, 4, 1,
                HolderSet.direct(Block::builtInRegistryHolder, Blocks.STONE, Blocks.GRANITE, Blocks.DIORITE,
                        Blocks.ANDESITE, Blocks.DEEPSLATE, Blocks.TUFF, Blocks.CALCITE, Blocks.DIRT,
                        Blocks.SNOW_BLOCK, Blocks.POWDER_SNOW, Blocks.PACKED_ICE, rawRock)));
        FeatureUtils.register(context, GLOW_LICHEN, Feature.MULTIFACE_GROWTH, new MultifaceGrowthConfiguration(
                Blocks.GLOW_LICHEN, 20, false, true, true, 0.5F,
                HolderSet.direct(Block::builtInRegistryHolder, Blocks.STONE, Blocks.ANDESITE, Blocks.DIORITE,
                        Blocks.GRANITE, Blocks.DRIPSTONE_BLOCK, Blocks.CALCITE, Blocks.TUFF, Blocks.DEEPSLATE,
                        Blocks.SULFUR, Blocks.CINNABAR, rawRock)));
    }

    static void placedFeatures(BootstrapContext<PlacedFeature> context) {
        var features = context.lookup(Registries.CONFIGURED_FEATURE);
        PlacementUtils.register(context, LAVA_LAKE_PLACED, features.getOrThrow(LAVA_LAKE),
                RarityFilter.onAverageOnceEvery(9), InSquarePlacement.spread(),
                HeightRangePlacement.of(UniformHeight.of(VerticalAnchor.absolute(0), VerticalAnchor.top())),
                EnvironmentScanPlacement.scanningFor(Direction.DOWN,
                        BlockPredicate.allOf(BlockPredicate.not(BlockPredicate.ONLY_IN_AIR_PREDICATE),
                                BlockPredicate.insideWorld(new BlockPos(0, -5, 0))), 32),
                SurfaceRelativeThresholdFilter.of(Heightmap.Types.OCEAN_FLOOR_WG, Integer.MIN_VALUE, -5),
                BiomeFilter.biome());
        PlacementUtils.register(context, LAVA_SPRING_PLACED, features.getOrThrow(LAVA_SPRING),
                CountPlacement.of(20), InSquarePlacement.spread(),
                HeightRangePlacement.of(VeryBiasedToBottomHeight.of(VerticalAnchor.bottom(), VerticalAnchor.belowTop(8), 8)),
                BiomeFilter.biome());
        PlacementUtils.register(context, WATER_SPRING_PLACED, features.getOrThrow(WATER_SPRING),
                CountPlacement.of(25), InSquarePlacement.spread(),
                HeightRangePlacement.uniform(VerticalAnchor.bottom(), VerticalAnchor.absolute(192)),
                BiomeFilter.biome());
        PlacementUtils.register(context, GLOW_LICHEN_PLACED, features.getOrThrow(GLOW_LICHEN),
                CountPlacement.of(UniformInt.of(104, 157)), PlacementUtils.RANGE_BOTTOM_TO_MAX_TERRAIN_HEIGHT,
                InSquarePlacement.spread(),
                SurfaceRelativeThresholdFilter.of(Heightmap.Types.OCEAN_FLOOR_WG, Integer.MIN_VALUE, -13),
                BiomeFilter.biome());
    }

    static void addToBiome(BiomeGenerationSettings.Builder generation) {
        generation.addFeature(GenerationStep.Decoration.LAKES, LAVA_LAKE_PLACED);
        for (ResourceKey<PlacedFeature> ore : List.of(
                OrePlacements.ORE_DIRT, OrePlacements.ORE_GRAVEL,
                OrePlacements.ORE_GRANITE_UPPER, OrePlacements.ORE_GRANITE_LOWER,
                OrePlacements.ORE_DIORITE_UPPER, OrePlacements.ORE_DIORITE_LOWER,
                OrePlacements.ORE_ANDESITE_UPPER, OrePlacements.ORE_ANDESITE_LOWER, OrePlacements.ORE_TUFF)) {
            generation.addFeature(GenerationStep.Decoration.UNDERGROUND_ORES, ore);
        }
        generation.addFeature(GenerationStep.Decoration.VEGETAL_DECORATION, GLOW_LICHEN_PLACED);
        generation.addFeature(GenerationStep.Decoration.FLUID_SPRINGS, WATER_SPRING_PLACED);
        generation.addFeature(GenerationStep.Decoration.FLUID_SPRINGS, LAVA_SPRING_PLACED);
    }

    private static ResourceKey<ConfiguredFeature<?, ?>> configured(String name) {
        return ResourceKey.create(Registries.CONFIGURED_FEATURE, ERConstants.id(name));
    }

    private static ResourceKey<PlacedFeature> placed(String name) {
        return ResourceKey.create(Registries.PLACED_FEATURE, ERConstants.id(name));
    }
}
