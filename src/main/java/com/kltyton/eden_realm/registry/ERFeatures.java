package com.kltyton.eden_realm.registry;

import com.kltyton.eden_realm.ERConstants;
import com.kltyton.eden_realm.common.block.tree.ERWoodSet;
import com.kltyton.eden_realm.world.feature.EdenTreeFeature;
import com.kltyton.eden_realm.world.feature.IcyShoreFreezeFeature;
import com.kltyton.eden_realm.world.feature.FrozenFjordFallsFeature;
import com.kltyton.eden_realm.world.feature.CrystalLakeIslandFeature;
import com.kltyton.eden_realm.world.feature.IcyPineFeature;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ERFeatures {
    private static final DeferredRegister<Feature<?>> FEATURES =
            DeferredRegister.create(Registries.FEATURE, ERConstants.MOD_ID);
    private static final Map<ERWoodSet, DeferredHolder<Feature<?>, EdenTreeFeature>> TREE_FEATURES = registerTrees();
    private static final Map<ERWoodSet, Map<Integer, DeferredHolder<Feature<?>, EdenTreeFeature>>> TREE_VARIANTS = registerTreeVariants();

    private static Map<ERWoodSet, DeferredHolder<Feature<?>, EdenTreeFeature>> registerTrees() {
        var trees = new EnumMap<ERWoodSet, DeferredHolder<Feature<?>, EdenTreeFeature>>(ERWoodSet.class);
        for (ERWoodSet wood : ERWoodSet.values()) {
            if (wood != ERWoodSet.ICE_CRYSTAL_PINE) {
                trees.put(wood, FEATURES.register(wood.id(), () -> new EdenTreeFeature(TreeConfiguration.CODEC, wood)));
            }
        }
        return Map.copyOf(trees);
    }

    private static Map<ERWoodSet, Map<Integer, DeferredHolder<Feature<?>, EdenTreeFeature>>> registerTreeVariants() {
        var variants = new EnumMap<ERWoodSet, Map<Integer, DeferredHolder<Feature<?>, EdenTreeFeature>>>(ERWoodSet.class);
        for (ERWoodSet wood : ERWoodSet.values()) {
            if (wood == ERWoodSet.ICE_CRYSTAL_PINE) continue;
            int count = com.kltyton.eden_realm.world.tree.TreeSpecies.variantCount(wood);
            if (count <= 1) continue;
            var speciesVariants = new java.util.HashMap<Integer, DeferredHolder<Feature<?>, EdenTreeFeature>>();
            for (int variant = 1; variant < count; variant++) {
                int selectedVariant = variant;
                speciesVariants.put(variant, FEATURES.register(wood.id() + "_variant_" + variant,
                        () -> new EdenTreeFeature(TreeConfiguration.CODEC, wood, selectedVariant)));
            }
            variants.put(wood, Map.copyOf(speciesVariants));
        }
        return Map.copyOf(variants);
    }

    public static DeferredHolder<Feature<?>, EdenTreeFeature> tree(ERWoodSet wood) {
        if (wood == ERWoodSet.ICE_CRYSTAL_PINE) throw new IllegalArgumentException("Ice crystal pine uses its existing features");
        return TREE_FEATURES.get(wood);
    }

    public static DeferredHolder<Feature<?>, EdenTreeFeature> tree(ERWoodSet wood, int variant) {
        if (variant == 0) return tree(wood);
        if (wood == ERWoodSet.ICE_CRYSTAL_PINE) throw new IllegalArgumentException("Ice crystal pine uses its existing features");
        var feature = TREE_VARIANTS.getOrDefault(wood, Map.of()).get(variant);
        if (feature == null) throw new IllegalArgumentException("No tree variant " + variant + " for " + wood.id());
        return feature;
    }

    public static final DeferredHolder<Feature<?>, IcyShoreFreezeFeature> ICY_SHORE_FREEZE =
            FEATURES.register("icy_shore_freeze",
                    () -> new IcyShoreFreezeFeature(NoneFeatureConfiguration.CODEC));
    public static final DeferredHolder<Feature<?>, FrozenFjordFallsFeature> FROZEN_FJORD_FALLS =
            FEATURES.register("frozen_fjord_falls",
                    () -> new FrozenFjordFallsFeature(NoneFeatureConfiguration.CODEC));
    public static final DeferredHolder<Feature<?>, CrystalLakeIslandFeature> CRYSTAL_LAKE_ISLAND =
            FEATURES.register("crystal_lake_island",
                    () -> new CrystalLakeIslandFeature(NoneFeatureConfiguration.CODEC));
    public static final DeferredHolder<Feature<?>, IcyPineFeature> ICY_PINE =
            FEATURES.register("icy_pine", () -> new IcyPineFeature(TreeConfiguration.CODEC));
    public static final DeferredHolder<Feature<?>, IcyPineFeature> BIG_ICY_PINE =
            FEATURES.register("big_icy_pine", () -> new IcyPineFeature(TreeConfiguration.CODEC, true, true));
    public static final DeferredHolder<Feature<?>, IcyPineFeature> ICE_CRYSTAL_PINE =
            FEATURES.register("ice_crystal_pine", () -> new IcyPineFeature(TreeConfiguration.CODEC, false, false));
    public static final DeferredHolder<Feature<?>, IcyPineFeature> BIG_ICE_CRYSTAL_PINE =
            FEATURES.register("big_ice_crystal_pine", () -> new IcyPineFeature(TreeConfiguration.CODEC, true, false));

    public static final DeferredHolder<Feature<?>, EdenTreeFeature> NATURAL_SILVER_FROST_FIR =
            FEATURES.register("natural_silver_frost_fir",
                    () -> new EdenTreeFeature(TreeConfiguration.CODEC, ERWoodSet.SILVER_FROST_FIR, 0, true));
    public static final DeferredHolder<Feature<?>, EdenTreeFeature> NATURAL_STARSHINE =
            FEATURES.register("natural_starshine",
                    () -> new EdenTreeFeature(TreeConfiguration.CODEC, ERWoodSet.STARSHINE, 0, true));

    public static final DeferredHolder<Feature<?>, com.kltyton.eden_realm.world.feature.SkySurfaceWaterFeature> SKY_SURFACE_WATER =
            FEATURES.register("sky_surface_water",
                    () -> new com.kltyton.eden_realm.world.feature.SkySurfaceWaterFeature(NoneFeatureConfiguration.CODEC));

    private ERFeatures() {
    }

    public static void register(IEventBus modEventBus) {
        FEATURES.register(modEventBus);
    }
}
