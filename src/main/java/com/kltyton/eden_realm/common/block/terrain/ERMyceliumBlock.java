package com.kltyton.eden_realm.common.block.terrain;

import com.kltyton.eden_realm.ERConstants;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SpreadingSnowyBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

public final class ERMyceliumBlock extends SpreadingSnowyBlock {
    public static final MapCodec<ERMyceliumBlock> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            propertiesCodec(),
            ResourceKey.codec(Registries.BLOCK).optionalFieldOf("base_block", ERConstants.blockKey("eden_dirt"))
                    .forGetter(block -> block.baseBlock)
    ).apply(instance, ERMyceliumBlock::new));
    private final ResourceKey<Block> baseBlock;

    public ERMyceliumBlock(BlockBehaviour.Properties properties) {
        this(properties, ERConstants.blockKey("eden_dirt"));
    }

    public ERMyceliumBlock(BlockBehaviour.Properties properties, ResourceKey<Block> baseBlock) {
        super(properties, baseBlock);
        this.baseBlock = baseBlock;
    }

    @Override
    public MapCodec<ERMyceliumBlock> codec() {
        return CODEC;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        super.animateTick(state, level, pos, random);
        if (random.nextInt(10) == 0) {
            level.addParticle(
                    ParticleTypes.MYCELIUM,
                    pos.getX() + random.nextDouble(),
                    pos.getY() + 1.1,
                    pos.getZ() + random.nextDouble(),
                    0.0,
                    0.0,
                    0.0);
        }
    }
}
