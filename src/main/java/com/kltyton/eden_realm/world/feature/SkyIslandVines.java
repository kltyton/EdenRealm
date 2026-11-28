package com.kltyton.eden_realm.world.feature;

import com.kltyton.eden_realm.common.block.plant.ERHangingPlantBlock;
import com.kltyton.eden_realm.registry.content.block.ERSkyBlocks;
import com.kltyton.eden_realm.world.terrain.SkyLandformDensity;
import net.minecraft.core.BlockPos;

/** Places seed-stable vine chains below island surfaces without replacing terrain or clouds. */
public final class SkyIslandVines {
    private SkyIslandVines() { }

    public static int lengthBelow(SkyLandformDensity field, BlockPos ceiling) {
        var column = field.sample(ceiling.getX(), ceiling.getZ());
        int floor = field.cloudTop(ceiling.getX(), ceiling.getZ());
        for (var span : column.solidSpans()) {
            if (span.fromY() < ceiling.getY() && span.toY() >= ceiling.getY()) return 0;
            if (span.toY() <= ceiling.getY()) floor = Math.max(floor, span.toY());
        }
        if (column.rockTop() > column.rockBottom()) {
            if (column.rockBottom() < ceiling.getY() && column.rockTop() >= ceiling.getY()) return 0;
            if (column.rockTop() <= ceiling.getY()) floor = Math.max(floor, column.rockTop());
        }
        int available = ceiling.getY() - floor;
        return available > 0 ? Math.min(available,
                field.hangingVineLength(ceiling.getX(), ceiling.getZ())) : 0;
    }

    public static void place(IcyFeatureArea area, BlockPos origin, SkyLandformDensity field) {
        for (int dz = 0; dz < 16; dz++) for (int dx = 0; dx < 16; dx++) {
            int x = origin.getX() + dx, z = origin.getZ() + dz;
            var column = field.sample(x, z);
            for (var span : column.solidSpans()) {
                var ceiling = new BlockPos(x, span.fromY(), z);
                placeChain(area, ceiling, lengthBelow(field, ceiling));
            }
            if (column.rockTop() > column.rockBottom()) {
                var ceiling = new BlockPos(x, column.rockBottom(), z);
                placeChain(area, ceiling, lengthBelow(field, ceiling));
            }
        }
    }

    private static void placeChain(IcyFeatureArea area, BlockPos ceiling, int requestedLength) {
        if (requestedLength == 0 || !area.getBlockState(ceiling).blocksMotion()) return;
        int length = 0;
        while (length < requestedLength && area.getBlockState(ceiling.below(length + 1)).isAir()) length++;
        var vine = ERSkyBlocks.CLOUD_FLEECE_VINE.get().defaultBlockState();
        for (int i = 1; i <= length; i++) {
            area.setBlock(ceiling.below(i), vine.setValue(ERHangingPlantBlock.TIP, i == length), 2);
        }
    }
}
