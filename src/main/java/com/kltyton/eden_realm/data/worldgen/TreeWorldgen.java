package com.kltyton.eden_realm.data.worldgen;

import com.kltyton.eden_realm.common.block.tree.ERWoodSet;
import com.kltyton.eden_realm.registry.ERBlocks;
import com.kltyton.eden_realm.registry.ERFeatures;
import com.kltyton.eden_realm.registry.content.block.ERHarvestBlocks;
import com.kltyton.eden_realm.registry.content.block.ERTerrainBlocks;
import com.kltyton.eden_realm.world.tree.EdenTrees;
import com.kltyton.eden_realm.world.tree.TreeSpecies;
import java.util.Set;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import com.kltyton.eden_realm.ERConstants;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.data.worldgen.features.FeatureUtils;
import net.minecraft.data.worldgen.placement.PlacementUtils;
import net.minecraft.util.random.WeightedList;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.biome.BiomeGenerationSettings;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration;
import net.minecraft.world.level.levelgen.feature.featuresize.TwoLayersFeatureSize;
import net.minecraft.world.level.levelgen.feature.foliageplacers.BlobFoliagePlacer;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;
import net.minecraft.world.level.levelgen.feature.stateproviders.WeightedStateProvider;
import net.minecraft.world.level.levelgen.feature.trunkplacers.StraightTrunkPlacer;
import net.minecraft.world.level.levelgen.placement.BiomeFilter;
import net.minecraft.world.level.levelgen.placement.InSquarePlacement;
import net.minecraft.world.level.levelgen.placement.NoiseThresholdCountPlacement;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;

public final class TreeWorldgen {
    private static final ResourceKey<ConfiguredFeature<?, ?>> NATURAL_SILVER_FROST_FIR = ResourceKey.create(
            Registries.CONFIGURED_FEATURE, ERConstants.id("natural_silver_frost_fir"));
    private static final ResourceKey<ConfiguredFeature<?, ?>> NATURAL_STARSHINE = ResourceKey.create(
            Registries.CONFIGURED_FEATURE, ERConstants.id("natural_starshine"));
    private static final Set<String> SILVER_FROST_BIOMES = Set.of("silver_frost_hills", "frost_stream_valley",
            "silver_frost_lakeshore", "frost_rock_plateau", "snow_ridge_valley", "silver_frost_basin");
    private static final Set<String> STARSHINE_BIOMES = Set.of("cloud_sea_flatlands", "star_stream_plateau",
            "sky_mirror_lake", "cloud_island_chain");
    private TreeWorldgen() { }

    static void addBiomeTrees(BiomeGenerationSettings.Builder generation, String biome) {
        if (SILVER_FROST_BIOMES.contains(biome)) {
            generation.addFeature(GenerationStep.Decoration.VEGETAL_DECORATION, EdenTrees.placed(ERWoodSet.SILVER_FROST_FIR));
        } else if (STARSHINE_BIOMES.contains(biome)) {
            generation.addFeature(GenerationStep.Decoration.VEGETAL_DECORATION, EdenTrees.placed(ERWoodSet.STARSHINE));
        }
    }

    static void configuredFeatures(BootstrapContext<ConfiguredFeature<?, ?>> context) {
        for (ERWoodSet wood : ERWoodSet.values()) {
            if (wood == ERWoodSet.ICE_CRYSTAL_PINE) continue;
            int minimumHeight = TreeSpecies.minimumHeight(wood, 0);
            int maximumHeight = TreeSpecies.maximumHeight(wood, 0);
            var config = configuration(wood, minimumHeight, maximumHeight);
            FeatureUtils.register(context, EdenTrees.configured(wood), ERFeatures.tree(wood).get(), config);
            if (wood == ERWoodSet.SILVER_FROST_FIR) {
                FeatureUtils.register(context, NATURAL_SILVER_FROST_FIR, ERFeatures.NATURAL_SILVER_FROST_FIR.get(), config);
            } else if (wood == ERWoodSet.STARSHINE) {
                FeatureUtils.register(context, NATURAL_STARSHINE, ERFeatures.NATURAL_STARSHINE.get(), config);
            }
            for (int variant = 1; variant < TreeSpecies.variantCount(wood); variant++) {
                var variantConfig = configuration(wood, TreeSpecies.minimumHeight(wood, variant),
                        TreeSpecies.maximumHeight(wood, variant));
                FeatureUtils.register(context, EdenTrees.configured(wood, variant), ERFeatures.tree(wood, variant).get(), variantConfig);
            }
        }
    }

    private static TreeConfiguration configuration(ERWoodSet wood, int minimumHeight, int maximumHeight) {
        var blocks = ERBlocks.woodBlocks(wood);
        int canopyHeight = 6;
        return new TreeConfiguration.TreeConfigurationBuilder(
                BlockStateProvider.simple(blocks.log().get()),
                new StraightTrunkPlacer(minimumHeight - canopyHeight, maximumHeight - minimumHeight, 0),
                foliage(wood), new BlobFoliagePlacer(ConstantInt.of(2), ConstantInt.of(0), canopyHeight),
                new TwoLayersFeatureSize(2, 0, 2), BlockStateProvider.simple(ERTerrainBlocks.EDEN_DIRT.get()))
                .ignoreVines().build();
    }

    private static BlockStateProvider foliage(ERWoodSet wood) {
        BlockState base = ERBlocks.woodBlocks(wood).leaves().get().defaultBlockState();
        if (wood == ERWoodSet.HONEY_MAPLE) {
            // The feature samples this provider once for the entire tree.
            return new WeightedStateProvider(WeightedList.<BlockState>builder().add(base, 1)
                    .add(ERBlocks.HONEY_MAPLE_ORANGE_LEAVES.get().defaultBlockState(), 1)
                    .add(ERBlocks.HONEY_MAPLE_RED_LEAVES.get().defaultBlockState(), 1));
        }
        Block flowering = switch (wood) {
            case TIDE_SONG -> ERHarvestBlocks.TIDE_SONG_FLOWERING_LEAVES.get();
            case CLOUD_CROWN -> ERHarvestBlocks.CLOUD_CROWN_FLOWERING_LEAVES.get();
            case SACRED_LIGHT -> ERHarvestBlocks.SACRED_LIGHT_FLOWERING_LEAVES.get();
            case TWILIGHT_POMEGRANATE -> ERHarvestBlocks.TWILIGHT_POMEGRANATE_FLOWERING_LEAVES.get();
            default -> null;
        };
        return flowering == null ? BlockStateProvider.simple(base)
                : new WeightedStateProvider(WeightedList.<BlockState>builder().add(base, 3).add(flowering.defaultBlockState(), 2));
    }

    static void placedFeatures(BootstrapContext<PlacedFeature> context) {
        var configured = context.lookup(Registries.CONFIGURED_FEATURE);
        for (ERWoodSet wood : ERWoodSet.values()) {
            if (wood == ERWoodSet.ICE_CRYSTAL_PINE) continue;
            var key = switch (wood) {
                case SILVER_FROST_FIR -> NATURAL_SILVER_FROST_FIR;
                case STARSHINE -> NATURAL_STARSHINE;
                default -> EdenTrees.configured(wood);
            };
            PlacementUtils.register(context, EdenTrees.placed(wood), configured.getOrThrow(key),
                    NoiseThresholdCountPlacement.of(.05, 0, 1), InSquarePlacement.spread(), PlacementUtils.HEIGHTMAP_NO_LEAVES,
                    PlacementUtils.filteredByBlockSurvival(ERBlocks.woodBlocks(wood).sapling().get()), BiomeFilter.biome());
        }
    }
}
