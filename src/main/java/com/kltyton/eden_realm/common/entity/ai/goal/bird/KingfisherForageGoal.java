package com.kltyton.eden_realm.common.entity.ai.goal.bird;

import com.kltyton.eden_realm.common.entity.passive.bird.Kingfisher;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Natural ground-foraging loop: takes a few brisk steps on the ground, pauses alertly,
 * pecks the ground using the authored eat animation (2.75s), then optionally repeats 1-2 times.
 */
public final class KingfisherForageGoal extends Goal {
    private enum Phase { WALK_STEPS, ALERT_PAUSE, PECK, POST_PECK_PAUSE }

    private static final int PECK_DURATION_TICKS = 55; // Matches animation.kingfisher.eat length (2.75s).
    private static final int MAX_WALK_TICKS = 45;

    private final Kingfisher bird;
    private Phase phase = Phase.WALK_STEPS;
    private int phaseTicks;
    private int phaseTargetTicks;
    private int remainingCycles;
    private int cooldownTicks;
    private @Nullable Vec3 stepTarget;

    public KingfisherForageGoal(Kingfisher bird) {
        this.bird = bird;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (cooldownTicks > 0) {
            cooldownTicks--;
            return false;
        }
        if (!bird.onGround() || bird.isInWater()) {
            return false;
        }
        if (!isForageableSurface(bird.level().getBlockState(bird.blockPosition().below()))) {
            return false;
        }
        if (bird.getRandom().nextInt(26) != 0) {
            return false;
        }
        stepTarget = pickShortGroundStep();
        return stepTarget != null;
    }

    @Override
    public boolean canContinueToUse() {
        if (!bird.onGround() || bird.isInWater()) {
            return false;
        }
        return remainingCycles > 0 || phase != Phase.POST_PECK_PAUSE || phaseTicks < phaseTargetTicks;
    }

    @Override
    public void start() {
        bird.setFlightMode(false);
        bird.setPecking(false);
        remainingCycles = 1 + bird.getRandom().nextInt(3); // 1 to 3 short walk-and-peck bouts.
        enterWalkPhase(stepTarget);
    }

    @Override
    public void tick() {
        phaseTicks++;
        switch (phase) {
            case WALK_STEPS -> {
                boolean arrived = stepTarget == null
                        || bird.position().distanceToSqr(stepTarget) < 0.45
                        || bird.getNavigation().isDone()
                        || phaseTicks >= MAX_WALK_TICKS;
                if (arrived) {
                    bird.getNavigation().stop();
                    phase = Phase.ALERT_PAUSE;
                    phaseTicks = 0;
                    phaseTargetTicks = 7 + bird.getRandom().nextInt(12);
                    glanceSlightly();
                }
            }
            case ALERT_PAUSE -> {
                if (phaseTicks >= phaseTargetTicks) {
                    BlockState ground = bird.level().getBlockState(bird.blockPosition().below());
                    if (isForageableSurface(ground)) {
                        phase = Phase.PECK;
                        phaseTicks = 0;
                        phaseTargetTicks = PECK_DURATION_TICKS;
                        bird.getNavigation().stop();
                        bird.setPecking(true);
                    } else {
                        finishCycle();
                    }
                }
            }
            case PECK -> {
                bird.getNavigation().stop();
                // Subtle ground-peck sound cues synced with the rapid-pecking portion of animation.kingfisher.eat.
                if (phaseTicks == 14 || phaseTicks == 24 || phaseTicks == 34) {
                    BlockState ground = bird.level().getBlockState(bird.blockPosition().below());
                    bird.playSound(ground.getSoundType().getStepSound(), 0.14F, 1.55F + bird.getRandom().nextFloat() * 0.25F);
                }
                if (phaseTicks >= phaseTargetTicks) {
                    bird.setPecking(false);
                    finishCycle();
                }
            }
            case POST_PECK_PAUSE -> {
                if (phaseTicks >= phaseTargetTicks && remainingCycles > 0) {
                    Vec3 nextStep = pickShortGroundStep();
                    if (nextStep != null) {
                        enterWalkPhase(nextStep);
                    } else {
                        remainingCycles = 0;
                    }
                }
            }
        }
    }

    @Override
    public void stop() {
        bird.setPecking(false);
        bird.getNavigation().stop();
        stepTarget = null;
        cooldownTicks = 45 + bird.getRandom().nextInt(70);
    }

    private void enterWalkPhase(@Nullable Vec3 target) {
        phase = Phase.WALK_STEPS;
        phaseTicks = 0;
        stepTarget = target;
        bird.setPecking(false);
        if (target != null) {
            bird.getNavigation().moveTo(target.x, target.y, target.z, 1.05);
        }
    }

    private void finishCycle() {
        remainingCycles = Math.max(0, remainingCycles - 1);
        phase = Phase.POST_PECK_PAUSE;
        phaseTicks = 0;
        phaseTargetTicks = 10 + bird.getRandom().nextInt(16);
        glanceSlightly();
    }

    private void glanceSlightly() {
        float yawOffset = (bird.getRandom().nextFloat() - 0.5F) * 1.4F;
        double angle = (bird.getYRot() + 90.0F) * Mth.DEG_TO_RAD + yawOffset;
        bird.getLookControl().setLookAt(
                bird.getX() + Math.cos(angle) * 3.0,
                bird.getEyeY() + (bird.getRandom().nextDouble() - 0.5) * 0.4,
                bird.getZ() + Math.sin(angle) * 3.0,
                35.0F, 30.0F);
    }

    private @Nullable Vec3 pickShortGroundStep() {
        Level level = bird.level();
        BlockPos origin = bird.blockPosition();
        for (int attempt = 0; attempt < 10; attempt++) {
            double angle = bird.getRandom().nextDouble() * Math.PI * 2.0;
            double dist = 1.8 + bird.getRandom().nextDouble() * 3.2;
            int tx = Mth.floor(bird.getX() + Math.cos(angle) * dist);
            int tz = Mth.floor(bird.getZ() + Math.sin(angle) * dist);
            for (int dy = 1; dy >= -1; dy--) {
                BlockPos candidate = new BlockPos(tx, origin.getY() + dy, tz);
                BlockState below = level.getBlockState(candidate.below());
                if (isForageableSurface(below)
                        && level.isEmptyBlock(candidate)
                        && level.isEmptyBlock(candidate.above())
                        && !level.getFluidState(candidate).is(FluidTags.WATER)) {
                    return Vec3.atBottomCenterOf(candidate);
                }
            }
        }
        return null;
    }

    public static boolean isForageableSurface(BlockState state) {
        return state.is(BlockTags.DIRT)
                || state.is(BlockTags.SAND)
                || state.is(Blocks.GRAVEL)
                || state.is(Blocks.CLAY)
                || state.is(Blocks.MUD)
                || state.is(Blocks.MOSS_BLOCK)
                || state.is(Blocks.SNOW_BLOCK);
    }
}
