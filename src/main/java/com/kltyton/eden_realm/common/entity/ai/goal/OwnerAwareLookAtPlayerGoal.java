package com.kltyton.eden_realm.common.entity.ai.goal;

import java.util.EnumSet;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

public class OwnerAwareLookAtPlayerGoal<T extends Mob & OwnableEntity> extends Goal {
    private static final int SCAN_INTERVAL = 4;

    private final T mob;
    private final double acquireRadius;
    private final double keepRadius;
    private final BooleanSupplier active;
    private final Consumer<@Nullable Player> onTarget;
    private @Nullable Player target;
    private int nextScanTick;

    public OwnerAwareLookAtPlayerGoal(T mob, double acquireRadius, double keepRadius,
                                      BooleanSupplier active, Consumer<@Nullable Player> onTarget) {
        this.mob = mob;
        this.acquireRadius = acquireRadius;
        this.keepRadius = keepRadius;
        this.active = active;
        this.onTarget = onTarget;
        this.setFlags(EnumSet.of(Goal.Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (!this.active.getAsBoolean()) {
            this.setTarget(null);
            return false;
        }
        if (!this.isValid(this.target, this.keepRadius) || this.mob.tickCount >= this.nextScanTick) {
            this.scan();
        }
        return this.isValid(this.target, this.keepRadius);
    }

    @Override
    public boolean canContinueToUse() {
        return this.active.getAsBoolean() && this.isValid(this.target, this.keepRadius);
    }

    @Override
    public void stop() {
        this.setTarget(null);
    }

    @Override
    public void tick() {
        if (this.mob.tickCount >= this.nextScanTick) {
            this.scan();
        }
        if (this.target != null) {
            this.mob.getLookControl().setLookAt(this.target, this.mob.getHeadRotSpeed(), this.mob.getMaxHeadXRot());
        }
    }

    private void scan() {
        this.nextScanTick = this.mob.tickCount + SCAN_INTERVAL;
        this.setTarget(this.findTarget());
    }

    private void setTarget(@Nullable Player next) {
        if (this.target != next) {
            this.target = next;
            this.onTarget.accept(next);
        }
    }

    private @Nullable Player findTarget() {
        @Nullable Player owner = this.mob.getOwner() instanceof Player player ? player : null;
        if (this.isValid(owner, this.acquireRadius)) {
            return owner;
        }
        if (this.isValid(this.target, this.keepRadius)) {
            return this.target;
        }

        @Nullable Player nearest = null;
        double nearestDistance = Double.MAX_VALUE;
        for (Player candidate : this.mob.level().players()) {
            if (candidate == owner || !this.isValid(candidate, this.acquireRadius)) {
                continue;
            }
            double distance = this.mob.distanceToSqr(candidate);
            if (distance < nearestDistance) {
                nearestDistance = distance;
                nearest = candidate;
            }
        }
        return nearest;
    }

    private boolean isValid(@Nullable Player player, double radius) {
        if (player == null || !player.isAlive() || player.isSpectator() || player.isInvisible()) {
            return false;
        }
        if (player.level() != this.mob.level()) {
            return false;
        }
        if (this.mob.distanceToSqr(player) > radius * radius) {
            return false;
        }
        return this.mob.hasLineOfSight(player);
    }
}
