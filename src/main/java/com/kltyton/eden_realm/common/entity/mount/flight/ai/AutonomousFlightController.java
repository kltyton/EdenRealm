package com.kltyton.eden_realm.common.entity.mount.flight.ai;

import com.kltyton.companioncall.api.TravelMode;
import com.kltyton.companioncall.api.RecallPursuit;
import com.kltyton.companioncall.api.CompanionCallApi;
import com.kltyton.companioncall.navigation.NavigationProfile;
import com.kltyton.companioncall.navigation.NavigationSession;
import com.kltyton.companioncall.navigation.NavigationStatus;
import com.kltyton.eden_realm.common.entity.mount.flight.AirborneFlightTrigger;
import com.kltyton.eden_realm.common.entity.mount.flight.FlyingMount;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Server-owned flight tasks share the companion navigator and retain native movement physics. */
public final class AutonomousFlightController {
    public enum Purpose { WANDER, PANIC, RECALL }
    public enum RecallStatus { IDLE, APPROACHING, ARRIVED, BLOCKED, UNREACHABLE, CANCELLED }
    private enum Phase { GROUND, TAKEOFF, CRUISE, LANDING, HOVER }

    private final FlyingMount mount;
    private final AirborneFlightTrigger falling = new AirborneFlightTrigger();
    private final CruiseFlightRoute cruise = new CruiseFlightRoute();
    private @Nullable NavigationSession navigation;
    private @Nullable FlyingMoveControl<Mob> airControl;
    private @Nullable MoveControl<?> groundControl;
    private @Nullable Purpose purpose;
    private @Nullable Purpose preparedPurpose;
    private @Nullable Phase phase;
    private boolean preparedGroundApproach;
    private @Nullable Vec3 preparedTarget;
    private @Nullable Vec3 preparedLanding;
    private @Nullable Vec3 destination;
    private @Nullable Vec3 landing;
    private @Nullable Vec3 rejectedLanding;
    private boolean landingSearch;
    private @Nullable Vec3 home;
    private @Nullable Vec3 takeoffTarget;
    private @Nullable UUID recallOwner;
    private RecallStatus recallStatus = RecallStatus.IDLE;
    private boolean recallBoarding;
    private @Nullable RecallPursuit recallPursuit;
    private int nextWanderAt;
    private int nextPanicPlanAt;
    private int phaseStartedAt;
    private boolean airControlInstalled;

    public AutonomousFlightController(FlyingMount mount) { this.mount = mount; }
    private Mob entity() { return mount.mountEntity(); }

    public boolean requestRecall(Player owner) {
        return requestRecall(owner, 1.5);
    }

    public boolean requestRecall(Player owner, double speed) {
        return requestRecall(owner, speed, true);
    }

    public boolean requestRecall(Player owner, double speed, boolean boarding) {
        if (!(owner instanceof ServerPlayer player) || !Double.isFinite(speed) || speed <= 0) return false;
        return requestRecall(player, RecallPursuit.legacy(entity(), player, speed), boarding);
    }

    public boolean requestRecall(Player owner, RecallPursuit pursuit, boolean boarding) {
        Mob mob = entity();
        if (mob.level().isClientSide() || !available() || !ownedBy(owner)
                || !Double.isFinite(pursuit.speed()) || pursuit.speed() <= 0) return false;
        boolean continuing = owner.getUUID().equals(recallOwner);
        recallOwner = owner.getUUID();
        recallPursuit = pursuit;
        recallBoarding = boarding;
        if (!continuing || recallStatus == RecallStatus.IDLE || recallStatus == RecallStatus.CANCELLED) {
            recallStatus = RecallStatus.APPROACHING;
        }
        return true;
    }

    public boolean usesRecallMotion() { return purpose == Purpose.RECALL && recallPursuit != null; }

    public RecallStatus recallStatus() { return recallStatus; }

    public void stopRecall() {
        recallPursuit = null;
        recallOwner = null;
        recallStatus = RecallStatus.IDLE;
        if (purpose == Purpose.RECALL) {
            if (entity().isVehicle()) release(false);
            else if (airControlInstalled && !entity().onGround()) beginLanding();
            else release(true);
        }
    }

    public void prepareForTransfer() {
        recallPursuit = null;
        recallOwner = null;
        recallStatus = RecallStatus.IDLE;
        release(false);
    }

    public boolean isActive(Purpose reason) { return purpose == reason; }

    public boolean canContinue(Purpose reason) {
        return purpose == reason && available();
    }

    public boolean canStart(Purpose reason) {
        Mob mob = entity();
        if (mob.level().isClientSide() || !available() || mob.isInWater() || mob.isInLava()) return false;
        if (purpose != null && priority(reason) >= priority(purpose)) return false;
        preparedPurpose = null;
        preparedGroundApproach = false;
        preparedLanding = null;
        preparedTarget = null;
        if (reason == Purpose.RECALL) {
            Player owner = recallTarget();
            if (owner == null || recallStatus != RecallStatus.APPROACHING) return false;
            preparedTarget = owner.position();
            boolean interceptFlight = recallPursuit != null && !recallPursuit.grounded() && canLaunch();
            if (!mount.isFlying() && mob.onGround() && !interceptFlight) {
                preparedGroundApproach = true;
            }
            preparedPurpose = reason;
            return true;
        }
        if (reason == Purpose.WANDER) {
            if (nextWanderAt == 0) nextWanderAt = mob.tickCount + 200 + mob.getRandom().nextInt(400);
            if (mob.tickCount < nextWanderAt || !mob.onGround()) return false;
            nextWanderAt = mob.tickCount + 600 + mob.getRandom().nextInt(1200);
            if (!canLaunch()) return false;
            NavigationSession probe = new NavigationSession(mob, NavigationProfile.from(mob, TravelMode.AIR));
            preparedTarget = cruise.prepare(mob, target -> clearSpace(target) && probe.canMoveDirectlyTo(target));
            if (preparedTarget == null) return false;
            preparedPurpose = reason;
            return true;
        }
        // Burning ground animals retain vanilla's water-seeking panic.
        if (reason == Purpose.PANIC && mob.isOnFire() && !mount.isFlying()) return false;
        if (!mount.isFlying() && !canLaunch()) return false;
        if (reason == Purpose.PANIC) {
            if (mob.tickCount < nextPanicPlanAt) return false;
            nextPanicPlanAt = mob.tickCount + 10;
        }
        preparedLanding = findLanding(mob.position(), 24, reason == Purpose.PANIC, 8);
        if (preparedLanding == null) return false;
        preparedTarget = preparedLanding.add(0, 4 + mob.getRandom().nextInt(5), 0);
        if (!clearSpace(preparedTarget)) return false;
        preparedPurpose = reason;
        return true;
    }

    public void start(Purpose reason) {
        if (preparedPurpose != reason || preparedTarget == null) return;
        Mob mob = entity();
        if (mob.onGround()) home = mob.position();
        purpose = reason;
        landingSearch = false;
        rejectedLanding = null;
        if (reason == Purpose.WANDER) cruise.start(mob);
        destination = preparedTarget;
        landing = preparedLanding;
        phaseStartedAt = mob.tickCount;
        stopNavigation();
        mob.getNavigation().stop();
        if (preparedGroundApproach && !mount.isFlying()) {
            phase = Phase.GROUND;
            mount.flight().beginAutonomousApproach();
        } else if (mount.isFlying() || canLaunch()) {
            beginAir();
        } else {
            phase = Phase.GROUND;
            mount.flight().beginAutonomousApproach();
        }
        preparedPurpose = null;
        preparedGroundApproach = false;
    }

    public void stop(Purpose reason) {
        if (purpose != reason) return;
        if (reason == Purpose.RECALL) {
            recallOwner = null;
            if (recallStatus == RecallStatus.APPROACHING) recallStatus = RecallStatus.CANCELLED;
        }
        // A stopped goal no longer owns MOVE; continuing its landing would overwrite the replacing goal's path.
        release(entity().onGround() || entity().isInWater() || entity().isInLava());
    }

    public void tick() {
        Mob mob = entity();
        if (mob.level().isClientSide()) return;
        if (!available() || mob.isInWater() || mob.isInLava()) {
            falling.reset();
            if (purpose != null || airControlInstalled || mount.flight().hasAutonomousControl()) {
                recallOwner = null;
                if (recallStatus == RecallStatus.APPROACHING) recallStatus = RecallStatus.CANCELLED;
                release(mob.onGround() || mob.isInWater() || mob.isInLava());
            }
            return;
        }
        if (mob.onGround() && !airControlInstalled) home = mob.position();
        if (mount.isFlying()) falling.reset();
        else if (falling.update(mob)) {
            if (purpose == null) {
                purpose = Purpose.WANDER;
                landing = null;
            }
            beginAir();
            if (purpose != Purpose.RECALL) beginLanding();
        }
        if (purpose == null) {
            if (mount.flight().isAutonomousFlying()) {
                purpose = Purpose.WANDER;
                installAirControl();
                beginLanding();
            }
            return;
        }
        if (phase == null || destination == null) { release(false); return; }
        if (purpose == Purpose.RECALL && recallBoarding && recallTarget() instanceof ServerPlayer owner
                && CompanionCallApi.tryBoard(mob, owner)) {
            recallStatus = RecallStatus.ARRIVED;
            release(false);
            return;
        }
        if (purpose == Purpose.WANDER) cruise.sample(mob.position());
        if (purpose == Purpose.RECALL && recallTarget() == null && recallStatus == RecallStatus.APPROACHING) {
            recallOwner = null;
            recallPursuit = null;
            recallStatus = RecallStatus.CANCELLED;
            if (airControlInstalled) beginLanding();
            else release(true);
            return;
        }
        if (airControlInstalled && mob.onGround() && phase != Phase.TAKEOFF) {
            if (purpose == Purpose.RECALL && recallPursuit != null) {
                Player owner = recallTarget();
                if (owner != null) {
                    recallStatus = RecallStatus.APPROACHING;
                    release(true);
                    purpose = Purpose.RECALL;
                    phase = Phase.GROUND;
                    destination = owner.position();
                    phaseStartedAt = mob.tickCount;
                    mount.flight().beginAutonomousApproach();
                    tickGroundRecall();
                    return;
                }
                recallStatus = RecallStatus.CANCELLED;
            }
            release(true);
            return;
        }
        if (phase == Phase.HOVER) {
            holdPosition();
            if (!usesRecallMotion() && mob.tickCount - phaseStartedAt >= 40) beginLanding();
            return;
        }
        if (phase == Phase.GROUND) { tickGroundRecall(); return; }
        if (phase == Phase.TAKEOFF) {
            if (purpose == Purpose.RECALL && recallPursuit != null) {
                if (mob.onGround()) {
                    navigateAir(destination, 1);
                    return;
                }
                phase = Phase.CRUISE;
                phaseStartedAt = mob.tickCount;
            }
        }
        if (phase == Phase.TAKEOFF) {
            if (takeoffTarget == null) { release(false); return; }
            if (mob.getY() >= takeoffTarget.y - .5) {
                phase = Phase.CRUISE;
                phaseStartedAt = mob.tickCount;
                stopNavigation();
            } else if (mob.tickCount - phaseStartedAt >= 40 && mob.onGround()) {
                if (purpose == Purpose.RECALL) recallStatus = RecallStatus.BLOCKED;
                release(true);
                return;
            } else {
                navigateAir(takeoffTarget, .75);
                return;
            }
        }
        if (phase == Phase.CRUISE) {
            if (landingSearch) {
                if (mob.tickCount - phaseStartedAt >= 40 || cruise.reached(mob.position(), destination)) {
                    beginLanding();
                    return;
                }
                navigateAir(destination, .55);
                return;
            }
            if (purpose == Purpose.WANDER) {
                if (cruise.shouldSeekLanding(mob.tickCount)) {
                    landing = findLanding(mob.position(), 24, false, 0);
                    if (landing != null) {
                        beginLanding();
                        return;
                    }
                }
                if (cruise.reached(mob.position(), destination) && !continueCruise()) {
                    beginLanding();
                    return;
                }
            }
            if (purpose == Purpose.RECALL) {
                Player owner = recallTarget();
                if (owner != null) {
                    updateRecallDestination(owner);
                }
            }
            if (landing != null && mob.position().distanceToSqr(destination) <= 4) beginLanding();
            else navigateAir(destination, purpose == Purpose.WANDER ? .55 : 1);
            return;
        }
        if (phase == Phase.LANDING && landing != null) {
            if (!safeLanding(landing)) { beginLanding(); return; }
            NavigationStatus status = navigate(landing, .6, TravelMode.AIR);
            if (status == NavigationStatus.ARRIVED) {
                mob.getMoveControl().setWantedPosition(landing.x, landing.y - .1, landing.z,
                        .35);
            } else if (failed(status)) {
                rejectedLanding = landing;
                landing = null;
                beginLanding();
            }
        }
    }

    private void tickGroundRecall() {
        Player owner = recallTarget();
        if (owner == null) { release(true); return; }
        if (recallPursuit != null && !recallPursuit.grounded() && canLaunch()) {
            updateRecallDestination(owner);
            beginAir();
            return;
        }
        NavigationStatus status = navigate(owner.position(), 1, TravelMode.LAND);
        if (status == NavigationStatus.NO_ROUTE_IN_REGION) {
            if (canLaunch()) {
                updateRecallDestination(owner);
                beginAir();
            }
        }
    }

    private void beginAir() {
        Mob mob = entity();
        installAirControl();
        mount.flight().beginAutonomousFlight();
        phase = mob.onGround() ? Phase.TAKEOFF : Phase.CRUISE;
        phaseStartedAt = mob.tickCount;
        takeoffTarget = mob.position().add(0, 4, 0);
        stopNavigation();
    }

    private void beginLanding() {
        Mob mob = entity();
        landingSearch = true;
        if (landing == null || !reachableLanding(landing)) landing = findLanding(mob.position(), 24, false, 0);
        if (landing == null && home != null && reachableLanding(home)) landing = home;
        if (landing == null) {
            if (phase != Phase.CRUISE || destination == null || cruise.reached(mob.position(), destination)) {
                NavigationSession probe = new NavigationSession(mob, NavigationProfile.from(mob, TravelMode.AIR));
                try {
                    destination = cruise.landingSearch(mob, target -> clearSpace(target) && probe.canMoveDirectlyTo(target));
                } finally {
                    probe.cancel();
                }
                stopNavigation();
            }
            if (destination == null) { holdAfterFailure(); return; }
            phase = Phase.CRUISE;
            phaseStartedAt = mob.tickCount;
            return;
        }
        phase = Phase.LANDING;
        destination = landing;
        phaseStartedAt = mob.tickCount;
        stopNavigation();
    }

    private NavigationStatus navigate(Vec3 target, double speed, TravelMode mode) {
        Mob mob = entity();
        if (navigation == null || navigation.profile().mode() != mode) {
            stopNavigation();
            navigation = new NavigationSession(mob, NavigationProfile.from(mob, mode));
        }
        boolean pursuit = usesRecallMotion();
        boolean driven;
        if (pursuit) {
            Player owner = recallTarget();
            Vec3 offset = recallBoarding && owner != null ? mount.riderOffset(owner, 0) : Vec3.ZERO;
            driven = navigation.drivePursuit(mob, recallPursuit, offset);
        } else {
            navigation.request(target);
            driven = navigation.drive(mob, speed);
        }
        if (!driven && !pursuit) holdPosition();
        if (pursuit) {
            recallStatus = switch (navigation.status()) {
                case NO_ROUTE_IN_REGION -> RecallStatus.UNREACHABLE;
                case LIMIT_REACHED, CANCELLED -> RecallStatus.BLOCKED;
                default -> RecallStatus.APPROACHING;
            };
        }
        return navigation.status();
    }

    private void navigateAir(Vec3 target, double speed) {
        NavigationStatus status = navigate(target, speed, TravelMode.AIR);
        if (status == NavigationStatus.ARRIVED && !usesRecallMotion()) {
            double distance = entity().position().distanceTo(target);
            entity().getMoveControl().setWantedPosition(target.x, target.y, target.z,
                    speed * Math.min(.4, Math.max(.04, distance * .18)));
        } else if (failed(status)) {
            if (landingSearch && !usesRecallMotion()) {
                destination = null;
                beginLanding();
                return;
            }
            if (purpose == Purpose.WANDER && phase == Phase.CRUISE && continueCruise()) return;
            if (usesRecallMotion()) return;
            landing = home != null && safeLanding(home) ? home : null;
            beginLanding();
        }
    }

    private static boolean failed(NavigationStatus status) {
        return status == NavigationStatus.NO_ROUTE_IN_REGION || status == NavigationStatus.LIMIT_REACHED
                || status == NavigationStatus.CANCELLED;
    }

    private boolean continueCruise() {
        Mob mob = entity();
        NavigationSession probe = new NavigationSession(mob, NavigationProfile.from(mob, TravelMode.AIR));
        Vec3 target = cruise.next(mob, candidate -> clearSpace(candidate) && probe.canMoveDirectlyTo(candidate));
        if (target == null) return false;
        destination = target;
        stopNavigation();
        return true;
    }

    private void stopNavigation() {
        if (navigation != null) {
            navigation.cancel();
            navigation = null;
        }
    }

    private void holdPosition() {
        Mob mob = entity();
        mob.getMoveControl().setWantedPosition(mob.getX(), mob.getY(), mob.getZ(), 0);
        mob.setYya(0);
        mob.setZza(0);
    }

    private void holdAfterFailure() {
        stopNavigation();
        if (purpose == Purpose.RECALL && recallStatus == RecallStatus.APPROACHING) {
            recallStatus = RecallStatus.BLOCKED;
        }
        phase = Phase.HOVER;
        phaseStartedAt = entity().tickCount;
        destination = entity().position();
        holdPosition();
    }

    private void updateRecallDestination(Player owner) {
        landing = null;
        destination = recallPursuit == null ? owner.position() : recallPursuit.position();
    }

    private boolean available() {
        Mob mob = entity();
        return mob.isAlive() && !mob.isNoAi() && !mob.isVehicle() && !mob.isPassenger() && !mob.isLeashed();
    }

    private boolean ownedBy(Player owner) {
        return owner.isAlive() && !owner.isSpectator() && owner.level() == entity().level()
                && entity() instanceof OwnableEntity ownable && ownable.getOwner() == owner;
    }

    private @Nullable Player recallTarget() {
        if (recallOwner == null || !(entity() instanceof OwnableEntity ownable)
                || !(ownable.getOwner() instanceof Player owner) || !recallOwner.equals(owner.getUUID()) || !ownedBy(owner)) return null;
        return owner;
    }

    private boolean canLaunch() {
        Mob mob = entity();
        return mob.onGround() && clearBounds(mob.getBoundingBox().expandTowards(0, 4, 0));
    }

    private @Nullable Vec3 findLanding(Vec3 near, int radius, boolean escape, double minimumDistance) {
        Mob mob = entity();
        Vec3 away = mob.getLastHurtByMob() == null ? Vec3.ZERO
                : mob.position().subtract(mob.getLastHurtByMob().position()).multiply(1, 0, 1).normalize();
        for (int attempt = 0; attempt < 16; attempt++) {
            double ox = attempt == 0 && !escape ? 0 : (mob.getRandom().nextDouble() * 2 - 1) * radius;
            double oz = attempt == 0 && !escape ? 0 : (mob.getRandom().nextDouble() * 2 - 1) * radius;
            if (escape && away.lengthSqr() > 0 && ox * away.x + oz * away.z < radius * .25) continue;
            if (ox * ox + oz * oz < minimumDistance * minimumDistance) continue;
            BlockPos column = BlockPos.containing(near.x + ox, near.y, near.z + oz);
            if (!mob.level().hasChunkAt(column)) continue;
            int y = mob.level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column.getX(), column.getZ());
            Vec3 feet = new Vec3(column.getX() + .5, y, column.getZ() + .5);
            if (landingSearch ? reachableLanding(feet) : safeLanding(feet)) return feet;
        }
        return null;
    }

    private boolean reachableLanding(Vec3 feet) {
        if (rejectedLanding != null && feet.distanceToSqr(rejectedLanding) < 4 || !safeLanding(feet)) return false;
        Mob mob = entity();
        NavigationSession probe = new NavigationSession(mob, NavigationProfile.from(mob, TravelMode.AIR));
        try {
            return probe.canMoveDirectlyTo(feet);
        } finally {
            probe.cancel();
        }
    }

    private boolean safeLanding(Vec3 feet) {
        if (!clearSpace(feet)) return false;
        BlockPos support = BlockPos.containing(feet).below();
        var state = entity().level().getBlockState(support);
        return state.getFluidState().isEmpty() && state.isFaceSturdy(entity().level(), support, Direction.UP);
    }

    private boolean clearSpace(Vec3 feet) {
        return clearBounds(entity().getBoundingBox().move(feet.subtract(entity().position())));
    }

    private boolean clearBounds(AABB bounds) {
        Mob mob = entity();
        BlockPos min = BlockPos.containing(bounds.minX, bounds.minY, bounds.minZ);
        BlockPos max = BlockPos.containing(bounds.maxX, bounds.maxY, bounds.maxZ);
        if (!mob.level().isInsideBuildHeight(min) || !mob.level().isInsideBuildHeight(max)) return false;
        if (!mob.level().getWorldBorder().isWithinBounds(bounds)) return false;
        for (int x = min.getX() >> 4; x <= max.getX() >> 4; x++) for (int z = min.getZ() >> 4; z <= max.getZ() >> 4; z++) {
            if (!mob.level().hasChunkAt(new BlockPos(x << 4, min.getY(), z << 4))) return false;
        }
        return mob.level().noCollision(mob, bounds) && !mob.level().containsAnyLiquid(bounds);
    }

    private void installAirControl() {
        if (airControlInstalled) return;
        Mob mob = entity();
        groundControl = mob.getMoveControl();
        mob.getNavigation().stop();
        if (airControl == null) airControl = new FlyingMoveControl<>(mob, 12, true);
        mount.useAutonomousMoveControl(airControl);
        airControlInstalled = true;
    }

    private void release(boolean landed) {
        Mob mob = entity();
        if (landed && purpose == Purpose.WANDER) nextWanderAt = mob.tickCount + 600 + mob.getRandom().nextInt(1200);
        stopNavigation();
        if (airControlInstalled) {
            mob.getNavigation().stop();
            if (groundControl != null) {
                mount.useAutonomousMoveControl(groundControl);
                groundControl.setWantedPosition(mob.getX(), mob.getY(), mob.getZ(), 0);
            }
            airControlInstalled = false;
            if (!mob.isVehicle()) mob.setXRot(0);
        } else if (purpose != null && !mob.isVehicle()) mob.getNavigation().stop();
        mount.flight().releaseAutonomousFlight(landed && !mob.isVehicle());
        mob.setYya(0);
        mob.setZza(0);
        purpose = null;
        landingSearch = false;
        rejectedLanding = null;
        if (recallStatus != RecallStatus.APPROACHING) recallPursuit = null;
        cruise.clear();
        phase = null;
        destination = landing = takeoffTarget = null;
        if (recallStatus != RecallStatus.APPROACHING) recallOwner = null;
    }

    private static int priority(Purpose reason) {
        return switch (reason) { case PANIC -> 0; case RECALL -> 1; case WANDER -> 2; };
    }
}
