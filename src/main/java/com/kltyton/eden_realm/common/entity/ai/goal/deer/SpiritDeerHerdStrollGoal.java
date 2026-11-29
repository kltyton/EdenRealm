package com.kltyton.eden_realm.common.entity.ai.goal.deer;

import com.kltyton.eden_realm.common.entity.passive.deer.SpiritDeer;
import java.util.List;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Unhurried woodland wandering with gentle herd cohesion: if a deer drifts far from nearby
 * companions, it prefers strolling back toward the group while keeping comfortable spacing.
 */
public final class SpiritDeerHerdStrollGoal extends WaterAvoidingRandomStrollGoal {
    private static final double HERD_SEARCH_RADIUS = 24.0;
    private static final double DRIFT_THRESHOLD_SQ = 9.0 * 9.0;

    private final SpiritDeer deer;

    public SpiritDeerHerdStrollGoal(SpiritDeer deer) {
        super(deer, 0.88, 0.001F);
        this.deer = deer;
        setInterval(90);
    }

    @Override
    public boolean canUse() {
        if (deer.isGrazing() || deer.isResting() || deer.isAlert() || deer.isFleeing()) {
            return false;
        }
        return super.canUse();
    }

    @Override
    protected @Nullable Vec3 getPosition() {
        Vec3 herdPos = findHerdRejoinPosition();
        if (herdPos != null) {
            return herdPos;
        }
        return super.getPosition();
    }

    private @Nullable Vec3 findHerdRejoinPosition() {
        AABB box = deer.getBoundingBox().inflate(HERD_SEARCH_RADIUS, 8.0, HERD_SEARCH_RADIUS);
        List<SpiritDeer> peers = deer.level().getEntitiesOfClass(SpiritDeer.class, box,
                other -> other != deer && other.isAlive() && !other.isFleeing());
        if (peers.isEmpty()) {
            return null;
        }

        double cx = 0.0;
        double cy = 0.0;
        double cz = 0.0;
        for (SpiritDeer peer : peers) {
            cx += peer.getX();
            cy += peer.getY();
            cz += peer.getZ();
        }
        Vec3 center = new Vec3(cx / peers.size(), cy / peers.size(), cz / peers.size());
        if (deer.position().distanceToSqr(center) <= DRIFT_THRESHOLD_SQ) {
            return null;
        }

        Vec3 toward = LandRandomPos.getPosTowards(deer, 10, 5, center);
        if (toward != null && toward.distanceToSqr(center) >= 4.0) {
            return toward;
        }
        return toward;
    }
}
