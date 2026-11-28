package com.kltyton.eden_realm.world.feature;

import com.kltyton.eden_realm.registry.content.block.ERMeadowBlocks;
import com.kltyton.eden_realm.registry.content.block.ERTerrainBlocks;
import com.kltyton.eden_realm.world.terrain.SkyLandformDensity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/** Places complete tall flowers from the same island columns used by both previews. */
public final class SkyTerraceFlowers {
    private SkyTerraceFlowers() { }

    public static int colorAt(SkyLandformDensity.Column column, int x, int z) {
        if (!column.land() || column.biome() != 4 || column.terraceFlowerColor() < 0
                || column.water() > column.top() || column.top() + 2 > SkyLandformDensity.MIN_Y + SkyLandformDensity.HEIGHT
                || column.rockTop() > column.top() && column.rockBottom() < column.top() + 2) return -1;
        long value = x * 0x9E3779B97F4A7C15L ^ z * 0xC2B2AE3D27D4EB4FL;
        value = (value ^ (value >>> 30)) * 0xBF58476D1CE4E5B9L;
        value = (value ^ (value >>> 27)) * 0x94D049BB133111EBL;
        value ^= value >>> 31;
        return (value >>> 11) * 0x1.0p-53 < 0.88 ? column.terraceFlowerColor() : -1;
    }

    public static BlockState state(int color, DoubleBlockHalf half) {
        var flower = switch (color) {
            case 0 -> ERMeadowBlocks.TALL_PALE_PINK_CLOUD_FLOWER.get();
            case 1 -> ERMeadowBlocks.TALL_PINK_CLOUD_FLOWER.get();
            case 2 -> ERMeadowBlocks.TALL_PURPLE_CLOUD_FLOWER.get();
            case 3 -> ERMeadowBlocks.TALL_PALE_PURPLE_CLOUD_FLOWER.get();
            default -> throw new IllegalArgumentException("Unknown terrace flower color: " + color);
        };
        return flower.defaultBlockState().setValue(DoublePlantBlock.HALF, half);
    }

    public static void place(IcyFeatureArea area, BlockPos origin, SkyLandformDensity field) {
        for (int dz = 0; dz < 16; dz++) for (int dx = 0; dx < 16; dx++) {
            int x = origin.getX() + dx, z = origin.getZ() + dz;
            var column = field.sample(x, z);
            int color = colorAt(column, x, z);
            if (color < 0) continue;
            BlockPos lower = new BlockPos(x, column.top(), z);
            BlockState support = area.getBlockState(lower.below());
            if ((!support.is(ERTerrainBlocks.EDEN_GRASS_BLOCK.get())
                    && !support.is(ERTerrainBlocks.GRASS_COVERED_FLOATING_ISLAND_ROCK.get()))
                    || !area.getBlockState(lower).isAir() || !area.getBlockState(lower.above()).isAir()) continue;
            area.setBlock(lower, state(color, DoubleBlockHalf.LOWER), 2);
            area.setBlock(lower.above(), state(color, DoubleBlockHalf.UPPER), 2);
        }
    }
}
