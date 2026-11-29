package com.kltyton.eden_realm.common.entity.ai.goal.deer;

import com.kltyton.eden_realm.common.entity.passive.deer.SpiritDeer;
import com.kltyton.eden_realm.registry.content.block.ERTerrainBlocks;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Naturalistic deer grazing loop: walks unhurriedly a few paces to a grassy patch,
 * pauses cautiously to check surroundings, lowers its neck for the full 8-second
 * {@code animation.spirit_deer.eat} clip, and optionally moves on to graze another patch.
 */
public final class SpiritDeerGrazeGoal extends Goal {
    private static final int GRAZE_ANIMATION_TICKS = 160; // 8.0s animation.spirit_deer.eat

    private enum Phase {
        WALK_TO_PATCH,
        SCAN_PAUSE,
        GRAZING,
        POST_GRAZE_PAUSE
    }

    private final SpiritDeer deer;
    private Phase phase = Phase.WALK_TO_PATCH;
    private @Nullable Vec3 walkTarget;
    private int phaseTicks;
    private int phaseLimit;
    private int boutsRemaining;
    private int cooldownTicks;

    public SpiritDeerGrazeGoal(SpiritDeer deer) {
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
        if (deer.isDisturbedByPlayer(10.5, 12.0, 4.8)) {
            return false;
        }
        if (deer.getRandom().nextInt(28) != 0) {
            return false;
        }
        walkTarget = pickGrazeSpot();
        return walkTarget != null || isGrazeableSpot(deer.level(), deer.blockPosition());
    }

    @Override
    public boolean canContinueToUse() {
        if (!deer.onGround() || deer.isInWater() || deer.isRecentlyHurt() || deer.hasHerdAlarm()) {
            return false;
        }
        if (deer.isDisturbedByPlayer(10.5, 12.0, 4.8)) {
            return false;
        }
        return boutsRemaining > 0;
    }

    @Override
    public void start() {
        boutsRemaining = 1 + deer.getRandom().nextInt(2);
        if (walkTarget != null) {
            beginWalkPhase(walkTarget);
        } else {
            beginScanPause();
        }
    }

    @Override
    public void tick() {
        phaseTicks++;
        switch (phase) {
            case WALK_TO_PATCH -> {
                if (walkTarget == null
                        || deer.position().distanceToSqr(walkTarget) < 1.35
                        || (deer.getNavigation().isDone() && phaseTicks > 10)
                        || phaseTicks >= phaseLimit) {
                    deer.getNavigation().stop();
                    if (isGrazeableSpot(deer.level(), deer.blockPosition())) {
                        beginScanPause();
                    } else {
                        boutsRemaining = 0;
                    }
                }
            }
            case SCAN_PAUSE -> {
                if (phaseTicks == 1) {
                    double yawRad = Math.toRadians(deer.getYRot() + (deer.getRandom().nextBoolean() ? 38.0 : -38.0));
                    deer.getLookControl().setLookAt(
                            deer.getX() - Math.sin(yawRad) * 4.5,
                            deer.getEyeY(),
                            deer.getZ() + Math.cos(yawRad) * 4.5,
                            18.0F, 12.0F);
                }
                if (phaseTicks >= phaseLimit) {
                    beginGrazing();
                }
            }
            case GRAZING -> {
                deer.getNavigation().stop();
                if (phaseTicks == 38 || phaseTicks == 78 || phaseTicks == 118) {
                    deer.level().playSound(null, deer.blockPosition(), SoundEvents.GRASS_HIT, SoundSource.NEUTRAL,
                            0.22F, 0.95F + deer.getRandom().nextFloat() * 0.25F);
                }
                if (phaseTicks >= phaseLimit) {
                    deer.setBehaviorState(SpiritDeer.STATE_CALM);
                    beginPostGrazePause();
                }
            }
            case POST_GRAZE_PAUSE -> {
                if (phaseTicks >= phaseLimit) {
                    boutsRemaining--;
                    if (boutsRemaining > 0) {
                        Vec3 nextSpot = pickGrazeSpot();
                        if (nextSpot != null) {
                            beginWalkPhase(nextSpot);
                        } else {
                            boutsRemaining = 0;
                        }
                    }
                }
            }
        }
    }

    @Override
    public void stop() {
        deer.setBehaviorState(SpiritDeer.STATE_CALM);
        deer.getNavigation().stop();
        walkTarget = null;
        cooldownTicks = 90 + deer.getRandom().nextInt(120);
    }

    private void beginWalkPhase(Vec3 target) {
        phase = Phase.WALK_TO_PATCH;
        phaseTicks = 0;
        phaseLimit = 95;
        walkTarget = target;
        deer.setBehaviorState(SpiritDeer.STATE_CALM);
        deer.getNavigation().moveTo(target.x, target.y, target.z, 0.82);
    }

    private void beginScanPause() {
        phase = Phase.SCAN_PAUSE;
        phaseTicks = 0;
        phaseLimit = 16 + deer.getRandom().nextInt(22);
        deer.setBehaviorState(SpiritDeer.STATE_CALM);
        deer.getNavigation().stop();
    }

    private void beginGrazing() {
        phase = Phase.GRAZING;
        phaseTicks = 0;
        phaseLimit = GRAZE_ANIMATION_TICKS;
        deer.getNavigation().stop();
        deer.setBehaviorState(SpiritDeer.STATE_GRAZING);
    }

    private void beginPostGrazePause() {
        phase = Phase.POST_GRAZE_PAUSE;
        phaseTicks = 0;
        phaseLimit = 22 + deer.getRandom().nextInt(28);
        deer.setBehaviorState(SpiritDeer.STATE_CALM);
    }

    private @Nullable Vec3 pickGrazeSpot() {
        Level level = deer.level();
        for (int attempt = 0; attempt < 12; attempt++) {
            double angle = deer.getRandom().nextDouble() * Math.PI * 2.0;
            double dist = 2.6 + deer.getRandom().nextDouble() * 4.8;
            int tx = Mth.floor(deer.getX() + Math.cos(angle) * dist);
            int tz = Mth.floor(deer.getZ() + Math.sin(angle) * dist);
            int baseY = Mth.floor(deer.getY());

            for (int dy = 2; dy >= -2; dy--) {
                BlockPos feet = new BlockPos(tx, baseY + dy, tz);
                if (isGrazeableSpot(level, feet)) {
                    return Vec3.atBottomCenterOf(feet);
                }
            }
        }
        return null;
    }

    private static boolean isGrazeableSpot(Level level, BlockPos feet) {
        BlockState atFeet = level.getBlockState(feet);
        BlockState above = level.getBlockState(feet.above());
        if (!above.getCollisionShape(level, feet.above()).isEmpty()) {
            return false;
        }
        if (!atFeet.getFluidState().isEmpty()) {
            return false;
        }
        if (!atFeet.getCollisionShape(level, feet).isEmpty()) {
            return false;
        }
        BlockState below = level.getBlockState(feet.below());
        if (!below.isSolidRender()) {
            return false;
        }
        if (atFeet.is(Blocks.SHORT_GRASS) || atFeet.is(Blocks.TALL_GRASS) || atFeet.is(Blocks.FERN)
                || atFeet.is(Blocks.LARGE_FERN) || atFeet.is(BlockTags.FLOWERS)) {
            return true;
        }
        return below.is(Blocks.GRASS_BLOCK)
                || below.is(ERTerrainBlocks.EDEN_GRASS_BLOCK.get())
                || below.is(Blocks.MOSS_BLOCK)
                || below.is(Blocks.PODZOL)
                || below.is(Blocks.DIRT)
                || below.is(BlockTags.DIRT);
    }
}
