package com.kltyton.eden_realm.world.tree.shape.foliage;

import com.kltyton.eden_realm.world.tree.shape.TreeShape;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;

/** Leaf rows and branch sprays share placement, while tree species define their silhouettes. */
public final class LeafLayers {
    public enum Outline { OCTAGON, LOBED, FAN, POINTED, BROKEN }

    private LeafLayers() { }

    public static void crown(TreeShape tree, BlockPos center, double width, double length, double angle,
                             Outline outline, RandomSource random, double... rows) {
        int salt = random.nextInt();
        veins(tree, center.below(), width, length, angle);
        for (int row = 0; row < rows.length; row++) {
            double scale = rows[row];
            row(tree, center.offset(0, row - rows.length / 2, 0), Math.max(.6, width * scale),
                    Math.max(.6, length * scale), angle, outline, salt);
        }
    }

    public static void row(TreeShape tree, BlockPos center, double width, double length, double angle,
                           Outline outline, int salt) {
        double cosine = Math.cos(angle), sine = Math.sin(angle);
        int bound = (int) Math.ceil(Math.hypot(width, length));
        for (int x = -bound; x <= bound; x++) {
            for (int z = -bound; z <= bound; z++) {
                double u = (x * cosine + z * sine) / width;
                double v = (-x * sine + z * cosine) / length;
                double edge = boundary(outline, u, v);
                if (edge > 1) continue;
                int hash = hash(center.getX() + x, center.getY(), center.getZ() + z, salt);
                if (edge > .76 && (hash & 7) == 0) continue;
                if (outline == Outline.BROKEN && edge > .55 && (hash & 15) < 3) continue;
                tree.leaf(center.getX() + x, center.getY(), center.getZ() + z);
            }
        }
    }

    private static double boundary(Outline outline, double u, double v) {
        double a = Math.abs(u), b = Math.abs(v);
        return switch (outline) {
            case OCTAGON, BROKEN -> Math.max(Math.max(a, b), (a + b) / 1.5);
            case POINTED -> Math.max(b, a + b * .65);
            case FAN -> Math.max(b, a / (.35 + .65 * (v + 1) * .5));
            case LOBED -> Math.max(Math.max(a, b), (a + b) / (1.45 + .12 * Math.cos(Math.atan2(v, u) * 5)));
        };
    }

    public static void hangingRim(TreeShape tree, BlockPos center, double width, double length, double angle,
                                  int maximumDrop, int spacing, RandomSource random) {
        int salt = random.nextInt();
        double cosine = Math.cos(angle), sine = Math.sin(angle);
        int bound = (int) Math.ceil(Math.hypot(width, length));
        for (int x = -bound; x <= bound; x++) for (int z = -bound; z <= bound; z++) {
            double u = (x * cosine + z * sine) / width;
            double v = (-x * sine + z * cosine) / length;
            double edge = Math.max(Math.max(Math.abs(u), Math.abs(v)), (Math.abs(u) + Math.abs(v)) / 1.5);
            int hash = hash(center.getX() + x, center.getY(), center.getZ() + z, salt);
            if (edge < .70 || edge > 1 || Math.floorMod(hash, spacing) != 0) continue;
            BlockPos top = center.offset(x, 0, z);
            tree.leaf(top.getX(), top.getY(), top.getZ());
            int drop = 1 + Math.floorMod(hash >>> 5, maximumDrop);
            for (int y = 1; y <= drop && top.getY() - y > 0; y++) {
                tree.leaf(top.getX(), top.getY() - y, top.getZ());
            }
        }
    }

    public static void needleSpray(TreeShape tree, BlockPos start, BlockPos end, double width, RandomSource random) {
        tree.branch(start, end, 0);
        int dx = end.getX() - start.getX(), dy = end.getY() - start.getY(), dz = end.getZ() - start.getZ();
        double horizontal = Math.max(1, Math.hypot(dx, dz));
        int steps = Math.max(1, Math.max(Math.abs(dx), Math.max(Math.abs(dy), Math.abs(dz))));
        BlockPos previous = start.above();
        for (int step = 0; step <= steps; step++) {
            double t = step / (double) steps;
            BlockPos center = start.offset((int) Math.round(dx * t), (int) Math.round(dy * t) + 1,
                    (int) Math.round(dz * t));
            tree.leafPath(previous, center);
            int reach = (int) Math.round(width * (1 - t * .75));
            for (int side = -reach; side <= reach; side++) {
                BlockPos tip = center.offset((int) Math.round(-dz * side / horizontal),
                        Math.abs(side) == reach && reach > 1 ? -1 : 0,
                        (int) Math.round(dx * side / horizontal));
                tree.leafPath(center, tip);
                if (Math.abs(side) < reach && step % 2 == 0) tree.leaf(tip.getX(), tip.getY() + 1, tip.getZ());
            }
            if (step == steps && random.nextBoolean()) tree.leaf(center.getX(), center.getY() + 1, center.getZ());
            previous = center;
        }
    }

    private static void veins(TreeShape tree, BlockPos center, double width, double length, double angle) {
        BlockPos front = offset(center, 0, length * .65, angle);
        BlockPos back = offset(center, 0, -length * .5, angle);
        tree.branch(center, front, 0);
        tree.branch(center, back, 0);
        tree.branch(center, offset(center, width * .60, length * .35, angle), 0);
        tree.branch(center, offset(center, -width * .60, length * .35, angle), 0);
    }

    public static BlockPos offset(BlockPos origin, double side, double forward, double angle) {
        return origin.offset((int) Math.round(Math.cos(angle) * side - Math.sin(angle) * forward), 0,
                (int) Math.round(Math.sin(angle) * side + Math.cos(angle) * forward));
    }

    private static int hash(int x, int y, int z, int salt) {
        int value = salt ^ x * 73428767 ^ y * 912931 ^ z * 438289;
        value ^= value >>> 13;
        return value * 1274126177;
    }
}
