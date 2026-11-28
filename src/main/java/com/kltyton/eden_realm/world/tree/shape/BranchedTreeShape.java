package com.kltyton.eden_realm.world.tree.shape;

import com.kltyton.eden_realm.common.block.tree.ERWoodSet;
import com.kltyton.eden_realm.world.tree.TreeSpecies;
import com.kltyton.eden_realm.world.tree.shape.branch.BranchArchitecture;
import com.kltyton.eden_realm.world.tree.shape.foliage.BroadleafFoliage;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;

/** Places the species scaffold before attaching its leaf rows and branch-tip foliage. */
public final class BranchedTreeShape {
    private BranchedTreeShape() { }

    public static TreeShape create(ERWoodSet wood, TreeSpecies species, int height, RandomSource random) {
        return create(wood, species, height, random, 0);
    }

    public static TreeShape create(ERWoodSet wood, TreeSpecies species, int height, RandomSource random, int variant) {
        BranchArchitecture.Joint[] nodes = BranchArchitecture.create(wood, variant);
        BlockPos[] points = new BlockPos[nodes.length + 1];
        points[0] = BlockPos.ZERO;
        TreeShape shape = new TreeShape();
        double yaw = random.nextDouble() * Math.PI * 2;
        double cosine = Math.cos(yaw), sine = Math.sin(yaw);
        int mirror = random.nextBoolean() ? 1 : -1;
        double scale = height / ((species.minHeight() + species.maxHeight()) * .5);
        boolean largeTree = wood == ERWoodSet.KING_TREE || wood == ERWoodSet.ANCIENT_SPIRIT
                || wood == ERWoodSet.FIRMAMENT && variant > 0;
        double horizontalScale = largeTree ? 1 : switch (species.form()) {
            case SPREADING -> .72;
            case LAYERED -> .76;
            default -> .82;
        };
        if (!largeTree && variant > 0) horizontalScale += (1 - horizontalScale) * (variant == 1 ? .35 : .65);
        double spreadX = .94 + random.nextDouble() * .12;
        double spreadZ = .94 + random.nextDouble() * .12;
        int maximumRadius = switch (wood) {
            case KING_TREE -> 4;
            case ANCIENT_SPIRIT -> 3;
            case AMBER, MORNING_DEW, MIST_VINE, MOON_TIDE, TWILIGHT_POMEGRANATE -> 2;
            case FIRMAMENT -> variant > 0 ? 3 : 1;
            default -> 1;
        };

        for (int i = 0; i < nodes.length; i++) {
            BranchArchitecture.Joint node = nodes[i];
            double jitter = node.hasFoliage() ? .12 : .035;
            double localX = (node.x() + (random.nextDouble() - .5) * jitter)
                    * species.crownRadius() * scale * horizontalScale * spreadX * mirror;
            double localZ = (node.z() + (random.nextDouble() - .5) * jitter)
                    * species.crownRadius() * scale * horizontalScale * spreadZ;
            int y = (int) Math.round(node.y() * (height - 1));
            if (node.hasFoliage()) y = Math.clamp(y + random.nextInt(3) - 1, 1, height - 1);
            BlockPos end = new BlockPos((int) Math.round(localX * cosine - localZ * sine), y,
                    (int) Math.round(localX * sine + localZ * cosine));
            BlockPos start = points[node.parent()];
            points[i + 1] = end;
            int parentRadius = node.parent() == 0 ? species.trunkRadius() : nodes[node.parent() - 1].radius();
            if (node.hasFoliage()) parentRadius = Math.max(0, parentRadius - 1);
            parentRadius = Math.min(parentRadius, maximumRadius);
            int branchRadius = Math.min(node.radius(), maximumRadius);
            double bend = switch (wood) {
                case GLOOMLIGHT, FALLEN_BLOSSOM, WIND_CHIME_PINE -> .72;
                case BLAZING_FEATHER, MORNING_DEW, SACRED_LIGHT -> .25;
                default -> .45;
            };
            BlockPos control = new BlockPos((int) Math.round(start.getX() * (1 - bend) + end.getX() * bend),
                    (int) Math.round(start.getY() * .65 + end.getY() * .35),
                    (int) Math.round(start.getZ() * (1 - bend) + end.getZ() * bend));
            shape.curvedBranch(start, control, end, parentRadius, branchRadius);
            if (node.hasFoliage()) {
                double width = node.width() * scale * horizontalScale;
                double length = node.length() * scale * horizontalScale;
                double angle = start.getX() == end.getX() && start.getZ() == end.getZ() ? yaw
                        : Math.atan2(start.getX() - end.getX(), end.getZ() - start.getZ());
                BroadleafFoliage.place(wood, shape, end.above(), width, length, angle, random);
            }
        }
        if (wood == ERWoodSet.MORNING_DEW) {
            double center = height * .25;
            double halfHeight = height * .23;
            for (int y = 1; y < height * .56; y++) {
                double offset = (y - center) / halfHeight;
                int radius = Math.abs(offset) < .55 ? 2 : 1;
                shape.trunk(0, y, 0, radius);
            }
        }
        if (wood == ERWoodSet.FIRMAMENT && variant > 0) {
            for (int y = 0; y < height * .70; y++) {
                double taper = 1 - y / (height * .70);
                int radius = 1 + (int) Math.floor(2.5 * taper * taper);
                shape.trunk(0, y, 0, radius);
            }
        }
        int reach = switch (wood) {
            case KING_TREE -> 18;
            case ANCIENT_SPIRIT -> 14;
            case FALLEN_BLOSSOM -> 12;
            case MIST_VINE -> 11;
            case STARSHINE -> 10;
            case MOON_TIDE, TWILIGHT_POMEGRANATE, SACRED_LIGHT -> 7;
            case WIND_CHIME_PINE, RIDGE_PINE -> 6;
            case AMBER, HONEY_MAPLE, DRAGON_SCALE, BLAZING_FEATHER, GLOOMLIGHT -> 5;
            case GOLDEN_BEECH -> 4;
            case MORNING_DEW -> 7;
            case FIRMAMENT -> variant == 0 ? 3 : 7;
            default -> 0;
        };
        if (reach > 0) {
            int rise = switch (wood) {
                case KING_TREE -> 9;
                case ANCIENT_SPIRIT -> 7;
                case FALLEN_BLOSSOM, SACRED_LIGHT -> 6;
                case GOLDEN_BEECH -> 2;
                case FIRMAMENT -> variant == 0 ? 2 : 5;
                case STARSHINE, MIST_VINE, TWILIGHT_POMEGRANATE -> 5;
                default -> 3;
            };
            shape.buttress(largeTree ? species.trunkRadius() : 1,
                    Math.max(2, (int) Math.round(reach * scale * horizontalScale)),
                    Math.max(1, (int) Math.round(rise * scale)), random);
        }
        return shape;
    }
}
