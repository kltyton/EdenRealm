package com.kltyton.eden_realm.world.tree.shape;

import com.kltyton.eden_realm.common.block.tree.ERWoodSet;
import com.kltyton.eden_realm.world.tree.TreeSpecies;
import com.kltyton.eden_realm.world.tree.shape.foliage.LeafLayers;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;

public final class PalmTreeShape {
    private PalmTreeShape() { }

    public static TreeShape create(ERWoodSet wood, TreeSpecies species, int height, RandomSource random, int variant) {
        if (variant < 0 || variant >= TreeSpecies.variantCount(wood))
            throw new IllegalArgumentException("Unknown palm variant " + wood + ": " + variant);
        return switch (wood) {
            case TIDE_SONG -> tideSong(species, height, random, variant);
            case SEA_CROWN -> seaCrown(species, height, random, variant);
            default -> throw new IllegalArgumentException("Tree is not a palm species: " + wood.id());
        };
    }

    private static TreeShape tideSong(TreeSpecies species, int height, RandomSource random, int variant) {
        TreeShape tree = new TreeShape();
        double scale = height / ((species.minHeight() + species.maxHeight()) * .5);
        double lean = random.nextDouble() * Math.PI * 2;
        BlockPos previous = BlockPos.ZERO;
        for (int y = 0; y < height - 4; y++) {
            double t = y / (double) height;
            double bend = switch (variant) {
                case 0 -> 0;
                case 1 -> Math.sin(t * Math.PI * 1.5) * height * .16;
                case 2 -> t * height * .38;
                default -> throw new IllegalArgumentException("Unknown tide-song variant " + variant);
            };
            BlockPos center = new BlockPos((int) Math.round(Math.cos(lean) * bend), y,
                    (int) Math.round(Math.sin(lean) * bend));
            tree.taperedBranch(previous, center, 1, 1);
            previous = center;
        }
        double phase = random.nextDouble() * Math.PI * 2;
        int count = 8 + random.nextInt(3);
        for (int leaf = 0; leaf < count; leaf++) {
            double angle = phase + leaf * Math.PI * 2 / count + (random.nextDouble() - .5) * .18;
            double length = Math.max(3, species.crownRadius() * scale * (.78 + random.nextDouble() * .25));
            frond(tree, previous, angle, length, 3.5 * scale, 3.0 * scale, 1.1, random);
        }
        for (int shoot = 0; shoot < 3; shoot++) {
            double angle = phase + shoot * Math.PI * 2 / 3;
            BlockPos tip = LeafLayers.offset(previous, 0, 1, angle).above(2 + random.nextInt(2));
            tree.branch(previous, tip.below(), 0);
            tree.leafPath(previous.above(), tip);
        }
        tree.buttress(1, 3, 2, random);
        return tree;
    }

    private static TreeShape seaCrown(TreeSpecies species, int height, RandomSource random, int variant) {
        TreeShape tree = new TreeShape();
        double scale = height / ((species.minHeight() + species.maxHeight()) * .5);
        int trunkTop = (int) (height * .55);
        BlockPos fork = new BlockPos(0, trunkTop - 1, 0);
        tree.taperedBranch(BlockPos.ZERO, fork, 2, 1);
        int heads = variant == 0 ? 2 : variant == 1 ? 4 : 3;
        double phase = random.nextDouble() * Math.PI * 2;
        for (int head = 0; head < heads; head++) {
            double angle = phase + head * Math.PI * 2 / heads;
            double reach = species.crownRadius() * scale * (variant == 0 ? .56 : .68);
            int rise = (int) Math.round(height * (variant == 0 ? .25 : .15 + .10 * (head % 2)));
            BlockPos tip = LeafLayers.offset(fork, 0, reach, angle).above(rise);
            BlockPos control = LeafLayers.offset(fork, 0, reach * .55, angle).above(Math.max(1, rise / 3));
            tree.curvedBranch(fork, control, tip, 1, 0);
            int count = 5 + random.nextInt(2);
            for (int leaf = 0; leaf < count; leaf++) {
                double fanAngle = angle - Math.PI * .62 + leaf * Math.PI * 1.24 / (count - 1);
                double length = Math.max(3, species.crownRadius() * scale * (.32 + random.nextDouble() * .12));
                frond(tree, tip, fanAngle, length, 2.6 * scale, .6 * scale, 1.8, random);
            }
        }
        tree.buttress(2, 4, 2, random);
        return tree;
    }

    private static void frond(TreeShape tree, BlockPos head, double angle, double length,
                              double lift, double drop, double width, RandomSource random) {
        BlockPos previousLog = head;
        BlockPos previousLeaf = head.above();
        int steps = (int) Math.ceil(length);
        for (int step = 1; step <= steps; step++) {
            double t = step / (double) steps;
            int rise = (int) Math.round(Math.sin(t * Math.PI) * lift - t * t * drop);
            BlockPos center = LeafLayers.offset(head, 0, length * t, angle).above(rise + 1);
            tree.branch(previousLog, center.below(), 0);
            tree.leafPath(previousLeaf, center);
            int halfWidth = (int) Math.round(Math.sin(t * Math.PI) * width);
            for (int side = -halfWidth; side <= halfWidth; side++) {
                if (side == 0) continue;
                BlockPos leaf = LeafLayers.offset(center, side, -Math.abs(side) * .45, angle);
                tree.leafPath(center, leaf);
                if (step % 2 == 0 && Math.abs(side) == halfWidth && random.nextBoolean())
                    tree.leaf(leaf.getX(), leaf.getY() - 1, leaf.getZ());
            }
            previousLog = center.below();
            previousLeaf = center;
        }
    }
}
