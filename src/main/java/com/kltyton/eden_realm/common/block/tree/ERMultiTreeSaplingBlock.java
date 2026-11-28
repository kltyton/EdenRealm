package com.kltyton.eden_realm.common.block.tree;

import com.kltyton.eden_realm.world.tree.EdenTrees;
import com.kltyton.eden_realm.world.tree.TreePlacement;
import com.kltyton.eden_realm.world.tree.TreeSpecies;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.BlockState;

/** Sapling growth for wood sets with authored grouped tree forms. */
public final class ERMultiTreeSaplingBlock extends SaplingBlock {
    public static final MapCodec<ERMultiTreeSaplingBlock> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.STRING.comapFlatMap(ERMultiTreeSaplingBlock::woodFromId, ERWoodSet::id)
                    .fieldOf("wood").forGetter(block -> block.wood),
            propertiesCodec()
    ).apply(instance, ERMultiTreeSaplingBlock::new));

    private final ERWoodSet wood;

    public ERMultiTreeSaplingBlock(ERWoodSet wood, Properties properties) {
        super(grower(wood), properties);
        this.wood = wood;
    }

    private static TreeGrower grower(ERWoodSet wood) {
        return new TreeGrower(wood.registryName(), Optional.empty(), Optional.of(EdenTrees.configured(wood)), Optional.empty());
    }

    private static DataResult<ERWoodSet> woodFromId(String id) {
        for (ERWoodSet wood : ERWoodSet.values()) {
            if (wood.id().equals(id) && TreeSpecies.variantCount(wood) > 1) return DataResult.success(wood);
        }
        return DataResult.error(() -> "No multi-form tree species named " + id);
    }

    @Override
    public MapCodec<? extends SaplingBlock> codec() {
        return CODEC;
    }

    @Override
    public void advanceTree(ServerLevel level, BlockPos pos, BlockState state, RandomSource random) {
        if (state.getBlock() != this || state.getValue(STAGE) == 0) {
            super.advanceTree(level, pos, state, random);
            return;
        }

        int variantCount = TreeSpecies.variantCount(wood);
        List<BlockPos> participants = variantCount >= 3 ? findFourSaplings(level, pos) : null;
        if (participants == null) participants = findTwoSaplings(level, pos);
        if (participants == null) {
            super.advanceTree(level, pos, state, random);
            return;
        }

        int variant = participants.size() == 4 ? 2 : 1;
        if (variant >= variantCount) {
            super.advanceTree(level, pos, state, random);
            return;
        }
        growVariant(level, participants, variant, random);
    }

    private List<BlockPos> findFourSaplings(ServerLevel level, BlockPos pos) {
        for (int dx = -1; dx <= 0; dx++) {
            for (int dz = -1; dz <= 0; dz++) {
                BlockPos northwest = pos.offset(dx, 0, dz);
                List<BlockPos> group = List.of(northwest, northwest.east(), northwest.south(), northwest.east().south());
                if (group.stream().allMatch(candidate -> isSapling(level, candidate))) return group;
            }
        }
        return null;
    }

    private List<BlockPos> findTwoSaplings(ServerLevel level, BlockPos pos) {
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            BlockPos other = pos.relative(direction);
            if (isSapling(level, other)) {
                return pos.compareTo(other) <= 0 ? List.of(pos, other) : List.of(other, pos);
            }
        }
        return null;
    }

    private boolean isSapling(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.getBlock() == this && state.canSurvive(level, pos);
    }

    private void growVariant(ServerLevel level, List<BlockPos> participants, int variant, RandomSource random) {
        var feature = level.registryAccess().lookupOrThrow(Registries.CONFIGURED_FEATURE)
                .getOrThrow(EdenTrees.configured(wood, variant)).value();
        Map<BlockPos, BlockState> originalStates = new LinkedHashMap<>();
        for (BlockPos pos : participants) {
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() != this || !state.canSurvive(level, pos) || !TreePlacement.canWrite(level, pos)) return;
            originalStates.put(pos, state);
        }

        List<BlockPos> cleared = new ArrayList<>(participants.size());
        for (BlockPos pos : participants) {
            if (!level.setBlock(pos, Blocks.AIR.defaultBlockState(), 260)) {
                restore(level, originalStates, cleared);
                return;
            }
            cleared.add(pos);
        }

        boolean grown = false;
        try {
            grown = feature.place(level, level.getChunkSource().getGenerator(), random, participants.get(0));
        } finally {
            if (!grown) restore(level, originalStates, cleared);
        }
    }

    private static void restore(ServerLevel level, Map<BlockPos, BlockState> originalStates, List<BlockPos> cleared) {
        for (BlockPos pos : cleared) level.setBlock(pos, originalStates.get(pos), 260);
    }
}
