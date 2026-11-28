package com.kltyton.eden_realm.compat.companioncall;

import com.kltyton.companioncall.api.Approach;
import com.kltyton.companioncall.api.CompanionCallApi;
import com.kltyton.companioncall.api.PetAdapter;
import com.kltyton.companioncall.api.RecallArrival;
import com.kltyton.companioncall.api.RecallPursuit;
import com.kltyton.companioncall.api.TravelMode;
import com.kltyton.eden_realm.common.entity.mount.flight.ai.AutonomousFlightController;
import com.kltyton.eden_realm.common.entity.passive.pegasus.IceCrystalPegasus;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Bridges companion recall to the pegasus's own ownership, navigation and riding rules. */
public final class PegasusPetAdapter implements PetAdapter {
    public static void register() {
        CompanionCallApi.registerAdapter("eden_realm:pegasus", 100, new PegasusPetAdapter());
    }

    @Override
    public boolean matches(Entity entity) { return entity instanceof IceCrystalPegasus; }

    @Override
    public @Nullable UUID owner(Entity entity) {
        IceCrystalPegasus horse = (IceCrystalPegasus) entity;
        var reference = horse.getOwnerReference();
        return horse.isTamed() && reference != null ? reference.getUUID() : null;
    }

    @Override
    public Set<TravelMode> travelModes(Entity entity) { return Set.of(TravelMode.LAND, TravelMode.AIR); }

    @Override
    public Vec3 boardingOffset(Entity entity, ServerPlayer owner) {
        return ((IceCrystalPegasus) entity).riderOffset(owner, 0);
    }

    @Override
    public boolean isSitting(Entity entity) { return false; }

    @Override
    public void stand(Entity entity) {
        ((IceCrystalPegasus) entity).setEating(false);
    }

    @Override
    public Approach approach(Entity entity, ServerPlayer owner, double speed) {
        return approach(entity, owner, RecallPursuit.legacy(entity, owner, speed));
    }

    @Override
    public Approach approach(Entity entity, ServerPlayer owner, RecallPursuit pursuit) {
        AutonomousFlightController flight = ((IceCrystalPegasus) entity).autonomousFlight();
        boolean boarding = !entity.isVehicle() && !owner.isPassenger() && canRide(entity, owner);
        if (boarding && RecallArrival.isAtBoardingPosition(entity, owner)) return Approach.ARRIVED;
        if (!flight.requestRecall(owner, pursuit, boarding)) return Approach.BLOCKED;
        return switch (flight.recallStatus()) {
            case ARRIVED -> boarding ? Approach.MOVING : Approach.ARRIVED;
            case UNREACHABLE -> Approach.UNREACHABLE;
            case BLOCKED, CANCELLED -> Approach.BLOCKED;
            case APPROACHING, IDLE -> Approach.MOVING;
        };
    }

    @Override
    public void stopApproach(Entity entity) {
        ((IceCrystalPegasus) entity).autonomousFlight().stopRecall();
    }

    @Override
    public boolean canRide(Entity entity, ServerPlayer owner) {
        IceCrystalPegasus horse = (IceCrystalPegasus) entity;
        return horse.isAlive() && !horse.isBaby() && !owner.isSpectator()
                && owner.getUUID().equals(owner(entity));
    }

    @Override
    public void beforeTransfer(Entity entity, ServerLevel destination) {
        ((IceCrystalPegasus) entity).autonomousFlight().prepareForTransfer();
    }

    @Override
    public void afterTransfer(Entity entity, ServerLevel origin) {
        IceCrystalPegasus horse = (IceCrystalPegasus) entity;
        AABB bounds = horse.getBoundingBox();
        AABB belowFeet = new AABB(bounds.minX, bounds.minY - .25, bounds.minZ,
                bounds.maxX, bounds.minY, bounds.maxZ);
        boolean supported = horse.level().getBlockCollisions(horse, belowFeet).iterator().hasNext();
        if (supported || horse.isInWater() || horse.isInLava()) {
            horse.flight().releaseAutonomousFlight(true);
        } else {
            horse.flight().beginAutonomousFlight();
            if (horse.getOwner() instanceof ServerPlayer player) horse.autonomousFlight().requestRecall(player);
        }
    }
}
