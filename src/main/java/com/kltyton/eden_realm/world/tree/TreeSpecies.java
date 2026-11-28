package com.kltyton.eden_realm.world.tree;

import com.kltyton.eden_realm.common.block.tree.ERWoodSet;
import net.minecraft.util.RandomSource;

/** Silhouette and size parameters for Eden tree species. */
public record TreeSpecies(Form form, int minHeight, int maxHeight, int trunkRadius, int crownRadius) {
    public enum Form { CONIFER, COLUMNAR, SPREADING, UPRIGHT, LAYERED, DROOPING, PALM, WINDSWEPT }

    public static int variantCount(ERWoodSet wood) {
        return switch (wood) {
            case GLOOMLIGHT -> 2;
            case MIST_VINE, MORNING_DEW, AMBER, TIDE_SONG, SEA_CROWN, FIRMAMENT -> 3;
            default -> 1;
        };
    }

    public static int minimumHeight(ERWoodSet wood, int variant) {
        return wood == ERWoodSet.FIRMAMENT && variant == 0 ? 12 : scaledHeight(wood, variant, of(wood).minHeight());
    }

    public static int maximumHeight(ERWoodSet wood, int variant) {
        return wood == ERWoodSet.FIRMAMENT && variant == 0 ? 16 : scaledHeight(wood, variant, of(wood).maxHeight());
    }

    private static int scaledHeight(ERWoodSet wood, int variant, int height) {
        if (wood == ERWoodSet.KING_TREE || wood == ERWoodSet.ANCIENT_SPIRIT
                || wood == ERWoodSet.FIRMAMENT && variant > 0) return height;
        double scale = variant == 0 ? .60 : variant == 1 ? .78 : .90;
        return Math.max(8, (int) Math.round(height * scale));
    }

    public static int smallIslandStarshineHeight(RandomSource random) {
        return 9 + random.nextInt(4);
    }

    public static TreeSpecies of(ERWoodSet wood) {
        return switch (wood) {
            case SILVER_FROST_FIR -> new TreeSpecies(Form.CONIFER, 30, 38, 1, 12);
            case STARSHINE -> new TreeSpecies(Form.SPREADING, 24, 30, 2, 15);
            case ANCIENT_SPIRIT -> new TreeSpecies(Form.SPREADING, 30, 38, 3, 19);
            case BLAZING_FEATHER -> new TreeSpecies(Form.UPRIGHT, 24, 30, 1, 8);
            case DRAGON_SCALE -> new TreeSpecies(Form.LAYERED, 20, 26, 2, 15);
            case GLOOMLIGHT -> new TreeSpecies(Form.DROOPING, 26, 32, 1, 12);
            case MIST_VINE -> new TreeSpecies(Form.DROOPING, 26, 32, 2, 17);
            case MORNING_DEW -> new TreeSpecies(Form.UPRIGHT, 22, 28, 1, 11);
            case AMBER -> new TreeSpecies(Form.SPREADING, 24, 30, 2, 17);
            case TIDE_SONG -> new TreeSpecies(Form.PALM, 26, 34, 1, 13);
            case SEA_CROWN -> new TreeSpecies(Form.PALM, 22, 28, 2, 14);
            case WIND_CHIME_PINE -> new TreeSpecies(Form.WINDSWEPT, 20, 26, 2, 18);
            case FIRMAMENT -> new TreeSpecies(Form.UPRIGHT, 28, 36, 1, 12);
            case CLOUD_CROWN -> new TreeSpecies(Form.SPREADING, 18, 24, 1, 16);
            case GOLDEN_BEECH -> new TreeSpecies(Form.UPRIGHT, 24, 30, 1, 12);
            case MOON_TIDE -> new TreeSpecies(Form.SPREADING, 24, 30, 2, 15);
            case TWILIGHT_POMEGRANATE -> new TreeSpecies(Form.LAYERED, 24, 30, 2, 15);
            case SACRED_LIGHT -> new TreeSpecies(Form.UPRIGHT, 24, 30, 2, 13);
            case SKY_CYPRESS -> new TreeSpecies(Form.COLUMNAR, 28, 36, 1, 4);
            case RIDGE_PINE -> new TreeSpecies(Form.LAYERED, 18, 24, 2, 16);
            case HONEY_MAPLE -> new TreeSpecies(Form.SPREADING, 22, 28, 2, 15);
            case KING_TREE -> new TreeSpecies(Form.SPREADING, 38, 46, 4, 27);
            case FALLEN_BLOSSOM -> new TreeSpecies(Form.DROOPING, 26, 32, 2, 17);
            case ICE_CRYSTAL_PINE -> throw new IllegalArgumentException("Ice crystal pine keeps its existing tree generator");
        };
    }
}
