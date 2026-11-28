package com.kltyton.eden_realm.common.entity.mount.flight;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;

/** Distinguishes a ground jump's return arc from a sustained fall beyond its launch surface. */
public final class AirborneFlightTrigger {
    private static final int MIN_AIR_TICKS = 10;
    private static final int MIN_DESCENDING_TICKS = 4;
    private static final double JUMP_EXIT_DROP = 1;
    private int lastTick = Integer.MIN_VALUE;
    private int airTicks;
    private int descendingTicks;
    private double previousY;
    private double launchY;
    private boolean jumping;

    public void reset() {
        lastTick = Integer.MIN_VALUE;
        airTicks = descendingTicks = 0;
        jumping = false;
    }

    public boolean update(Mob entity) {
        if (!update(entity.tickCount, entity.getY(), entity.onGround())) return false;
        AABB bounds = entity.getBoundingBox();
        AABB belowFeet = new AABB(bounds.minX, bounds.minY - 1, bounds.minZ,
                bounds.maxX, bounds.minY, bounds.maxZ);
        return !entity.level().getBlockCollisions(entity, belowFeet).iterator().hasNext();
    }

    public boolean update(int tick, double y, boolean onGround) {
        if (lastTick == Integer.MIN_VALUE || tick != lastTick + 1 || Math.abs(y - previousY) > 16) {
            reset();
            launchY = previousY = y;
        }
        double rise = y - previousY;
        previousY = y;
        lastTick = tick;
        if (onGround) {
            launchY = y;
            airTicks = descendingTicks = 0;
            jumping = false;
            return false;
        }
        airTicks++;
        // The server receives accepted vehicle positions, not the local horse's jump impulse.
        if (descendingTicks == 0 && y > launchY + .05) jumping = true;
        if (rise < -.01) descendingTicks++;
        else if (rise > .01) descendingTicks = 0;
        return airTicks >= MIN_AIR_TICKS && descendingTicks >= MIN_DESCENDING_TICKS
                && (!jumping || y < launchY - JUMP_EXIT_DROP);
    }
}
