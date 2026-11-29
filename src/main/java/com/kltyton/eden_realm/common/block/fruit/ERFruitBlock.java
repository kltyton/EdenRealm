package com.kltyton.eden_realm.common.block.fruit;

import com.kltyton.bedrockruntime.api.block.shape.ModelShapeProvider;
import com.kltyton.eden_realm.ERConstants;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

public class ERFruitBlock extends Block {
    public static final IntegerProperty COUNT_3 = IntegerProperty.create("count", 1, 3);
    public static final IntegerProperty COUNT = IntegerProperty.create("count", 1, 4);
    public static final IntegerProperty COUNT_5 = IntegerProperty.create("count", 1, 5);
    public static final MapCodec<ERFruitBlock> CODEC = simpleCodec(ERFruitBlock::new);

    public ERFruitBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    public MapCodec<? extends ERFruitBlock> codec() {
        return CODEC;
    }

    public @Nullable IntegerProperty countProperty() {
        return null;
    }

    public int maxCount() {
        return 1;
    }

    public static @Nullable IntegerProperty countProperty(BlockState state) {
        return state.getBlock() instanceof ERFruitBlock fruit ? fruit.countProperty() : null;
    }

    public static int maxCount(BlockState state) {
        return state.getBlock() instanceof ERFruitBlock fruit ? fruit.maxCount() : 1;
    }

    public static int count(BlockState state) {
        IntegerProperty property = countProperty(state);
        return property != null && state.hasProperty(property) ? state.getValue(property) : 1;
    }

    public static String modelName(BlockState state) {
        String id = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
        return id + (countProperty(state) != null ? "_ground_" + count(state) : "_stage_4");
    }

    @Override
    protected boolean canBeReplaced(BlockState state, BlockPlaceContext context) {
        IntegerProperty property = countProperty();
        return property != null && count(state) < maxCount() && !context.isSecondaryUseActive()
                && context.getItemInHand().is(asItem());
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = context.getLevel().getBlockState(context.getClickedPos());
        IntegerProperty property = countProperty();
        return state.is(this) && property != null && state.hasProperty(property)
                ? state.setValue(property, Math.min(maxCount(), count(state) + 1)) : defaultBlockState();
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!player.getMainHandItem().isEmpty() || !player.mayBuild()) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel) {
            IntegerProperty property = countProperty();
            if (property == null || count(state) == 1) {
                level.removeBlock(pos, false);
            } else {
                level.setBlockAndUpdate(pos, state.setValue(property, count(state) - 1));
            }
            ItemStack fruit = new ItemStack(asItem());
            if (!player.addItem(fruit)) {
                player.drop(fruit, false);
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return ModelShapeProvider.shape(ERConstants.id("block/fruit/" + modelName(state)));
    }

    /** Authored ground fruit stacking up to 3 items per block (e.g. moon tide fruit). */
    public static final class Stacked3 extends ERFruitBlock {
        public static final MapCodec<Stacked3> CODEC = simpleCodec(Stacked3::new);

        public Stacked3(BlockBehaviour.Properties properties) {
            super(properties);
            registerDefaultState(defaultBlockState().setValue(COUNT_3, 1));
        }

        @Override
        public MapCodec<Stacked3> codec() {
            return CODEC;
        }

        @Override
        public IntegerProperty countProperty() {
            return COUNT_3;
        }

        @Override
        public int maxCount() {
            return 3;
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(COUNT_3);
        }
    }

    /** Authored ground fruit stacking up to 4 items per block. */
    public static final class Stacked extends ERFruitBlock {
        public static final MapCodec<Stacked> CODEC = simpleCodec(Stacked::new);

        public Stacked(BlockBehaviour.Properties properties) {
            super(properties);
            registerDefaultState(defaultBlockState().setValue(COUNT, 1));
        }

        @Override
        public MapCodec<Stacked> codec() {
            return CODEC;
        }

        @Override
        public IntegerProperty countProperty() {
            return COUNT;
        }

        @Override
        public int maxCount() {
            return 4;
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(COUNT);
        }
    }

    /** Authored ground fruit stacking up to 5 items per block (e.g. wind chime fruit). */
    public static final class Stacked5 extends ERFruitBlock {
        public static final MapCodec<Stacked5> CODEC = simpleCodec(Stacked5::new);

        public Stacked5(BlockBehaviour.Properties properties) {
            super(properties);
            registerDefaultState(defaultBlockState().setValue(COUNT_5, 1));
        }

        @Override
        public MapCodec<Stacked5> codec() {
            return CODEC;
        }

        @Override
        public IntegerProperty countProperty() {
            return COUNT_5;
        }

        @Override
        public int maxCount() {
            return 5;
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(COUNT_5);
        }
    }
}
