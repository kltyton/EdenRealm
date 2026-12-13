package com.kltyton.eden_realm.common.block.plant.aquatic;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.LiquidBlockContainer;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * Vertically stackable underwater seaweed that adapts its segment shape automatically:
 * 1 block: SINGLE; 2 blocks: BOTTOM + TOP; 3+ blocks: BOTTOM + MIDDLE... + TOP.
 */
public final class ERSeaweedBlock extends Block implements BonemealableBlock, LiquidBlockContainer {
    public static final MapCodec<ERSeaweedBlock> CODEC = simpleCodec(ERSeaweedBlock::new);
    public static final EnumProperty<Segment> SEGMENT = EnumProperty.create("segment", Segment.class);
    private static final VoxelShape SHAPE = Block.column(14.0, 0.0, 16.0);

    public ERSeaweedBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(SEGMENT, Segment.SINGLE));
    }

    @Override
    public MapCodec<ERSeaweedBlock> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockPos belowPos = pos.below();
        BlockState below = level.getBlockState(belowPos);
        if (below.is(this)) {
            return true;
        }
        return below.isFaceSturdy(level, belowPos, Direction.UP) && !below.is(BlockTags.CANNOT_SUPPORT_KELP);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        FluidState fluid = level.getFluidState(pos);
        if (!fluid.is(FluidTags.WATER) || !fluid.isFull()) {
            return null;
        }
        BlockState candidate = stateForColumn(level, pos);
        return candidate.canSurvive(level, pos) ? candidate : null;
    }

    @Override
    protected BlockState updateShape(
            BlockState state,
            LevelReader level,
            ScheduledTickAccess ticks,
            BlockPos pos,
            Direction directionToNeighbour,
            BlockPos neighbourPos,
            BlockState neighbourState,
            RandomSource random) {
        if (!state.canSurvive(level, pos)) {
            return Blocks.AIR.defaultBlockState();
        }
        ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        return stateForColumn(level, pos);
    }

    @Override
    protected InteractionResult useItemOn(
            ItemStack stack,
            BlockState state,
            Level level,
            BlockPos pos,
            Player player,
            InteractionHand hand,
            BlockHitResult hit) {
        if (!stack.is(asItem())) {
            return super.useItemOn(stack, state, level, pos, player, hand, hit);
        }
        BlockPos top = findColumnTop(level, pos);
        BlockPos target = top.above();
        if (!level.isInWorldBounds(target) || !isFullWater(level, target)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            BlockState placed = stateForColumn(level, target);
            level.setBlockAndUpdate(target, placed);
            SoundType sound = getSoundType(placed, level, target, player);
            level.playSound(null, target, sound.getPlaceSound(), SoundSource.BLOCKS,
                    (sound.getVolume() + 1.0F) / 2.0F, sound.getPitch() * 0.8F);
            stack.consume(1, player);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        return Fluids.WATER.getSource(false);
    }

    @Override
    public boolean canPlaceLiquid(
            @Nullable LivingEntity user,
            BlockGetter level,
            BlockPos pos,
            BlockState state,
            Fluid type) {
        return false;
    }

    @Override
    public boolean placeLiquid(LevelAccessor level, BlockPos pos, BlockState state, FluidState fluidState) {
        return false;
    }

    @Override
    public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
        BlockPos target = findColumnTop(level, pos).above();
        return level.isInsideBuildHeight(target) && isFullWater(level, target);
    }

    @Override
    public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
        return true;
    }

    @Override
    public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
        BlockPos target = findColumnTop(level, pos).above();
        if (level.isInsideBuildHeight(target) && isFullWater(level, target)) {
            level.setBlockAndUpdate(target, stateForColumn(level, target));
        }
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(SEGMENT);
    }

    private BlockState stateForColumn(LevelReader level, BlockPos pos) {
        boolean hasBelow = level.getBlockState(pos.below()).is(this);
        boolean hasAbove = level.getBlockState(pos.above()).is(this);
        Segment segment;
        if (hasBelow && hasAbove) {
            segment = Segment.MIDDLE;
        } else if (hasBelow) {
            segment = Segment.TOP;
        } else if (hasAbove) {
            segment = Segment.BOTTOM;
        } else {
            segment = Segment.SINGLE;
        }
        return defaultBlockState().setValue(SEGMENT, segment);
    }

    private BlockPos findColumnTop(LevelReader level, BlockPos pos) {
        BlockPos.MutableBlockPos cursor = pos.mutable();
        while (level.isInsideBuildHeight(cursor.getY() + 1) && level.getBlockState(cursor.above()).is(this)) {
            cursor.move(Direction.UP);
        }
        return cursor.immutable();
    }

    private static boolean isFullWater(LevelReader level, BlockPos pos) {
        BlockState existing = level.getBlockState(pos);
        FluidState fluid = level.getFluidState(pos);
        return existing.is(Blocks.WATER) && fluid.is(FluidTags.WATER) && fluid.isFull();
    }

    public enum Segment implements StringRepresentable {
        SINGLE("single"),
        BOTTOM("bottom"),
        MIDDLE("middle"),
        TOP("top");

        private final String serialized;

        Segment(String serialized) {
            this.serialized = serialized;
        }

        @Override
        public String getSerializedName() {
            return serialized;
        }
    }
}
