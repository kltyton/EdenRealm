package com.kltyton.eden_realm.world.tree;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.WorldGenLevel;

public final class TreePlacement {
    private TreePlacement() { }

    /** Reject candidates outside the region before ensureCanWrite emits a worldgen violation. */
    public static boolean canWrite(WorldGenLevel level, BlockPos pos) {
        return level.isInsideBuildHeight(pos)
                && (!(level instanceof WorldGenRegion region) || region.isWithinWriteZone(pos))
                && level.ensureCanWrite(pos);
    }
}
