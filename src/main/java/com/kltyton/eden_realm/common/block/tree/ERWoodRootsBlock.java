package com.kltyton.eden_realm.common.block.tree;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.MangroveRootsBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

public final class ERWoodRootsBlock extends MangroveRootsBlock {
    public static final MapCodec<ERWoodRootsBlock> CODEC = simpleCodec(ERWoodRootsBlock::new);

    public ERWoodRootsBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    public MapCodec<MangroveRootsBlock> codec() {
        return CODEC.xmap(block -> block, block -> (ERWoodRootsBlock) block);
    }

    @Override
    protected boolean skipRendering(BlockState state, BlockState neighborState, Direction direction) {
        return neighborState.is(this) && direction.getAxis() == Direction.Axis.Y;
    }
}
