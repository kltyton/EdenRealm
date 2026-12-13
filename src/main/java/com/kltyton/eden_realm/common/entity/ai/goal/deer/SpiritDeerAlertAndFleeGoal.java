package com.kltyton.eden_realm.common.entity.ai.goal.deer;

import com.kltyton.eden_realm.common.entity.passive.deer.SpiritDeer;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Realistic wild deer wariness: freezes upright and stares at an approaching threat first,
 * bolts in a fast bounding sprint if spooked/rushed/hurt, alerts nearby herd members,
 * and pauses briefly to look back once at a safe distance.
 */
public final class SpiritDeerAlertAndFleeGoal extends Goal {
    private static final double SPRINT_FLEE_DIST = 12.0;
    private static final double WALK_FLEE_DIST = 5.6;
    private static final double SNEAK_FLEE_DIST = 3.0;
    private static final double WALK_ALERT_DIST = 11.2;
    private static final double SNEAK_ALERT_DIST = 5.2;
    private static final double SAFE_DIST_SQ = 16.0 * 16.0;
    private static final double HERD_ALARM_RADIUS = 12.0;
    private static final double FLEE_SPEED = 1.72;

    private enum Phase {
        ALERT_FREEZE,
        FLEEING,
        LOOK_BACK
    }

    private final SpiritDeer deer;
    private Phase phase = Phase.ALERT_FREEZE;
    private @Nullable LivingEntity threatEntity;
    private @Nullable Vec3 threatPos;
    private @Nullable Vec3 fleeTarget;
    private int phaseTicks;
    private int phaseDuration;
    private int alertRelaxCooldown;

    public SpiritDeerAlertAndFleeGoal(SpiritDeer deer) {
        this.deer = deer;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (alertRelaxCooldown > 0) {
            alertRelaxCooldown--;
        }

        if (deer.isRecentlyHurt()) {
            LivingEntity attacker = deer.getLastHurtByMob();
            threatEntity = attacker;
            threatPos = attacker != null ? attacker.position() : deer.position().add(deer.getLookAngle());
            return prepareFlee();
        }

        if (deer.hasHerdAlarm()) {
            threatEntity = null;
            threatPos = deer.herdAlarmSource();
            deer.clearHerdAlarm();
            return prepareFlee();
        }

        Player player = deer.findNearestObservingPlayer(SPRINT_FLEE_DIST);
        if (player == null) {
            return false;
        }

        double distSq = deer.distanceToSqr(player);
        if (shouldBoltFrom(player, distSq)) {
            threatEntity = player;
            threatPos = player.position();
            return prepareFlee();
        }

        if (alertRelaxCooldown == 0 && shouldFreezeAlertFor(player, distSq)) {
            threatEntity = player;
            threatPos = player.position();
            phase = Phase.ALERT_FREEZE;
            phaseTicks = 0;
            phaseDuration = 45 + deer.getRandom().nextInt(36);
            return true;
        }

        return false;
    }

    @Override
    public boolean canContinueToUse() {
        return switch (phase) {
            case ALERT_FREEZE -> threatEntity != null && threatEntity.isAlive() && phaseTicks < phaseDuration;
            case FLEEING -> fleeTarget != null && phaseTicks < phaseDuration;
            case LOOK_BACK -> phaseTicks < phaseDuration;
        };
    }

    @Override
    public void start() {
        deer.getNavigation().stop();
        if (phase == Phase.FLEEING) {
            beginFleeSprint();
        } else {
            deer.setBehaviorState(SpiritDeer.STATE_ALERT);
        }
    }

    @Override
    public void tick() {
        phaseTicks++;
        if (threatEntity != null && threatEntity.isAlive()) {
            threatPos = threatEntity.position();
        }

        switch (phase) {
            case ALERT_FREEZE -> tickAlertFreeze();
            case FLEEING -> tickFleeing();
            case LOOK_BACK -> tickLookBack();
        }
    }

    @Override
    public void stop() {
        if (phase == Phase.ALERT_FREEZE) {
            alertRelaxCooldown = 60 + deer.getRandom().nextInt(40);
        }
        deer.getNavigation().stop();
        deer.setBehaviorState(SpiritDeer.STATE_CALM);
        threatEntity = null;
        threatPos = null;
        fleeTarget = null;
    }

    private void tickAlertFreeze() {
        deer.getNavigation().stop();
        deer.setBehaviorState(SpiritDeer.STATE_ALERT);

        if (deer.isRecentlyHurt() || deer.hasHerdAlarm()) {
            if (deer.hasHerdAlarm()) {
                threatPos = deer.herdAlarmSource();
                deer.clearHerdAlarm();
            }
            if (prepareFlee()) {
                beginFleeSprint();
                return;
            }
        }

        if (threatEntity instanceof Player player) {
            if (player.isCreative() || player.isSpectator()) {
                phaseTicks = phaseDuration;
                return;
            }
            double distSq = deer.distanceToSqr(player);
            if (shouldBoltFrom(player, distSq)) {
                if (prepareFlee()) {
                    beginFleeSprint();
                    return;
                }
            }
            if (distSq > (WALK_ALERT_DIST + 2.5) * (WALK_ALERT_DIST + 2.5)) {
                phaseTicks = phaseDuration;
                return;
            }
            deer.getLookControl().setLookAt(player, 35.0F, 28.0F);
        } else if (threatPos != null) {
            deer.getLookControl().setLookAt(threatPos.x, threatPos.y + 1.0, threatPos.z, 35.0F, 28.0F);
        }
    }

    private void tickFleeing() {
        deer.setBehaviorState(SpiritDeer.STATE_FLEEING);
        if (phaseTicks == 1 || (phaseTicks % 14 == 0 && deer.onGround())) {
            deer.level().playSound(null, deer.blockPosition(), SoundEvents.GRASS_STEP, SoundSource.NEUTRAL,
                    0.35F, 1.05F + deer.getRandom().nextFloat() * 0.2F);
        }

        if (fleeTarget != null && deer.position().distanceToSqr(fleeTarget) < 4.0) {
            if (threatPos != null && deer.position().distanceToSqr(threatPos) < SAFE_DIST_SQ && phaseTicks < phaseDuration - 20) {
                Vec3 further = pickFleePos(threatPos);
                if (further != null) {
                    fleeTarget = further;
                    deer.getNavigation().moveTo(further.x, further.y, further.z, FLEE_SPEED);
                    return;
                }
            }
            enterLookBack();
            return;
        }

        if (deer.getNavigation().isDone() && phaseTicks > 12) {
            enterLookBack();
        }
    }

    private void tickLookBack() {
        deer.getNavigation().stop();
        deer.setBehaviorState(SpiritDeer.STATE_ALERT);
        if (threatPos != null) {
            deer.getLookControl().setLookAt(threatPos.x, threatPos.y + 1.1, threatPos.z, 30.0F, 25.0F);
        }
        if (threatEntity instanceof Player player && !player.isCreative() && !player.isSpectator()) {
            double distSq = deer.distanceToSqr(player);
            if (shouldBoltFrom(player, distSq) && prepareFlee()) {
                beginFleeSprint();
            }
        }
    }

    private boolean prepareFlee() {
        Vec3 origin = threatPos != null ? threatPos : deer.position();
        Vec3 dest = pickFleePos(origin);
        if (dest == null) {
            return false;
        }
        fleeTarget = dest;
        phase = Phase.FLEEING;
        phaseTicks = 0;
        phaseDuration = 58 + deer.getRandom().nextInt(38);
        return true;
    }

    private void beginFleeSprint() {
        deer.setBehaviorState(SpiritDeer.STATE_FLEEING);
        if (fleeTarget != null) {
            deer.getNavigation().moveTo(fleeTarget.x, fleeTarget.y, fleeTarget.z, FLEE_SPEED);
        }
        if (threatPos != null) {
            notifyNearbyHerd(threatPos);
        }
    }

    private void enterLookBack() {
        deer.getNavigation().stop();
        phase = Phase.LOOK_BACK;
        phaseTicks = 0;
        phaseDuration = 22 + deer.getRandom().nextInt(20);
        deer.setBehaviorState(SpiritDeer.STATE_ALERT);
    }

    private @Nullable Vec3 pickFleePos(Vec3 origin) {
        for (int attempt = 0; attempt < 6; attempt++) {
            Vec3 candidate = DefaultRandomPos.getPosAway(deer, 18, 7, origin);
            if (candidate != null && candidate.distanceToSqr(origin) > deer.position().distanceToSqr(origin) + 16.0) {
                return candidate;
            }
        }
        return DefaultRandomPos.getPosAway(deer, 14, 6, origin);
    }

    private void notifyNearbyHerd(Vec3 origin) {
        AABB searchBox = deer.getBoundingBox().inflate(HERD_ALARM_RADIUS, 6.0, HERD_ALARM_RADIUS);
        List<SpiritDeer> peers = deer.level().getEntitiesOfClass(SpiritDeer.class, searchBox,
                other -> other != deer && other.isAlive() && !other.isFleeing());
        for (SpiritDeer peer : peers) {
            peer.triggerHerdAlarm(origin, 40);
        }
    }

    private static boolean shouldBoltFrom(Player player, double distSq) {
        if (player.isSprinting()) {
            return distSq <= SPRINT_FLEE_DIST * SPRINT_FLEE_DIST;
        }
        if (player.isShiftKeyDown()) {
            return distSq <= SNEAK_FLEE_DIST * SNEAK_FLEE_DIST;
        }
        return distSq <= WALK_FLEE_DIST * WALK_FLEE_DIST;
    }

    private static boolean shouldFreezeAlertFor(Player player, double distSq) {
        double threshold = player.isShiftKeyDown() ? SNEAK_ALERT_DIST : WALK_ALERT_DIST;
        return distSq <= threshold * threshold;
    }
}
