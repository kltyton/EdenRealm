package com.kltyton.eden_realm.common.entity.ai.goal.bird;

import com.kltyton.eden_realm.common.entity.passive.bird.Kingfisher;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Flushes a wild kingfisher upward and away into flight when startled by a nearby threat or damage. */
public final class KingfisherStartleGoal extends Goal {
    private static final double WALK_STARTLE_DIST = 4.2;
    private static final double SPRINT_STARTLE_DIST = 6.8;
    private static final int MAX_FLIGHT_TICKS = 75;

    private final Kingfisher bird;
    private @Nullable Vec3 escapeTarget;
    private int flightTicks;
    private int cooldownTicks;

    public KingfisherStartleGoal(Kingfisher bird) {
        this.bird = bird;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (cooldownTicks > 0) {
            cooldownTicks--;
            return false;
        }
        LivingEntity threat = findThreat();
        if (threat == null) {
            return false;
        }
        escapeTarget = pickEscapeTarget(threat);
        return escapeTarget != null;
    }

    @Override
    public boolean canContinueToUse() {
        if (escapeTarget == null || flightTicks >= MAX_FLIGHT_TICKS) {
            return false;
        }
        if (bird.position().distanceToSqr(escapeTarget) < 2.25) {
            return false;
        }
        return !bird.getNavigation().isDone() || flightTicks < 16;
    }

    @Override
    public void start() {
        flightTicks = 0;
        bird.setPecking(false);
        bird.setFlightMode(true);
        if (bird.onGround() || bird.isInWater()) {
            Vec3 motion = bird.getDeltaMovement();
            bird.setDeltaMovement(motion.x, Math.max(motion.y, 0.30), motion.z);
        }
        if (escapeTarget != null) {
            bird.getNavigation().moveTo(escapeTarget.x, escapeTarget.y, escapeTarget.z, 1.35);
        }
    }

    @Override
    public void tick() {
        flightTicks++;
        if (escapeTarget != null && flightTicks % 10 == 0 && bird.getNavigation().isDone()) {
            bird.getNavigation().moveTo(escapeTarget.x, escapeTarget.y, escapeTarget.z, 1.3);
        }
    }

    @Override
    public void stop() {
        escapeTarget = null;
        cooldownTicks = 40 + bird.getRandom().nextInt(35);
        bird.setFlightMode(false);
    }

    private @Nullable LivingEntity findThreat() {
        LivingEntity attacker = bird.getLastHurtByMob();
        if (attacker != null && attacker.isAlive() && bird.tickCount - bird.getLastHurtByMobTimestamp() < 45) {
            return attacker;
        }
        if (!bird.onGround() && !bird.isInWater()) {
            return null;
        }
        Player nearest = bird.level().getNearestPlayer(bird, SPRINT_STARTLE_DIST);
        if (nearest == null || nearest.isCreative() || nearest.isSpectator() || nearest.isShiftKeyDown()) {
            return null;
        }
        double distSq = bird.distanceToSqr(nearest);
        double threshold = nearest.isSprinting() ? SPRINT_STARTLE_DIST : WALK_STARTLE_DIST;
        return distSq <= threshold * threshold ? nearest : null;
    }

    private @Nullable Vec3 pickEscapeTarget(LivingEntity threat) {
        Level level = bird.level();
        Vec3 away = bird.position().subtract(threat.position());
        double baseAngle = away.horizontalDistanceSqr() > 1.0e-4
                ? Mth.atan2(away.z, away.x)
                : bird.getRandom().nextDouble() * Math.PI * 2.0;

        BlockPos bestPerch = null;
        BlockPos fallbackAir = null;
        for (int attempt = 0; attempt < 14; attempt++) {
            double angle = baseAngle + (bird.getRandom().nextDouble() - 0.5) * 1.35;
            double dist = 9.0 + bird.getRandom().nextDouble() * 7.0;
            int tx = Mth.floor(bird.getX() + Math.cos(angle) * dist);
            int tz = Mth.floor(bird.getZ() + Math.sin(angle) * dist);
            int baseY = Mth.floor(bird.getY()) + 3 + bird.getRandom().nextInt(5);

            // Prefer landing on a nearby tree/fence perch along the escape direction.
            for (int dy = 4; dy >= -4; dy--) {
                BlockPos feet = new BlockPos(tx, baseY + dy, tz);
                BlockState below = level.getBlockState(feet.below());
                if ((below.is(BlockTags.LEAVES) || below.is(BlockTags.LOGS) || below.is(BlockTags.FENCES))
                        && level.isEmptyBlock(feet) && level.isEmptyBlock(feet.above())) {
                    bestPerch = feet;
                    break;
                }
            }
            if (bestPerch != null) {
                break;
            }
            BlockPos air = new BlockPos(tx, baseY, tz);
            if (fallbackAir == null && level.isEmptyBlock(air) && level.isEmptyBlock(air.above())) {
                fallbackAir = air;
            }
        }
        BlockPos chosen = bestPerch != null ? bestPerch : fallbackAir;
        return chosen != null ? Vec3.atBottomCenterOf(chosen) : null;
    }
}
