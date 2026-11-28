package com.kltyton.eden_realm.world.tree;

import com.kltyton.eden_realm.common.block.plant.ERHangingPlantBlock;
import com.kltyton.eden_realm.common.block.tree.ERWoodSet;
import com.kltyton.eden_realm.registry.content.block.ERPlantBlocks;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;

public final class TreeDecorations {
    private TreeDecorations() { }

    public static void vines(WorldGenLevel level, ERWoodSet wood, Set<BlockPos> leaves, RandomSource random) {
        ERHangingPlantBlock vine = switch (wood) {
            case ANCIENT_SPIRIT -> ERPlantBlocks.ANCIENT_SPIRIT_VINE.get();
            case MIST_VINE -> ERPlantBlocks.MISTWOOD_VINE.get();
            case FALLEN_BLOSSOM -> ERPlantBlocks.FALLEN_BLOSSOM_VINE.get();
            default -> null;
        };
        if (vine == null) return;
        var candidates = TreeVineLayout.candidates(leaves).stream()
                .filter(pos -> TreePlacement.canWrite(level, pos) && level.isEmptyBlock(pos)).toList();
        for (TreeVineLayout.Vine planned : TreeVineLayout.plan(wood, candidates, random)) {
            BlockPos pos = planned.start();
            for (int part = 0; part < planned.length(); part++, pos = pos.below()) {
                if (!TreePlacement.canWrite(level, pos) || !level.isEmptyBlock(pos)) break;
                level.setBlock(pos, vine.defaultBlockState().setValue(ERHangingPlantBlock.TIP, true), 19);
                if (part > 0) level.setBlock(pos.above(), vine.defaultBlockState().setValue(ERHangingPlantBlock.TIP, false), 19);
            }
        }
    }
}
