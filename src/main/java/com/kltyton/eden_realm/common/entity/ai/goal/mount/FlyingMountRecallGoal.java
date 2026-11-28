package com.kltyton.eden_realm.common.entity.ai.goal.mount;

import com.kltyton.eden_realm.common.entity.mount.flight.FlyingMount;
import com.kltyton.eden_realm.common.entity.mount.flight.ai.AutonomousFlightController;
import java.util.EnumSet;
import net.minecraft.world.entity.ai.goal.Goal;

/** Delegates a server-side recall request to the flight controller; the controller validates the destination. */
public class FlyingMountRecallGoal extends Goal {
    private final FlyingMount mount;

    public FlyingMountRecallGoal(FlyingMount mount) {
        this.mount = mount;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
    }

    private AutonomousFlightController flight() {
        return this.mount.autonomousFlight();
    }

    @Override
    public boolean canUse() {
        return this.flight().isActive(AutonomousFlightController.Purpose.RECALL)
                || this.flight().canStart(AutonomousFlightController.Purpose.RECALL);
    }

    @Override
    public boolean canContinueToUse() {
        return this.flight().canContinue(AutonomousFlightController.Purpose.RECALL);
    }

    @Override
    public void start() {
        this.flight().start(AutonomousFlightController.Purpose.RECALL);
    }

    @Override
    public void stop() {
        this.flight().stop(AutonomousFlightController.Purpose.RECALL);
    }
}
