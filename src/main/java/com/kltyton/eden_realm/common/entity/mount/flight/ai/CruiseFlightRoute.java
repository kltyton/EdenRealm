package com.kltyton.eden_realm.common.entity.mount.flight.ai;

import java.util.function.Predicate;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Sustains an exploratory flight across several clear, connected air corridors. */
final class CruiseFlightRoute {
    private static final int MIN_FLIGHT_TICKS = 900;
    private static final int FLIGHT_VARIATION_TICKS = 901;
    private static final int LANDING_RETRY_TICKS = 40;
    private static final double MIN_TRAVEL = 384;
    private static final double WAYPOINT_REACH_SQUARED = 144;
    private static final int[] TURN_ANGLES = {0, 30, -30, 60, -60, 100, -100, 150, -150};
    private static final int[] LEG_LENGTHS = {128, 96, 64};

    private Vec3 heading = Vec3.ZERO;
    private @Nullable Vec3 lastPosition;
    private double altitude;
    private double travelled;
    private double requiredTravel;
    private int earliestLanding;
    private int finishAfter;
    private int nextLandingCheck;

    @Nullable Vec3 prepare(Mob mob, Predicate<Vec3> clearCorridor) {
        float yaw = mob.getYRot() + mob.getRandom().nextFloat() * 90 - 45;
        heading = Vec3.directionFromRotation(0, yaw);
        altitude = mob.getY() + 24 + mob.getRandom().nextInt(13);
        return next(mob, clearCorridor);
    }

    void start(Mob mob) {
        lastPosition = mob.position();
        travelled = 0;
        requiredTravel = MIN_TRAVEL + mob.getRandom().nextInt(385);
        earliestLanding = mob.tickCount + MIN_FLIGHT_TICKS;
        finishAfter = earliestLanding + mob.getRandom().nextInt(FLIGHT_VARIATION_TICKS);
        nextLandingCheck = earliestLanding;
    }

    void sample(Vec3 position) {
        if (lastPosition != null) travelled += position.subtract(lastPosition).horizontalDistance();
        lastPosition = position;
    }

    boolean reached(Vec3 position, Vec3 waypoint) {
        return position.distanceToSqr(waypoint) <= WAYPOINT_REACH_SQUARED;
    }

    boolean shouldSeekLanding(int tick) {
        if (tick < earliestLanding || tick < nextLandingCheck
                || tick < finishAfter && travelled < requiredTravel) return false;
        nextLandingCheck = tick + LANDING_RETRY_TICKS;
        return true;
    }

    @Nullable Vec3 next(Mob mob, Predicate<Vec3> clearCorridor) {
        Vec3 position = mob.position();
        float drift = mob.getRandom().nextFloat() * 24 - 12;
        Vec3 forward = heading.yRot((float) Math.toRadians(drift));
        double height = altitude + mob.getRandom().nextInt(7) - 3;
        for (int turn : TURN_ANGLES) {
            Vec3 direction = forward.yRot((float) Math.toRadians(turn));
            for (int length : LEG_LENGTHS) {
                Vec3 candidate = position.add(direction.scale(length));
                candidate = new Vec3(candidate.x, height, candidate.z);
                if (!clearCorridor.test(candidate)) continue;
                heading = direction;
                return candidate;
            }
        }
        return null;
    }

    @Nullable Vec3 landingSearch(Mob mob, Predicate<Vec3> clearCorridor) {
        if (heading.lengthSqr() < .5) heading = Vec3.directionFromRotation(0, mob.getYRot());
        altitude = mob.getY();
        return next(mob, clearCorridor);
    }

    void clear() {
        lastPosition = null;
        travelled = 0;
        requiredTravel = 0;
        earliestLanding = finishAfter = nextLandingCheck = 0;
    }
}
