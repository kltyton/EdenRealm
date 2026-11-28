package com.kltyton.eden_realm.world.tree.shape;

import com.kltyton.eden_realm.common.block.tree.ERWoodSet;
import com.kltyton.eden_realm.world.tree.TreeSpecies;
import com.kltyton.eden_realm.world.tree.shape.foliage.LeafLayers;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;

public final class ConiferTreeShape {
    private ConiferTreeShape() { }

    public static TreeShape create(ERWoodSet wood, TreeSpecies species, int height, RandomSource random) {
        return switch (wood) {
            case SILVER_FROST_FIR -> silverFir(species, height, random);
            case SKY_CYPRESS -> skyCypress(species, height, random);
            default -> throw new IllegalArgumentException("Tree is not a needle-tree species: " + wood.id());
        };
    }

    private static TreeShape silverFir(TreeSpecies species, int height, RandomSource random) {
        TreeShape tree = new TreeShape();
        double scale = height / ((species.minHeight() + species.maxHeight()) * .5);
        for (int y = 0; y < height - 1; y++) tree.trunk(0, y, 0, 1);
        int bare = Math.max(4, height / 5);
        double phase = random.nextDouble() * Math.PI * 2;
        for (int y = bare, tier = 0; y < height - 2; y += 2, tier++) {
            double remaining = (height - 2.0 - y) / (height - bare);
            double radius = 1 + species.crownRadius() * scale * Math.pow(remaining, .9);
            int arms = 4 + random.nextInt(2);
            phase += 2.399963229728653 + (random.nextDouble() - .5) * .3;
            for (int arm = 0; arm < arms; arm++) {
                double angle = phase + arm * Math.PI * 2 / arms + (random.nextDouble() - .5) * .20;
                double reach = radius * (.75 + random.nextDouble() * .25);
                BlockPos start = new BlockPos(0, y, 0);
                BlockPos middle = LeafLayers.offset(start, 0, reach * .48, angle);
                BlockPos end = LeafLayers.offset(start, 0, reach, angle).below(tier % 3 == 0 ? 1 : 0);
                LeafLayers.needleSpray(tree, start, middle, 1.2, random);
                LeafLayers.needleSpray(tree, middle, end, 1.0, random);
                if (reach > 4 && arm % 2 == 0) {
                    BlockPos side = LeafLayers.offset(middle, reach * .24, reach * .32, angle).below();
                    LeafLayers.needleSpray(tree, middle, side, 1.0, random);
                }
            }
        }
        for (int y = height - 3; y < height; y++) {
            tree.leaf(0, y, 0);
            if (y < height - 1) {
                tree.leaf(1, y, 0); tree.leaf(-1, y, 0);
                tree.leaf(0, y, 1); tree.leaf(0, y, -1);
            }
        }
        tree.buttress(species.trunkRadius(), 4, 2, random);
        return tree;
    }

    private static TreeShape skyCypress(TreeSpecies species, int height, RandomSource random) {
        TreeShape tree = new TreeShape();
        double scale = height / ((species.minHeight() + species.maxHeight()) * .5);
        int bare = Math.max(3, height / 9);
        double phase = random.nextDouble() * Math.PI * 2;
        int salt = random.nextInt();
        for (int y = 0; y < height - 1; y++) {
            tree.trunk(0, y, 0, 1);
            if (y < bare) continue;
            double t = (y - bare) / (double) (height - 1 - bare);
            double taper = t < .55 ? .65 + t * .65 : 1.05 - (t - .55) * 1.9;
            double radius = Math.max(.6, species.crownRadius() * scale * taper);
            double angle = phase + y * 2.399963229728653;
            BlockPos center = new BlockPos(0, y, 0);
            LeafLayers.row(tree, center, radius, radius * .82, angle, LeafLayers.Outline.OCTAGON, salt);
            if (y % 2 == 0 && y < height - 3) {
                BlockPos tip = LeafLayers.offset(center, 0, radius * .70, angle).above();
                LeafLayers.needleSpray(tree, center, tip, .6, random);
            }
        }
        tree.leaf(0, height - 1, 0);
        return tree;
    }
}
