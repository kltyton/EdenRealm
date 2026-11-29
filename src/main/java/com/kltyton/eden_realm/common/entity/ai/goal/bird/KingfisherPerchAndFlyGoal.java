package com.kltyton.eden_realm.common.entity.ai.goal.bird;

import com.kltyton.eden_realm.common.entity.passive.bird.Kingfisher;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Periodically takes short, naturalistic flights between elevated perches (tree foliage, logs, fences),
 * waterside banks, and open foraging ground so the kingfisher alternates naturally between perching,
 * flying, and ground foraging instead of hovering aimlessly.
 */
public final class KingfisherPerchAndFlyGoal extends Goal {
    private static final int MAX_FLIGHT_TICKS = 110;

    private final Kingfisher bird;
    private @Nullable Vec3 flightTarget;
    private int flightTicks;
    private int cooldownTicks;

    public KingfisherPerchAndFlyGoal(Kingfisher bird) {
        this.bird = bird;
        this.cooldownTicks = 40 + bird.getRandom().nextInt(60);
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (bird.isPecking()) {
            return false;
        }
        if (bird.isInWater()) {
            flightTarget = pickWatersideOrGroundSpot(true);
            return flightTarget != null;
        }
        if (cooldownTicks > 0) {
            cooldownTicks--;
            return false;
        }
        if (bird.getRandom().nextInt(45) != 0) {
            return false;
        }
        boolean perchedHigh = isPerched(bird.level().getBlockState(bird.blockPosition().below()));
        // If currently perched high, prefer flying down to waterside/ground to forage; if on ground, seek a perch or new bank.
        if (perchedHigh && bird.getRandom().nextFloat() < 0.65F) {
            flightTarget = pickWatersideOrGroundSpot(false);
        } else if (bird.getRandom().nextFloat() < 0.55F) {
            flightTarget = pickPerchSpot();
        }
        if (flightTarget == null) {
            flightTarget = pickWatersideOrGroundSpot(false);
        }
        return flightTarget != null;
    }

    @Override
    public boolean canContinueToUse() {
        if (flightTarget == null || flightTicks >= MAX_FLIGHT_TICKS) {
            return false;
        }
        if (bird.position().distanceToSqr(flightTarget) < 1.35) {
            return false;
        }
        return !bird.getNavigation().isDone() || flightTicks < 18;
    }

    @Override
    public void start() {
        flightTicks = 0;
        bird.setPecking(false);
        bird.setFlightMode(true);
        if (bird.onGround() || bird.isInWater()) {
            Vec3 motion = bird.getDeltaMovement();
            bird.setDeltaMovement(motion.x, Math.max(motion.y, 0.25), motion.z);
        }
        if (flightTarget != null) {
            bird.getNavigation().moveTo(flightTarget.x, flightTarget.y, flightTarget.z, 1.05);
        }
    }

    @Override
    public void tick() {
        flightTicks++;
        if (flightTarget != null && flightTicks % 15 == 0 && bird.getNavigation().isDone()) {
            bird.getNavigation().moveTo(flightTarget.x, flightTarget.y, flightTarget.z, 1.0);
        }
    }

    @Override
    public void stop() {
        flightTarget = null;
        bird.setFlightMode(false);
        cooldownTicks = 80 + bird.getRandom().nextInt(120);
    }

    private @Nullable Vec3 pickPerchSpot() {
        Level level = bird.level();
        BlockPos origin = bird.blockPosition();
        for (int attempt = 0; attempt < 18; attempt++) {
            double angle = bird.getRandom().nextDouble() * Math.PI * 2.0;
            double dist = 5.0 + bird.getRandom().nextDouble() * 11.0;
            int tx = Mth.floor(bird.getX() + Math.cos(angle) * dist);
            int tz = Mth.floor(bird.getZ() + Math.sin(angle) * dist);
            for (int dy = 7; dy >= -2; dy--) {
                BlockPos feet = new BlockPos(tx, origin.getY() + dy, tz);
                if (feet.distSqr(origin) < 16.0) {
                    continue;
                }
                BlockState below = level.getBlockState(feet.below());
                if (isPerched(below) && level.isEmptyBlock(feet) && level.isEmptyBlock(feet.above())) {
                    return Vec3.atBottomCenterOf(feet);
                }
            }
        }
        return null;
    }

    private @Nullable Vec3 pickWatersideOrGroundSpot(boolean escapingWater) {
        Level level = bird.level();
        BlockPos origin = bird.blockPosition();
        BlockPos fallback = null;
        for (int attempt = 0; attempt < 18; attempt++) {
            double angle = bird.getRandom().nextDouble() * Math.PI * 2.0;
            double dist = (escapingWater ? 4.0 : 6.0) + bird.getRandom().nextDouble() * 10.0;
            int tx = Mth.floor(bird.getX() + Math.cos(angle) * dist);
            int tz = Mth.floor(bird.getZ() + Math.sin(angle) * dist);
            for (int dy = 4; dy >= -6; dy--) {
                BlockPos feet = new BlockPos(tx, origin.getY() + dy, tz);
                BlockState below = level.getBlockState(feet.below());
                if (!KingfisherForageGoal.isForageableSurface(below)) {
                    continue;
                }
                if (!level.isEmptyBlock(feet) || !level.isEmptyBlock(feet.above())) {
                    continue;
                }
                if (level.getFluidState(feet).is(FluidTags.WATER)) {
                    continue;
                }
                if (hasNearbyWater(level, feet)) {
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

    private static boolean isPerched(BlockState state) {
        return state.is(BlockTags.LEAVES)
                || state.is(BlockTags.LOGS)
                || state.is(BlockTags.FENCES)
                || state.is(BlockTags.WALLS);
    }

    private static boolean hasNearbyWater(Level level, BlockPos pos) {
        for (int dx = -3; dx <= 3; dx += 3) {
            for (int dz = -3; dz <= 3; dz += 3) {
                if (level.getFluidState(pos.offset(dx, -1, dz)).is(FluidTags.WATER)) {
                    return true;
                }
            }
        }
        return false;
    }
}
