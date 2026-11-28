package com.kltyton.eden_realm.client.animation.attention;

import com.kltyton.eden_realm.client.animation.math.AnimationMath;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Client-side selection of the nearby player an entity should look at.
 * Per-entity state is weakly keyed and the target is retained only as a UUID.
 */
public final class PlayerAttentionTracker<T extends Mob> {
    private static final double RESCAN_SECONDS = 0.2;

    public record Config(double acquireRadius, double keepRadius, double coneDegrees) {
        public Config {
            if (!(acquireRadius > 0) || keepRadius < acquireRadius || !(coneDegrees > 0) || coneDegrees > 180) {
                throw new IllegalArgumentException("Invalid attention config");
            }
        }
    }

    /** Interpolated animation time plus this frame's resolved look angles, if any. */
    public record Frame(double time, boolean hasTarget, double yaw, double pitch) { }

    private static final class State {
        @Nullable UUID target;
        double nextScan = Double.NEGATIVE_INFINITY;
        double lastTime = Double.NaN;
    }

    private final Map<T, State> states = new WeakHashMap<>();
    private final Config config;

    public PlayerAttentionTracker(Config config) {
        this.config = config;
    }

    /**
     * @param active   whether the entity may look at a player at all; clears the target when false
     * @param scanning whether a due rescan is allowed; keeps the existing target when false
     */
    public Frame update(T entity, double time, float partialTick, float bodyYaw,
                        boolean active, boolean scanning) {
        State state = states.computeIfAbsent(entity, ignored -> new State());
        boolean paused = Minecraft.getInstance().isPaused();
        time = sampleTime(state, time, paused);
        if (!active) {
            state.target = null;
        } else if (!paused && scanning && time >= state.nextScan) {
            Player previous = player(entity, state.target);
            if (previous == null
                    || !valid(entity, previous, config.keepRadius(), bodyYaw, config.coneDegrees())) {
                Player nearest = null;
                double best = config.acquireRadius() * config.acquireRadius();
                for (Player candidate : entity.level().players()) {
                    double distance = entity.distanceToSqr(candidate);
                    if (distance < best
                            && valid(entity, candidate, config.acquireRadius(), bodyYaw, config.coneDegrees())) {
                        nearest = candidate;
                        best = distance;
                    }
                }
                state.target = nearest == null ? null : nearest.getUUID();
            }
            state.nextScan = time + RESCAN_SECONDS;
        }
        return frame(entity, time, partialTick, bodyYaw, player(entity, state.target));
    }

    /** Tracks an authoritative target without applying the local scan's view cone or selection policy. */
    public Frame track(T entity, double time, float partialTick, float bodyYaw, @Nullable Player target) {
        State state = states.computeIfAbsent(entity, ignored -> new State());
        time = sampleTime(state, time, Minecraft.getInstance().isPaused());
        state.target = target == null ? null : target.getUUID();
        return frame(entity, time, partialTick, bodyYaw, target);
    }

    private static double sampleTime(State state, double time, boolean paused) {
        if (paused && Double.isFinite(state.lastTime)) time = state.lastTime;
        if (time < state.lastTime) state.nextScan = Double.NEGATIVE_INFINITY;
        state.lastTime = time;
        return time;
    }

    private static Frame frame(Mob entity, double time, float partialTick, float bodyYaw, @Nullable Player target) {
        if (target == null) return new Frame(time, false, 0, 0);
        Vec3 direction = target.getEyePosition(partialTick).subtract(entity.getEyePosition(partialTick));
        return new Frame(time, true, relativeYaw(direction, bodyYaw), pitch(direction));
    }

    private static @Nullable Player player(Mob entity, @Nullable UUID id) {
        return id == null ? null : entity.level().getPlayerByUUID(id);
    }

    private static boolean valid(Mob entity, Player player, double radius, float bodyYaw, double coneDegrees) {
        return player.isAlive() && !player.isSpectator() && !player.isInvisible()
                && entity.distanceToSqr(player) <= radius * radius
                && Math.abs(relativeYaw(player.position().subtract(entity.position()), bodyYaw)) <= coneDegrees
                && entity.hasLineOfSight(player);
    }

    private static double relativeYaw(Vec3 direction, float bodyYaw) {
        return AnimationMath.wrap(Math.toDegrees(Math.atan2(direction.z, direction.x)) - 90 - bodyYaw);
    }

    private static double pitch(Vec3 direction) {
        return -Math.toDegrees(Math.atan2(direction.y, Math.max(1e-5, Math.hypot(direction.x, direction.z))));
    }
}
