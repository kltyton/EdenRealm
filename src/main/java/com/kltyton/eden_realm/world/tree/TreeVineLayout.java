package com.kltyton.eden_realm.world.tree;

import com.kltyton.eden_realm.common.block.tree.ERWoodSet;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;

/** Pure candidate selection and length planning for authored tree vines. */
public final class TreeVineLayout {
    public record Vine(BlockPos start, int length) { }

    private static final Comparator<BlockPos> POSITION_ORDER = Comparator.<BlockPos>comparingInt(BlockPos::getX)
            .thenComparingInt(BlockPos::getZ).thenComparingInt(BlockPos::getY);

    private TreeVineLayout() { }

    public static boolean supports(ERWoodSet wood) {
        return textureId(wood) != null;
    }

    public static String textureId(ERWoodSet wood) {
        return switch (wood) {
            case ANCIENT_SPIRIT -> "ancient_spirit_vine";
            case MIST_VINE -> "mistwood_vine";
            case FALLEN_BLOSSOM -> "fallen_blossom_vine";
            default -> null;
        };
    }

    public static List<BlockPos> candidates(Collection<BlockPos> leaves) {
        var candidates = new ArrayList<BlockPos>(leaves.size());
        for (BlockPos leaf : leaves) candidates.add(leaf.below());
        candidates.sort(POSITION_ORDER);
        return candidates;
    }

    public static List<Vine> plan(ERWoodSet wood, Collection<BlockPos> availableCandidates, RandomSource random) {
        if (!supports(wood)) return List.of();
        var candidates = new ArrayList<>(availableCandidates);
        candidates.sort(POSITION_ORDER);
        var selected = new ArrayList<BlockPos>();
        var vines = new ArrayList<Vine>();
        int limit = wood == ERWoodSet.ANCIENT_SPIRIT ? 22 : 28;
        while (!candidates.isEmpty() && selected.size() < limit) {
            BlockPos start = candidates.remove(random.nextInt(candidates.size()));
            boolean crowded = false;
            for (BlockPos other : selected) {
                int dx = start.getX() - other.getX();
                int dz = start.getZ() - other.getZ();
                if (dx * dx + dz * dz < 9) {
                    crowded = true;
                    break;
                }
            }
            if (crowded) continue;
            selected.add(start);
            int length = wood == ERWoodSet.ANCIENT_SPIRIT ? 3 + random.nextInt(6) : 4 + random.nextInt(9);
            vines.add(new Vine(start, length));
        }
        return List.copyOf(vines);
    }
}
