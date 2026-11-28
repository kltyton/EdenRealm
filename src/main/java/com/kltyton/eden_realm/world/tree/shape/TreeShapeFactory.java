package com.kltyton.eden_realm.world.tree.shape;

import com.kltyton.eden_realm.common.block.tree.ERWoodSet;
import com.kltyton.eden_realm.world.tree.TreeSpecies;
import net.minecraft.util.RandomSource;

/** World generation and offline geometry export use the same species dispatch. */
public final class TreeShapeFactory {
    private TreeShapeFactory() { }

    public static TreeShape create(ERWoodSet wood, int height, RandomSource random, int variant) {
        TreeSpecies species = TreeSpecies.of(wood);
        return switch (wood) {
            case SILVER_FROST_FIR, SKY_CYPRESS -> ConiferTreeShape.create(wood, species, height, random);
            case TIDE_SONG, SEA_CROWN -> PalmTreeShape.create(wood, species, height, random, variant);
            case ICE_CRYSTAL_PINE -> throw new IllegalArgumentException("Ice crystal pine uses its reference generator");
            default -> BranchedTreeShape.create(wood, species, height, random, variant);
        };
    }
}
