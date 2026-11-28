package com.kltyton.eden_realm.common.entity.mount.flight;

import java.util.UUID;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

/** Synchronized flight input, automatic deployment, landing, acceleration and banking. */
public final class MountFlightController {
    private final FlyingMount mount;
    private final FlightData keys;
    private final AirborneFlightTrigger airborne = new AirborneFlightTrigger();
    private @Nullable UUID pilot;
    private float previousYaw;
    private float visualPitch, visualPitchOld;
    private float bank, bankOld;

    public MountFlightController(FlyingMount mount, FlightData keys) {
        this.mount = mount;
        this.keys = keys;
    }

    private Mob entity() { return mount.mountEntity(); }
    private SynchedEntityData data() { return entity().getEntityData(); }
    public boolean isFlying() { return data().get(keys.flying()); }
    public boolean controlDown(int control) { return (data().get(keys.controls()) & control) != 0; }
    public boolean isTakingOff() { return data().get(keys.takingOff()); }
    public boolean hasAutonomousControl() { return data().get(keys.autonomous()); }
    public boolean isAutonomousFlying() { return isFlying() && hasAutonomousControl(); }
    public float boostProgress() { return data().get(keys.boost()); }
    public float diveProgress() { return data().get(keys.dive()); }
    public float visualPitch(float partialTick) { return Mth.lerp(partialTick, visualPitchOld, visualPitch); }
    public float bank(float partialTick) { return Mth.lerp(partialTick, bankOld, bank); }

    public float flightPitch() {
        if (entity().getControllingPassenger() instanceof Player driver) {
            return controlDown(FlightControls.LEVEL_PITCH) ? 0 : driver.getXRot();
        }
        if (isAutonomousFlying()) {
            var velocity = entity().getDeltaMovement();
            return (float) Math.toDegrees(-Math.atan2(velocity.y, Math.hypot(velocity.x, velocity.z)));
        }
        return 0;
    }

    public boolean isDiving() {
        return isFlying() && controlDown(FlightControls.FORWARD) && flightPitch() >= 35 && !controlDown(FlightControls.ASCEND);
    }

    public void acceptControls(Player player, int controls, boolean takeoff) {
        Mob entity = entity();
        if ((controls & ~FlightControls.ALL) != 0 || entity.getControllingPassenger() != player
                || !entity.isAlive() || !player.isAlive()) return;
        data().set(keys.autonomous(), false);
        data().set(keys.controls(), controls);
        pilot = player.getUUID();
        if (takeoff && !entity.level().isClientSide() && !isFlying() && !entity.isUnderWater() && !entity.isInLava()) {
            data().set(keys.flying(), true);
            data().set(keys.takingOff(), true);
            airborne.reset();
            entity.setNoGravity(true);
            entity.fallDistance = 0;
        }
    }

    public void resetControls() {
        data().set(keys.controls(), 0);
        pilot = null;
        airborne.reset();
    }

    public void restoreFlying(boolean flying) {
        data().set(keys.flying(), flying);
        entity().setNoGravity(flying);
    }

    public void beginAutonomousApproach() {
        data().set(keys.autonomous(), true);
    }

    public void beginAutonomousFlight() {
        boolean wasFlying = isFlying();
        data().set(keys.autonomous(), true);
        data().set(keys.flying(), true);
        data().set(keys.takingOff(), !wasFlying && entity().onGround());
        airborne.reset();
        entity().setNoGravity(true);
        entity().fallDistance = 0;
    }

    public void restoreAutonomousFlight(boolean active) {
        data().set(keys.autonomous(), active && isFlying());
    }

    public void releaseAutonomousFlight(boolean landed) {
        data().set(keys.autonomous(), false);
        if (landed) {
            data().set(keys.flying(), false);
            data().set(keys.takingOff(), false);
            entity().setNoGravity(false);
        }
    }

    public void beforeTick() {
        Mob entity = entity();
        previousYaw = entity.getYRot();
        if (!entity.level().isClientSide() || entity.isLocalInstanceAuthoritative()) {
            boolean driven = entity.getControllingPassenger() != null;
            data().set(keys.boost(), Mth.approach(boostProgress(), driven && controlDown(FlightControls.ACCELERATE) ? 1 : 0, 1F / 40));
            data().set(keys.dive(), Mth.approach(diveProgress(), driven && isDiving() ? 1 : 0, 1F / 40));
        }
    }

    public void afterTick() {
        Mob entity = entity();
        if (!entity.level().isClientSide()) {
            var driver = entity.getControllingPassenger();
            if (driver == null || pilot != null && !pilot.equals(driver.getUUID())) {
                data().set(keys.controls(), 0);
                airborne.reset();
            }
            pilot = driver == null ? null : driver.getUUID();
            if (isTakingOff() && (!entity.onGround() && !entity.isInWater() || driver == null && !isAutonomousFlying())) data().set(keys.takingOff(), false);
            if (isFlying() && !isTakingOff() && (entity.isInWater() || entity.onGround())) {
                data().set(keys.flying(), false);
                data().set(keys.takingOff(), false);
            }
            if (isFlying() || driver == null || !driver.isAlive() || !entity.isAlive()
                    || entity.isInWater() || entity.isInLava()) airborne.reset();
            else if (airborne.update(entity)) {
                data().set(keys.flying(), true);
                airborne.reset();
            }
            if (isFlying() && !isAutonomousFlying()) entity.getNavigation().stop();
        }
        entity.setNoGravity(isFlying());
        if (isFlying()) {
            entity.fallDistance = 0;
            entity.getPassengers().forEach(passenger -> passenger.fallDistance = 0);
        }
        if (entity.level().isClientSide()) {
            visualPitchOld = visualPitch;
            bankOld = bank;
            visualPitch = Mth.approachDegrees(visualPitch, isFlying() ? isDiving() ? 80 : flightPitch() : 0, 6);
            float targetBank = isFlying() ? Mth.clamp(Mth.wrapDegrees(entity.getYRot() - previousYaw) * -2, -35, 35) : 0;
            bank = Mth.lerp(0.25F, bank, targetBank);
        }
    }

}
