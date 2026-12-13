package com.kltyton.eden_realm.common.entity.ai.goal.deer;

import com.kltyton.eden_realm.common.entity.passive.deer.SpiritDeer;
import com.kltyton.eden_realm.registry.content.block.ERTerrainBlocks;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Allows a calm SpiritDeer to settle down in a quiet meadow or beneath tree shade,
 * folding its legs via {@code animation.spirit_deer.idle2} and resting in {@code animation.spirit_deer.sit}.
 */
public final class SpiritDeerRestGoal extends Goal {
    private enum Phase {
        SEEK_SHADE,
        RESTING
    }

    private final SpiritDeer deer;
    private Phase phase = Phase.RESTING;
    private @Nullable Vec3 restTarget;
    private int phaseTicks;
    private int restDuration;
    private int cooldownTicks = 120;

    public SpiritDeerRestGoal(SpiritDeer deer) {
        this.deer = deer;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (cooldownTicks > 0) {
            cooldownTicks--;
            return false;
        }
        if (!deer.onGround() || deer.isInWater() || deer.isRecentlyHurt() || deer.hasHerdAlarm()) {
            return false;
        }
        if (deer.isDisturbedByPlayer(11.0, 12.0, 5.0)) {
            return false;
        }
        if (deer.getRandom().nextInt(65) != 0) {
            return false;
        }
        if (isComfortableRestGround(deer.level(), deer.blockPosition()) && (hasCanopyOverhead(deer.level(), deer.blockPosition()) || deer.getRandom().nextBoolean())) {
            restTarget = null;
            return true;
        }
        restTarget = findShadedRestSpot();
        return restTarget != null || isComfortableRestGround(deer.level(), deer.blockPosition());
    }

    @Override
    public boolean canContinueToUse() {
        if (!deer.onGround() || deer.isInWater() || deer.isRecentlyHurt() || deer.hasHerdAlarm()) {
            return false;
        }
        if (deer.isDisturbedByPlayer(11.0, 12.0, 5.0)) {
            return false;
        }
        if (phase == Phase.SEEK_SHADE) {
            return phaseTicks < 110;
        }
        return phaseTicks < restDuration;
    }

    @Override
    public void start() {
        phaseTicks = 0;
        restDuration = 220 + deer.getRandom().nextInt(260);
        if (restTarget != null) {
            phase = Phase.SEEK_SHADE;
            deer.setBehaviorState(SpiritDeer.STATE_CALM);
            deer.getNavigation().moveTo(restTarget.x, restTarget.y, restTarget.z, 0.80);
        } else {
            beginResting();
        }
    }

    @Override
    public void tick() {
        phaseTicks++;
        if (phase == Phase.SEEK_SHADE) {
            if (restTarget == null
                    || deer.position().distanceToSqr(restTarget) < 1.6
                    || (deer.getNavigation().isDone() && phaseTicks > 10)) {
                deer.getNavigation().stop();
                if (isComfortableRestGround(deer.level(), deer.blockPosition())) {
                    beginResting();
                } else {
                    phaseTicks = 999;
                }
            }
            return;
        }

        deer.getNavigation().stop();
        // Occasional gentle glance while resting so the deer stays lifelike and aware.
        if (phaseTicks > 25 && phaseTicks % 70 == 0) {
            double yawRad = Math.toRadians(deer.getYRot() + (deer.getRandom().nextDouble() - 0.5) * 90.0);
            deer.getLookControl().setLookAt(
                    deer.getX() - Math.sin(yawRad) * 5.0,
                    deer.getEyeY() - 0.35,
                    deer.getZ() + Math.cos(yawRad) * 5.0,
                    12.0F, 10.0F);
        }
    }

    @Override
    public void stop() {
        deer.setBehaviorState(SpiritDeer.STATE_CALM);
        deer.getNavigation().stop();
        restTarget = null;
        cooldownTicks = 260 + deer.getRandom().nextInt(260);
    }

    private void beginResting() {
        phase = Phase.RESTING;
        phaseTicks = 0;
        deer.getNavigation().stop();
        deer.setBehaviorState(SpiritDeer.STATE_RESTING);
    }

    private @Nullable Vec3 findShadedRestSpot() {
        Level level = deer.level();
        BlockPos fallback = null;
        for (int attempt = 0; attempt < 14; attempt++) {
            double angle = deer.getRandom().nextDouble() * Math.PI * 2.0;
            double dist = 3.0 + deer.getRandom().nextDouble() * 5.5;
            int tx = Mth.floor(deer.getX() + Math.cos(angle) * dist);
            int tz = Mth.floor(deer.getZ() + Math.sin(angle) * dist);
            int baseY = Mth.floor(deer.getY());

            for (int dy = 2; dy >= -2; dy--) {
                BlockPos feet = new BlockPos(tx, baseY + dy, tz);
                if (!isComfortableRestGround(level, feet)) {
                    continue;
                }
                if (hasCanopyOverhead(level, feet)) {
                    return Vec3.atBottomCenterOf(feet);
                }
                if (fallback == null) {
                    fallback = feet;
                }
                break;
            }
        }
        return fallback != null ? Vec3.atBottomCenterOf(fallback) : null;
    }

    private static boolean hasCanopyOverhead(Level level, BlockPos feet) {
        for (int dy = 2; dy <= 7; dy++) {
            if (level.getBlockState(feet.above(dy)).is(BlockTags.LEAVES)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isComfortableRestGround(Level level, BlockPos feet) {
        BlockState atFeet = level.getBlockState(feet);
        BlockState above = level.getBlockState(feet.above());
        if (!atFeet.getFluidState().isEmpty()
                || !atFeet.getCollisionShape(level, feet).isEmpty()
                || !above.getCollisionShape(level, feet.above()).isEmpty()) {
            return false;
        }
        BlockState below = level.getBlockState(feet.below());
        return below.is(Blocks.GRASS_BLOCK)
                || below.is(ERTerrainBlocks.EDEN_GRASS_BLOCK.get())
                || below.is(Blocks.MOSS_BLOCK)
                || below.is(Blocks.PODZOL)
                || below.is(BlockTags.DIRT);
    }
}
