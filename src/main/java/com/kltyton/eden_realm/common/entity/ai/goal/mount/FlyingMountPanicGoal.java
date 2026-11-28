package com.kltyton.eden_realm.common.entity.ai.goal.mount;

import com.kltyton.eden_realm.common.entity.mount.flight.FlyingMount;
import com.kltyton.eden_realm.common.entity.mount.flight.ai.AutonomousFlightController;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.PanicGoal;

/**
 * Reuses vanilla panic detection but delegates the panic response to the flight controller.
 * The vanilla ground navigation path is never started; if flight cannot begin this goal returns false
 * and the existing ground panic goal keeps working.
 */
public class FlyingMountPanicGoal extends PanicGoal {
    private final FlyingMount mount;

    public <T extends PathfinderMob & FlyingMount> FlyingMountPanicGoal(T mount) {
        super(mount, 1);
        this.mount = mount;
    }

    private AutonomousFlightController flight() {
        return this.mount.autonomousFlight();
    }

    @Override
    public boolean canUse() {
        return this.flight().isActive(AutonomousFlightController.Purpose.PANIC)
                || this.shouldPanic() && this.flight().canStart(AutonomousFlightController.Purpose.PANIC);
    }

    @Override
    public boolean canContinueToUse() {
        return this.flight().canContinue(AutonomousFlightController.Purpose.PANIC);
    }

    @Override
    public boolean isRunning() {
        return this.flight().isActive(AutonomousFlightController.Purpose.PANIC);
    }

    @Override
    public void start() {
        this.flight().start(AutonomousFlightController.Purpose.PANIC);
    }

    @Override
    public void stop() {
        this.flight().stop(AutonomousFlightController.Purpose.PANIC);
    }
}
