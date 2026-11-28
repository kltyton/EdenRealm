package com.kltyton.eden_realm.common.block.plant;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/** Low cold-climate plants that also root on a full snow block. */
public final class ERColdTolerantBushBlock extends ERShapedBushBlock {
    public static final MapCodec<ERColdTolerantBushBlock> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                    Codec.DOUBLE.fieldOf("shape_width").forGetter(block -> block.shapeWidth),
                    Codec.DOUBLE.fieldOf("shape_height").forGetter(block -> block.shapeHeight),
                    propertiesCodec())
            .apply(instance, ERColdTolerantBushBlock::new));

    public ERColdTolerantBushBlock(double shapeWidth, double shapeHeight, BlockBehaviour.Properties properties) {
        super(shapeWidth, shapeHeight, properties);
    }

    @Override
    public MapCodec<ERColdTolerantBushBlock> codec() {
        return CODEC;
    }

    @Override
    protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
        return state.is(Blocks.SNOW_BLOCK) || super.mayPlaceOn(state, level, pos);
    }

}
