package com.kltyton.eden_realm.common.event.fruit;

import com.kltyton.eden_realm.common.block.fruit.ERHangingFruitBlock;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.piston.PistonStructureResolver;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.level.PistonEvent;

/** Detaches ripe hanging fruits only on actual piston disturbances; adjacent block placement does not detach them. */
public final class ERFruitDisturbance {
    private ERFruitDisturbance() {
    }

    public static void onPistonPost(PistonEvent.Post event) {
        if (event.getPistonMoveType() == PistonEvent.PistonMoveType.RETRACT
                && event.getLevel() instanceof ServerLevel level) {
            detach(level, captureAround(level, event.getFaceOffsetPos(), event.getState()));
        }
    }

    public static void onResolvedPiston(ServerLevel level, BlockPos pistonPos, Direction facing,
            PistonStructureResolver resolver) {
        BlockPos head = pistonPos.relative(facing);
        Map<BlockPos, BlockState> ripe = captureAround(level, head, level.getBlockState(head));
        for (BlockPos source : resolver.getToPush()) {
            BlockState moved = level.getBlockState(source);
            BlockPos destination = source.relative(resolver.getPushDirection());
            ripe.putAll(captureAround(level, source, moved));
            ripe.putAll(captureAround(level, destination, moved, level.getBlockState(destination)));
        }
        for (BlockPos destroyed : resolver.getToDestroy()) {
            capture(level, destroyed, ripe);
            ripe.putAll(captureAround(level, destroyed, level.getBlockState(destroyed)));
        }
        detach(level, ripe);
    }

    private static Map<BlockPos, BlockState> captureAround(ServerLevel level, BlockPos pos, BlockState... sources) {
        Map<BlockPos, BlockState> ripe = new LinkedHashMap<>();
        for (Direction direction : Direction.values()) {
            capture(level, pos.relative(direction), ripe);
        }
        ripe.entrySet().removeIf(entry -> {
            ERHangingFruitBlock fruit = (ERHangingFruitBlock) entry.getValue().getBlock();
            for (BlockState source : sources) {
                if (fruit.isSameFruit(source)) {
                    return true;
                }
            }
            return false;
        });
        return ripe;
    }

    private static void capture(ServerLevel level, BlockPos pos, Map<BlockPos, BlockState> ripe) {
        if (level.hasChunkAt(pos)) {
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof ERHangingFruitBlock && state.getValue(ERHangingFruitBlock.AGE) == 4) {
                ripe.put(pos.immutable(), state);
            }
        }
    }

    private static void detach(ServerLevel level, Map<BlockPos, BlockState> ripe) {
        ripe.forEach((pos, state) -> {
            if (level.hasChunkAt(pos) && level.getBlockState(pos).equals(state)) {
                ((ERHangingFruitBlock) state.getBlock()).detachRipe(level, pos);
            }
        });
    }
}
