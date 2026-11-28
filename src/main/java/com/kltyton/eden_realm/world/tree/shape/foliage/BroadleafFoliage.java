package com.kltyton.eden_realm.world.tree.shape.foliage;

import com.kltyton.eden_realm.common.block.tree.ERWoodSet;
import com.kltyton.eden_realm.world.tree.shape.TreeShape;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;

import static com.kltyton.eden_realm.world.tree.shape.foliage.LeafLayers.Outline.*;

/** Species own their leaf-layer profiles, edges and hanging growth around scaffold attachments. */
public final class BroadleafFoliage {
    private BroadleafFoliage() { }

    public static void place(ERWoodSet wood, TreeShape tree, BlockPos center, double width, double length,
                             double angle, RandomSource random) {
        switch (wood) {
            case STARSHINE -> LeafLayers.crown(tree, center, width, length, angle, LOBED, random, .40, .90, 1, .62);
            case ANCIENT_SPIRIT -> LeafLayers.crown(tree, center, width * 1.05, length, angle, BROKEN, random, .72, 1, .92, .48);
            case BLAZING_FEATHER -> LeafLayers.crown(tree, center, width * .65, length * .85, angle, POINTED, random, .32, .68, 1, .72, .25);
            case DRAGON_SCALE -> LeafLayers.crown(tree, center, width * 1.15, length * .80, angle, FAN, random, .76, 1, .60);
            case GLOOMLIGHT -> {
                LeafLayers.crown(tree, center, width, length, angle, OCTAGON, random, .90, 1, .75);
                LeafLayers.hangingRim(tree, center.below(), width, length, angle, 3, 4, random);
            }
            case MIST_VINE -> {
                LeafLayers.crown(tree, center, width * 1.10, length * .85, angle, BROKEN, random, .55, .90, 1, .85);
                LeafLayers.hangingRim(tree, center.below(), width * 1.10, length * .85, angle, 4, 3, random);
            }
            case MORNING_DEW -> LeafLayers.crown(tree, center, width * .75, length * 1.15, angle, FAN, random, .45, .80, 1, .60);
            case AMBER -> LeafLayers.crown(tree, center, width * 1.20, length * .90, angle, OCTAGON, random, .85, 1, .75);
            case WIND_CHIME_PINE -> pineBough(tree, center, width * .75, length, angle, false, random);
            case FIRMAMENT -> LeafLayers.crown(tree, center, width * .80, length * 1.10, angle, POINTED, random, .40, .70, 1, .90, .50);
            case CLOUD_CROWN -> LeafLayers.crown(tree, center, width * 1.20, length * 1.15, angle, OCTAGON, random, .90, 1, .60);
            case GOLDEN_BEECH -> LeafLayers.crown(tree, center, width, length, angle, LOBED, random, .45, .75, 1, .90, .65);
            case MOON_TIDE -> {
                LeafLayers.crown(tree, center, width, length * .90, angle, FAN, random, .85, 1, .62);
                LeafLayers.hangingRim(tree, center.below(), width, length * .90, angle, 2, 5, random);
            }
            case TWILIGHT_POMEGRANATE -> LeafLayers.crown(tree, center, width * 1.05, length, angle, BROKEN, random, .50, .90, 1, .80);
            case SACRED_LIGHT -> LeafLayers.crown(tree, center, width * .85, length, angle, POINTED, random, .20, .55, .90, 1, .70);
            case RIDGE_PINE -> pineBough(tree, center, width, length * .85, angle, true, random);
            case HONEY_MAPLE -> {
                LeafLayers.crown(tree, center, width, length, angle, LOBED, random, .40, .80, 1, .80);
                LeafLayers.hangingRim(tree, center.below(), width * .80, length * .80, angle, 1, 5, random);
            }
            case KING_TREE -> LeafLayers.crown(tree, center, width * 1.10, length * 1.05, angle, BROKEN, random, .85, 1, .92, .55);
            case FALLEN_BLOSSOM -> {
                LeafLayers.crown(tree, center, width * 1.12, length * 1.20, angle, FAN, random, .80, 1, .72);
                LeafLayers.hangingRim(tree, center.below(), width * 1.12, length * 1.20, angle, 3, 2, random);
            }
            case ICE_CRYSTAL_PINE, SILVER_FROST_FIR, SKY_CYPRESS, TIDE_SONG, SEA_CROWN ->
                    throw new IllegalArgumentException("Tree has a dedicated foliage generator: " + wood.id());
        }
    }

    private static void pineBough(TreeShape tree, BlockPos center, double width, double length, double angle,
                                   boolean spreading, RandomSource random) {
        BlockPos stem = center.below();
        BlockPos tip = LeafLayers.offset(stem, 0, length * .75, angle);
        LeafLayers.needleSpray(tree, stem, tip, spreading ? 1.5 : 1.0, random);
        BlockPos left = LeafLayers.offset(stem, -width * .70, length * .30, angle);
        BlockPos right = LeafLayers.offset(stem, width * .70, length * .45, angle);
        LeafLayers.needleSpray(tree, stem, left, spreading ? 1.3 : 1.0, random);
        LeafLayers.needleSpray(tree, stem, right, spreading ? 1.3 : 1.0, random);
    }
}
