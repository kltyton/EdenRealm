package com.kltyton.eden_realm.world.spawn;

import com.kltyton.eden_realm.ERConstants;
import com.kltyton.eden_realm.common.entity.passive.pegasus.IceCrystalPegasus;
import com.kltyton.eden_realm.registry.EREntityTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;

public final class PegasusSpawning {
    private PegasusSpawning() { }

    public static void register(RegisterSpawnPlacementsEvent event) {
        event.register(EREntityTypes.ICE_CRYSTAL_PEGASUS.get(), SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, PegasusSpawning::canSpawn,
                RegisterSpawnPlacementsEvent.Operation.REPLACE);
    }

    private static boolean canSpawn(EntityType<IceCrystalPegasus> type, ServerLevelAccessor level,
                                    EntitySpawnReason reason, BlockPos pos, RandomSource random) {
        return level.getLevel().dimension().identifier().equals(ERConstants.id("sky_layer"))
                && (EntitySpawnReason.ignoresLightRequirements(reason) || level.getRawBrightness(pos, 0) > 8)
                && level.getBlockState(pos.below()).isValidSpawn(level, pos.below(), type);
    }
}
