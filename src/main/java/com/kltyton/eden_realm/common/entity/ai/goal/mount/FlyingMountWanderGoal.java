package com.kltyton.eden_realm.common.entity.ai.goal.mount;

import com.kltyton.eden_realm.common.entity.mount.flight.FlyingMount;
import com.kltyton.eden_realm.common.entity.mount.flight.ai.AutonomousFlightController;
import java.util.EnumSet;
import java.util.function.BooleanSupplier;
import net.minecraft.world.entity.ai.goal.Goal;

/** Delegates autonomous wandering to the mount's flight controller; the controller owns target and motion. */
public class FlyingMountWanderGoal extends Goal {
    private final FlyingMount mount;
    private final BooleanSupplier enabled;

    public FlyingMountWanderGoal(FlyingMount mount, BooleanSupplier enabled) {
        this.mount = mount;
        this.enabled = enabled;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
    }

    private AutonomousFlightController flight() {
        return this.mount.autonomousFlight();
    }

    @Override
    public boolean canUse() {
        return this.flight().isActive(AutonomousFlightController.Purpose.WANDER)
                || this.enabled.getAsBoolean() && this.flight().canStart(AutonomousFlightController.Purpose.WANDER);
    }

    @Override
    public boolean canContinueToUse() {
        return this.flight().canContinue(AutonomousFlightController.Purpose.WANDER);
    }

    @Override
    public void start() {
        this.flight().start(AutonomousFlightController.Purpose.WANDER);
    }

    @Override
    public void stop() {
        this.flight().stop(AutonomousFlightController.Purpose.WANDER);
    }
}
