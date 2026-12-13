package com.kltyton.eden_realm.world.spawn;

import com.kltyton.eden_realm.ERConstants;
import com.kltyton.eden_realm.common.entity.passive.unicorn.UnicornEntity;
import com.kltyton.eden_realm.common.entity.passive.unicorn.UnicornVariant;
import com.kltyton.eden_realm.registry.EREntityTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;

public final class UnicornSpawning {
    private UnicornSpawning() { }

    public static void register(RegisterSpawnPlacementsEvent event) {
        for (UnicornVariant variant : UnicornVariant.values()) {
            event.register(EREntityTypes.unicorn(variant).get(), SpawnPlacementTypes.ON_GROUND,
                    Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, UnicornSpawning::canSpawn,
                    RegisterSpawnPlacementsEvent.Operation.REPLACE);
        }
    }

    private static boolean canSpawn(EntityType<UnicornEntity> type, ServerLevelAccessor level,
                                    EntitySpawnReason reason, BlockPos pos, RandomSource random) {
        return level.getLevel().dimension().identifier().equals(ERConstants.id("sky_layer"))
                && (EntitySpawnReason.ignoresLightRequirements(reason) || level.getRawBrightness(pos, 0) > 8)
                && level.getBlockState(pos.below()).isValidSpawn(level, pos.below(), type);
    }
}
