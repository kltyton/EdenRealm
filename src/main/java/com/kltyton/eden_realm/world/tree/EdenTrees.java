package com.kltyton.eden_realm.world.tree;

import com.kltyton.eden_realm.ERConstants;
import com.kltyton.eden_realm.common.block.tree.ERWoodSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;

public final class EdenTrees {
    private EdenTrees() { }

    public static ResourceKey<ConfiguredFeature<?, ?>> configured(ERWoodSet wood) {
        return ResourceKey.create(Registries.CONFIGURED_FEATURE, ERConstants.id(wood.id()));
    }

    public static ResourceKey<ConfiguredFeature<?, ?>> configured(ERWoodSet wood, int variant) {
        if (variant == 0) return configured(wood);
        return ResourceKey.create(Registries.CONFIGURED_FEATURE, ERConstants.id(wood.id() + "_variant_" + variant));
    }

    public static ResourceKey<PlacedFeature> placed(ERWoodSet wood) {
        return ResourceKey.create(Registries.PLACED_FEATURE, ERConstants.id(wood.id()));
    }
}
