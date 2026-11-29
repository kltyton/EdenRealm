package com.kltyton.eden_realm.client.animation.attention;

import com.kltyton.eden_realm.client.animation.math.AnimationMath;

/** Smooth head/neck attention with faster pupil tracking of the remaining look angle. */
public final class LookMotion {
    /** All angles are in degrees; neckShare is the fraction of the total turn carried by the neck. */
    public record Limits(float yaw, float pitch, float neckShare, float eyeYaw, float eyePitch) { }
    public record Input(double time, double yaw, double pitch,
                        boolean headTracking, boolean eyeTracking, boolean alive) { }
    /** Total and neck angles, plus the remaining gaze angles, are expressed in degrees. */
    public record Pose(float yaw, float pitch, float neckYaw, float neckPitch, float eyePitch, float eyeYaw) {
        public float headYaw() { return yaw - neckYaw; }
        public float headPitch() { return pitch - neckPitch; }
    }

    /**
     * Calibrated on the head-local YZ plane while looking forward along (0, 0, -1).
     * Travel is in model pixels and the reference angles are in degrees.
     */
    public record SideEyeProjection(float horizontalTravel, float verticalTravel,
                                    float yawReferenceDegrees, float pitchReferenceDegrees) {
        /** Offset in model pixels: horizontal is head-local Z, vertical is head-local Y. */
        public EyeOffset project(Pose pose) {
            double yaw = Math.toRadians(pose.eyeYaw());
            double pitch = Math.toRadians(pose.eyePitch());
            double yawReference = Math.toRadians(yawReferenceDegrees);
            double pitchReference = Math.toRadians(pitchReferenceDegrees);
            double vertical = -verticalTravel
                    * Math.clamp(Math.sin(pitch) / Math.sin(pitchReference), -1, 1);
            double horizontal = horizontalTravel
                    * Math.clamp((1 - Math.cos(pitch) * Math.cos(yaw)) / (1 - Math.cos(yawReference)), 0, 1);
            return new EyeOffset((float) horizontal, (float) vertical);
        }
    }

    /**
     * Calibrated on the head-local XY plane for front-facing eyes looking forward along (0, 0, -1).
     * Positive eyeYaw (looking toward the entity's right, -X) translates pupils along -X; Z stays 0.
     */
    public record FrontEyeProjection(float horizontalTravel, float verticalTravel,
                                     float yawReferenceDegrees, float pitchReferenceDegrees) {
        /** Offset in model pixels: horizontal is head-local X, vertical is head-local Y. */
        public EyeOffset project(Pose pose) {
            double yaw = Math.toRadians(pose.eyeYaw());
            double pitch = Math.toRadians(pose.eyePitch());
            double yawReference = Math.toRadians(yawReferenceDegrees);
            double pitchReference = Math.toRadians(pitchReferenceDegrees);
            double horizontal = -horizontalTravel
                    * Math.clamp(Math.sin(yaw) / Math.sin(yawReference), -1, 1);
            double vertical = -verticalTravel
                    * Math.clamp(Math.sin(pitch) / Math.sin(pitchReference), -1, 1);
            return new EyeOffset((float) horizontal, (float) vertical);
        }
    }

    /** Eye translation in model pixels: horizontal is head-local Z, vertical is head-local Y. */
    public record EyeOffset(float horizontal, float vertical) { }

    private static final Pose NEUTRAL = new Pose(0, 0, 0, 0, 0, 0);
    private final Limits limits;
    private double lastTime = Double.NaN;
    private Pose pose = NEUTRAL;

    public LookMotion(Limits limits) { this.limits = limits; }

    public Pose update(Input input) {
        double time = input.time;
        if (time <= lastTime && time >= lastTime - 1.0 / 20) return pose;
        double delta = time - lastTime;
        if (!Double.isFinite(lastTime) || delta < 0 || delta > 1) {
            pose = NEUTRAL;
            delta = 0;
        }
        lastTime = time;
        if (!input.alive) return pose = NEUTRAL;
        double targetYaw = Math.clamp(input.yaw, -80, 80);
        double targetPitch = Math.clamp(input.pitch, -38, 38);
        double headYawTarget = input.headTracking ? Math.clamp(targetYaw, -limits.yaw, limits.yaw) : 0;
        double headPitchTarget = input.headTracking ? Math.clamp(targetPitch, -limits.pitch, limits.pitch) : 0;
        float yaw = (float) AnimationMath.damp(pose.yaw, headYawTarget, 8, delta);
        float pitch = (float) AnimationMath.damp(pose.pitch, headPitchTarget, 8, delta);
        float neckYaw = yaw * limits.neckShare;
        float neckPitch = pitch * limits.neckShare;
        double eyePitchTarget = input.eyeTracking
                ? Math.clamp(targetPitch - pitch, -limits.eyePitch, limits.eyePitch) : 0;
        double eyeYawTarget = input.eyeTracking
                ? Math.clamp(targetYaw - yaw, -limits.eyeYaw, limits.eyeYaw) : 0;
        pose = new Pose(yaw, pitch, neckYaw, neckPitch,
                (float) AnimationMath.damp(pose.eyePitch, eyePitchTarget, 24, delta),
                (float) AnimationMath.damp(pose.eyeYaw, eyeYawTarget, 24, delta));
        return pose;
    }
}
