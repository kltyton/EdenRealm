package com.kltyton.eden_realm.data.worldgen;

import com.kltyton.eden_realm.ERConstants;
import com.kltyton.eden_realm.world.terrain.epic.EpicOverworldDensity;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.data.worldgen.SurfaceRuleData;
import net.minecraft.data.worldgen.biome.OverworldBiomes;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TimelineTags;
import net.minecraft.util.ARGB;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.attribute.AmbientSounds;
import net.minecraft.world.attribute.BackgroundMusic;
import net.minecraft.world.attribute.BedRule;
import net.minecraft.world.attribute.EnvironmentAttributeMap;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.clock.WorldClocks;
import net.minecraft.world.level.CardinalLighting;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterList;
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterLists;
import net.minecraft.world.level.biome.OverworldBiomeBuilder;
import net.minecraft.world.level.biome.TheEndBiomeSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.dimension.BuiltinDimensionTypes;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunctions;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.NoiseRouter;
import net.minecraft.world.level.levelgen.NoiseRouterData;
import net.minecraft.world.level.levelgen.NoiseSettings;
import net.minecraft.world.level.levelgen.Noises;
import net.minecraft.world.level.levelgen.SurfaceRules;
import net.minecraft.world.level.levelgen.VerticalAnchor;
import net.minecraft.world.level.levelgen.presets.WorldPreset;
import net.minecraft.world.level.levelgen.synth.NormalNoise;

/**
 * Registers the optional Epic Overworld world preset ({@code eden_realm:epic_overworld}) with
 * Y = -64..511 (height 576) continental/erosion/river terrain without modifying vanilla Default
 * or Superflat presets.
 */
public final class EpicOverworldWorldgen {
    public static final ResourceKey<DimensionType> DIMENSION_TYPE = ResourceKey.create(
            Registries.DIMENSION_TYPE, ERConstants.id("epic_overworld"));
    public static final ResourceKey<NoiseGeneratorSettings> NOISE_SETTINGS = ResourceKey.create(
            Registries.NOISE_SETTINGS, ERConstants.id("epic_overworld"));
    public static final ResourceKey<WorldPreset> WORLD_PRESET = ResourceKey.create(
            Registries.WORLD_PRESET, ERConstants.id("epic_overworld"));

    private static final ResourceKey<DensityFunction> VANILLA_SHIFT_X = vanillaDf("shift_x");
    private static final ResourceKey<DensityFunction> VANILLA_SHIFT_Z = vanillaDf("shift_z");
    private static final ResourceKey<DensityFunction> VANILLA_ENTRANCES = vanillaDf("overworld/caves/entrances");
    private static final ResourceKey<DensityFunction> VANILLA_SPAGHETTI_2D = vanillaDf("overworld/caves/spaghetti_2d");
    private static final ResourceKey<DensityFunction> VANILLA_SPAGHETTI_ROUGHNESS = vanillaDf("overworld/caves/spaghetti_roughness_function");
    private static final ResourceKey<DensityFunction> VANILLA_PILLARS = vanillaDf("overworld/caves/pillars");
    private static final ResourceKey<DensityFunction> VANILLA_NOODLE = vanillaDf("overworld/caves/noodle");

    private EpicOverworldWorldgen() {
    }

    private static ResourceKey<DensityFunction> vanillaDf(String path) {
        return ResourceKey.create(Registries.DENSITY_FUNCTION, Identifier.withDefaultNamespace(path));
    }

    private static DensityFunction ref(HolderGetter<DensityFunction> functions, ResourceKey<DensityFunction> key) {
        return new DensityFunctions.HolderHolder(functions.getOrThrow(key));
    }

    static void dimensionTypes(BootstrapContext<DimensionType> context) {
        EnvironmentAttributeMap overworldAttributes = EnvironmentAttributeMap.builder()
                .set(EnvironmentAttributes.FOG_COLOR, -4138753)
                .set(EnvironmentAttributes.SKY_COLOR, OverworldBiomes.calculateSkyColor(0.8F))
                .set(EnvironmentAttributes.AMBIENT_LIGHT_COLOR, -16119286)
                .set(EnvironmentAttributes.CLOUD_COLOR, ARGB.white(0.8F))
                // Raised cloud deck so towering 320..440 peaks pierce dramatically above the clouds.
                .set(EnvironmentAttributes.CLOUD_HEIGHT, 304.33F)
                .set(EnvironmentAttributes.BACKGROUND_MUSIC, BackgroundMusic.OVERWORLD)
                .set(EnvironmentAttributes.BED_RULE, BedRule.CAN_SLEEP_WHEN_DARK)
                .set(EnvironmentAttributes.RESPAWN_ANCHOR_WORKS, false)
                .set(EnvironmentAttributes.NETHER_PORTAL_SPAWNS_PIGLINS, true)
                .set(EnvironmentAttributes.AMBIENT_SOUNDS, AmbientSounds.LEGACY_CAVE_SETTINGS)
                .build();
        context.register(
                DIMENSION_TYPE,
                new DimensionType(
                        false,
                        true,
                        false,
                        false,
                        1.0,
                        EpicOverworldDensity.MIN_Y,
                        EpicOverworldDensity.HEIGHT,
                        EpicOverworldDensity.HEIGHT,
                        context.lookup(Registries.BLOCK).getOrThrow(BlockTags.INFINIBURN_OVERWORLD),
                        0.0F,
                        new DimensionType.MonsterSettings(UniformInt.of(0, 7), 0),
                        DimensionType.Skybox.OVERWORLD,
                        CardinalLighting.Type.DEFAULT,
                        overworldAttributes,
                        context.lookup(Registries.TIMELINE).getOrThrow(TimelineTags.IN_OVERWORLD),
                        Optional.of(context.lookup(Registries.WORLD_CLOCK).getOrThrow(WorldClocks.OVERWORLD))
                )
        );
    }

    static void noiseSettings(BootstrapContext<NoiseGeneratorSettings> context) {
        HolderGetter<DensityFunction> functions = context.lookup(Registries.DENSITY_FUNCTION);
        HolderGetter<NormalNoise.NoiseParameters> noises = context.lookup(Registries.NOISE);
        HolderGetter<Biome> biomes = context.lookup(Registries.BIOME);

        NoiseRouter router = createRouter(functions, noises);
        SurfaceRules.RuleSource surfaceRule = createSurfaceRules(biomes);

        context.register(
                NOISE_SETTINGS,
                new NoiseGeneratorSettings(
                        NoiseSettings.create(EpicOverworldDensity.MIN_Y, EpicOverworldDensity.HEIGHT, 1, 2),
                        Blocks.STONE.defaultBlockState(),
                        Blocks.WATER.defaultBlockState(),
                        router,
                        surfaceRule,
                        new OverworldBiomeBuilder().spawnTarget(),
                        EpicOverworldDensity.SEA_LEVEL,
                        false,
                        true,
                        true,
                        false
                )
        );
    }

    static void worldPresets(BootstrapContext<WorldPreset> context) {
        HolderGetter<DimensionType> dimensionTypes = context.lookup(Registries.DIMENSION_TYPE);
        HolderGetter<NoiseGeneratorSettings> noiseSettings = context.lookup(Registries.NOISE_SETTINGS);
        HolderGetter<Biome> biomes = context.lookup(Registries.BIOME);
        HolderGetter<MultiNoiseBiomeSourceParameterList> multiNoisePresets =
                context.lookup(Registries.MULTI_NOISE_BIOME_SOURCE_PARAMETER_LIST);

        Holder<MultiNoiseBiomeSourceParameterList> overworldBiomes =
                multiNoisePresets.getOrThrow(MultiNoiseBiomeSourceParameterLists.OVERWORLD);
        LevelStem overworldStem = new LevelStem(
                dimensionTypes.getOrThrow(DIMENSION_TYPE),
                new NoiseBasedChunkGenerator(
                        MultiNoiseBiomeSource.createFromPreset(overworldBiomes),
                        noiseSettings.getOrThrow(NOISE_SETTINGS)
                )
        );

        Holder<MultiNoiseBiomeSourceParameterList> netherBiomes =
                multiNoisePresets.getOrThrow(MultiNoiseBiomeSourceParameterLists.NETHER);
        LevelStem netherStem = new LevelStem(
                dimensionTypes.getOrThrow(BuiltinDimensionTypes.NETHER),
                new NoiseBasedChunkGenerator(
                        MultiNoiseBiomeSource.createFromPreset(netherBiomes),
                        noiseSettings.getOrThrow(NoiseGeneratorSettings.NETHER)
                )
        );

        LevelStem endStem = new LevelStem(
                dimensionTypes.getOrThrow(BuiltinDimensionTypes.END),
                new NoiseBasedChunkGenerator(
                        TheEndBiomeSource.create(biomes),
                        noiseSettings.getOrThrow(NoiseGeneratorSettings.END)
                )
        );

        context.register(
                WORLD_PRESET,
                new WorldPreset(Map.of(
                        LevelStem.OVERWORLD, overworldStem,
                        LevelStem.NETHER, netherStem,
                        LevelStem.END, endStem
                ))
        );
    }

    private static NoiseRouter createRouter(HolderGetter<DensityFunction> functions,
                                            HolderGetter<NormalNoise.NoiseParameters> noises) {
        NoiseRouter vanilla = VanillaRouterAccess.overworldRouter(functions, noises);
        DensityFunction.NoiseHolder seedNoise = new DensityFunction.NoiseHolder(noises.getOrThrow(Noises.SHIFT));

        // Macro climate: large-biome scale temperature & vegetation + subtle alpine altitude cooling.
        DensityFunction shiftX = ref(functions, VANILLA_SHIFT_X);
        DensityFunction shiftZ = ref(functions, VANILLA_SHIFT_Z);
        DensityFunction baseTemp = DensityFunctions.shiftedNoise2d(shiftX, shiftZ, 0.25, noises.getOrThrow(Noises.TEMPERATURE_LARGE));
        DensityFunction tempBias = DensityFunctions.flatCache(new EpicOverworldDensity(seedNoise, EpicOverworldDensity.MODE_TEMPERATURE_BIAS));
        DensityFunction temperature = DensityFunctions.add(baseTemp, tempBias).clamp(-1.0, 1.0);
        DensityFunction vegetation = DensityFunctions.shiftedNoise2d(shiftX, shiftZ, 0.25, noises.getOrThrow(Noises.VEGETATION_LARGE));

        // Epic continental/erosion/ridge/depth/surface channels (shared thread-local column cache).
        DensityFunction continents = DensityFunctions.flatCache(new EpicOverworldDensity(seedNoise, EpicOverworldDensity.MODE_CONTINENTS));
        DensityFunction erosion = DensityFunctions.flatCache(new EpicOverworldDensity(seedNoise, EpicOverworldDensity.MODE_EROSION));
        DensityFunction ridges = DensityFunctions.flatCache(new EpicOverworldDensity(seedNoise, EpicOverworldDensity.MODE_RIDGES));
        DensityFunction depth = new EpicOverworldDensity(seedNoise, EpicOverworldDensity.MODE_DEPTH);
        DensityFunction surfaceY = DensityFunctions.flatCache(new EpicOverworldDensity(seedNoise, EpicOverworldDensity.MODE_SURFACE_Y));

        // 3D terrain body density + vanilla cave network + Tectonic subterranean river/lava tunnels.
        DensityFunction terrainBody = DensityFunctions.cacheOnce(
                new EpicOverworldDensity(seedNoise, EpicOverworldDensity.MODE_TERRAIN_DENSITY));
        DensityFunction entrances = ref(functions, VANILLA_ENTRANCES);
        DensityFunction surfaceWithEntrances = DensityFunctions.min(
                terrainBody,
                DensityFunctions.mul(DensityFunctions.constant(5.0), entrances)
        );
        DensityFunction underground = buildUndergroundCaves(functions, noises, terrainBody, seedNoise);
        DensityFunction terrainWithCaves = DensityFunctions.rangeChoice(
                terrainBody, -1000000.0, 1.45, surfaceWithEntrances, underground);

        // Interpolate & squeeze cleanly while applying vanilla chunk-blending and noodle caves.
        DensityFunction blended = DensityFunctions.blendDensity(terrainWithCaves);
        DensityFunction postProcessed = DensityFunctions.interpolated(
                DensityFunctions.mul(blended, DensityFunctions.constant(0.64))).squeeze();
        DensityFunction finalDensity = DensityFunctions.min(postProcessed, ref(functions, VANILLA_NOODLE));

        return new NoiseRouter(
                vanilla.barrierNoise(),
                vanilla.fluidLevelFloodednessNoise(),
                vanilla.fluidLevelSpreadNoise(),
                vanilla.lavaNoise(),
                temperature,
                vegetation,
                continents,
                erosion,
                depth,
                ridges,
                surfaceY,
                finalDensity,
                vanilla.veinToggle(),
                vanilla.veinRidged(),
                vanilla.veinGap()
        );
    }

    private static final class VanillaRouterAccess extends NoiseRouterData {
        private static NoiseRouter overworldRouter(HolderGetter<DensityFunction> functions,
                                                   HolderGetter<NormalNoise.NoiseParameters> noises) {
            return overworld(functions, noises, true, false);
        }
    }

    private static DensityFunction buildUndergroundCaves(HolderGetter<DensityFunction> functions,
                                                         HolderGetter<NormalNoise.NoiseParameters> noises,
                                                         DensityFunction terrainBody,
                                                         DensityFunction.NoiseHolder seedNoise) {
        DensityFunction spaghetti2d = ref(functions, VANILLA_SPAGHETTI_2D);
        DensityFunction spaghettiRoughness = ref(functions, VANILLA_SPAGHETTI_ROUGHNESS);
        DensityFunction layerNoise = DensityFunctions.noise(noises.getOrThrow(Noises.CAVE_LAYER), 8.0);
        DensityFunction layerizedCaverns = DensityFunctions.mul(DensityFunctions.constant(4.0), layerNoise.square());
        DensityFunction cheese = DensityFunctions.noise(noises.getOrThrow(Noises.CAVE_CHEESE), 0.6666666666666666);
        DensityFunction cheeseWithTop = DensityFunctions.add(
                DensityFunctions.add(DensityFunctions.constant(0.27), cheese).clamp(-1.0, 1.0),
                DensityFunctions.add(DensityFunctions.constant(1.5),
                        DensityFunctions.mul(DensityFunctions.constant(-0.64), terrainBody)).clamp(0.0, 0.5)
        );
        DensityFunction baseCaves = DensityFunctions.add(layerizedCaverns, cheeseWithTop);
        DensityFunction subterraneanTunnels = new EpicOverworldDensity(seedNoise, EpicOverworldDensity.MODE_SUBTERRANEAN);
        DensityFunction carved = DensityFunctions.min(
                DensityFunctions.min(
                        DensityFunctions.min(baseCaves, ref(functions, VANILLA_ENTRANCES)),
                        DensityFunctions.add(spaghetti2d, spaghettiRoughness)
                ),
                subterraneanTunnels
        );
        DensityFunction pillarsRaw = ref(functions, VANILLA_PILLARS);
        DensityFunction pillars = DensityFunctions.rangeChoice(
                pillarsRaw, -1000000.0, 0.03, DensityFunctions.constant(-1000000.0), pillarsRaw);
        return DensityFunctions.max(carved, pillars);
    }

    /**
     * Enhances vanilla Overworld surface rules with alpine rock stratification and high-altitude snowlines
     * above Y = 220..300 while delegating all biome-specific rules to vanilla SurfaceRuleData.overworld.
     */
    private static SurfaceRules.RuleSource createSurfaceRules(HolderGetter<Biome> biomes) {
        SurfaceRules.RuleSource stone = SurfaceRules.state(Blocks.STONE.defaultBlockState());
        SurfaceRules.RuleSource andesite = SurfaceRules.state(Blocks.ANDESITE.defaultBlockState());
        SurfaceRules.RuleSource tuff = SurfaceRules.state(Blocks.TUFF.defaultBlockState());
        SurfaceRules.RuleSource calcite = SurfaceRules.state(Blocks.CALCITE.defaultBlockState());
        SurfaceRules.RuleSource snow = SurfaceRules.state(Blocks.SNOW_BLOCK.defaultBlockState());
        SurfaceRules.RuleSource packedIce = SurfaceRules.state(Blocks.PACKED_ICE.defaultBlockState());

        SurfaceRules.ConditionSource aridBiomes = SurfaceRules.isBiome(
                biomes, Biomes.DESERT, Biomes.BADLANDS, Biomes.WOODED_BADLANDS, Biomes.ERODED_BADLANDS);

        // Dramatic stratified cliff rock on steep faces above Y=160 (outside desert/badlands terracotta).
        SurfaceRules.RuleSource epicAlpineCliffs = SurfaceRules.ifTrue(
                SurfaceRules.abovePreliminarySurface(),
                SurfaceRules.ifTrue(
                        SurfaceRules.not(aridBiomes),
                        SurfaceRules.sequence(
                                SurfaceRules.ifTrue(
                                        SurfaceRules.yBlockCheck(VerticalAnchor.absolute(165), 0),
                                        SurfaceRules.ifTrue(
                                                SurfaceRules.steep(),
                                                SurfaceRules.sequence(
                                                        SurfaceRules.ifTrue(SurfaceRules.noiseCondition2d(Noises.CALCITE, -0.02, 0.02), calcite),
                                                        SurfaceRules.ifTrue(SurfaceRules.noiseCondition2d(Noises.SURFACE_SECONDARY, 0.25), andesite),
                                                        SurfaceRules.ifTrue(SurfaceRules.noiseCondition2d(Noises.SURFACE_SECONDARY, -0.45, -0.15), tuff),
                                                        stone
                                                )
                                        )
                                ),
                                // High-altitude eternal snow & glacial ice caps above Y=275 on non-steep mountain summits.
                                SurfaceRules.ifTrue(
                                        SurfaceRules.yBlockCheck(VerticalAnchor.absolute(275), 0),
                                        SurfaceRules.ifTrue(
                                                SurfaceRules.ON_FLOOR,
                                                SurfaceRules.sequence(
                                                        SurfaceRules.ifTrue(SurfaceRules.yBlockCheck(VerticalAnchor.absolute(355), 0),
                                                                SurfaceRules.ifTrue(SurfaceRules.noiseCondition2d(Noises.PACKED_ICE, 0.15), packedIce)),
                                                        snow
                                                )
                                        )
                                )
                        )
                )
        );

        return SurfaceRules.sequence(epicAlpineCliffs, SurfaceRuleData.overworld(biomes));
    }
}
