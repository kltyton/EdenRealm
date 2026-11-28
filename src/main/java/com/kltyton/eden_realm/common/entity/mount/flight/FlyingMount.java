package com.kltyton.eden_realm.common.entity.mount.flight;

import com.kltyton.eden_realm.common.entity.mount.flight.ai.AutonomousFlightController;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraft.util.Mth;

/** A composable flight capability; entity inheritance, equipment and taming remain species-owned. */
public interface FlyingMount {
    Mob mountEntity();
    MountFlightController flight();
    AutonomousFlightController autonomousFlight();
    void useAutonomousMoveControl(MoveControl<?> control);

    /** Seat anchor in model units, relative to the canonical model root. */
    Vec3 seatAnchor(int seat);

    default Vec3 seatOffset(int seat) {
        Vec3 anchor = seatAnchor(seat);
        return new Vec3(anchor.x / 16, anchor.y / 16, -anchor.z / 16)
                .yRot(-mountEntity().getYRot() * Mth.DEG_TO_RAD);
    }

    default Vec3 riderOffset(Player passenger, int seat) {
        return seatOffset(seat).subtract(passenger.getVehicleAttachmentPoint(mountEntity()));
    }

    default boolean isFlying() { return flight().isFlying(); }
    default boolean controlDown(int bit) { return flight().controlDown(bit); }
    default boolean isTakingOff() { return flight().isTakingOff(); }
    default float boostProgress() { return flight().boostProgress(); }
    default float diveProgress() { return flight().diveProgress(); }
    default float flightPitch() { return flight().flightPitch(); }
    default boolean isDiving() { return flight().isDiving(); }
    default float visualPitch(float partialTick) { return flight().visualPitch(partialTick); }
    default float bank(float partialTick) { return flight().bank(partialTick); }
    default void acceptControls(Player driver, int controls, boolean takeoff) { flight().acceptControls(driver, controls, takeoff); }
}
