package com.kltyton.eden_realm.common.entity.mount.flight;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Collision-aware movement keeps native entity movement and vehicle networking authoritative. */
public final class FlightMotion {
    private FlightMotion() { }

    public static void fly(FlyingMount mount, Vec3 input) {
        Mob entity = mount.mountEntity();
        Vec3 target;
        if (entity.getControllingPassenger() instanceof Player) {
            Vec3 forward = Vec3.directionFromRotation(mount.flightPitch(), entity.getYRot());
            Vec3 sideways = Vec3.directionFromRotation(0, entity.getYRot() - 90);
            double vertical = (mount.controlDown(FlightControls.ASCEND) ? .65 : 0) - (mount.controlDown(FlightControls.DESCEND) ? .65 : 0);
            target = forward.scale(input.z / .98).add(sideways.scale(input.x / .98)).add(0, vertical, 0);
            if (target.lengthSqr() > 1) target = target.normalize();
            double base = entity.getAttributeValue(Attributes.FLYING_SPEED);
            double maximum = base * (1 + mount.boostProgress() + 4 * mount.diveProgress());
            target = target.scale(maximum);
            if (mount.isTakingOff()) target = new Vec3(target.x, Math.max(target.y, .5), target.z);
            Vec3 current = entity.getDeltaMovement();
            double speed = current.length() + Math.clamp(target.length() - current.length(), -base / 10, base / 10);
            Vec3 direction = target.lengthSqr() > 0 ? target.normalize() : current.normalize();
            move(entity, direction.scale(Math.min(speed, maximum)));
        } else if (mount.flight().isAutonomousFlying()) {
            if (mount.autonomousFlight().usesRecallMotion()) {
                move(entity, entity.getDeltaMovement());
                return;
            }
            var control = entity.getMoveControl();
            Vec3 wanted = new Vec3(control.getWantedX() - entity.getX(), control.getWantedY() - entity.getY(),
                    control.getWantedZ() - entity.getZ());
            // LookControl also writes XRot; navigation's target and speed remain the movement contract.
            Vec3 targetMotion = input.lengthSqr() > 1.0E-6
                    ? wanted.normalize().scale(Math.min(entity.getSpeed(), wanted.length())) : Vec3.ZERO;
            if (mount.isTakingOff()) targetMotion = new Vec3(targetMotion.x, Math.max(targetMotion.y, .45), targetMotion.z);
            move(entity, entity.getDeltaMovement().lerp(targetMotion, .2));
        } else {
            move(entity, entity.getDeltaMovement().lerp(new Vec3(0, -.25, 0), .15));
        }
    }

    public static void swim(FlyingMount mount, Vec3 input, double blocksPerSecond) {
        Mob entity = mount.mountEntity();
        Vec3 direction = new Vec3(input.x, 0, input.z).yRot(-entity.getYRot() * Mth.DEG_TO_RAD);
        double magnitude = Math.min(1, direction.length() / .98);
        double maximum = blocksPerSecond / 20;
        Vec3 horizontal = direction.normalize().scale(maximum * magnitude);
        double vertical = mount.controlDown(FlightControls.ASCEND) ? .15 : mount.controlDown(FlightControls.DESCEND) ? -.15 : -.02;
        Vec3 target = new Vec3(horizontal.x, vertical, horizontal.z);
        if (target.lengthSqr() > maximum * maximum) target = target.normalize().scale(maximum);
        Vec3 velocity = entity.getDeltaMovement().lerp(target, .25);
        if (velocity.lengthSqr() > maximum * maximum) velocity = velocity.normalize().scale(maximum);
        move(entity, velocity);
    }

    private static void move(Mob entity, Vec3 velocity) {
        entity.setDeltaMovement(velocity);
        entity.move(MoverType.SELF, velocity);
    }
}
