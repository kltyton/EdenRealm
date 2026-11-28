package com.kltyton.eden_realm.client.animation.pose;

import java.util.HashMap;
import java.util.Map;

/** Interruptible pose blending, preserving the displayed pose and its motion at each change. */
public final class BonePoseTransition {
    public static final double DURATION_TICKS = 7;

    public enum Channel {
        ROTATION_X, ROTATION_Y, ROTATION_Z,
        TRANSLATION_X, TRANSLATION_Y, TRANSLATION_Z,
        SCALE_X, SCALE_Y, SCALE_Z
    }

    private static final class BoneMotion {
        final float[] displayed = new float[9];
        final float[] velocity = new float[9];
        final float[] origin = new float[9];
        final float[] originVelocity = new float[9];
        int initialized;
    }

    private final Map<String, BoneMotion> bones = new HashMap<>();
    private double age = Double.NaN;
    private double delta;
    private double startedAt;
    private String animation = "";
    private boolean flying;
    private boolean blending;
    private boolean repeatedFrame;

    public void beginFrame(double age, String animation, boolean flying) {
        // Minecraft may sample up to one tick behind an earlier camera or entity render pass.
        repeatedFrame = age <= this.age && age >= this.age - 1;
        if (repeatedFrame) return;
        delta = age - this.age;
        if (Double.isNaN(this.age) || delta < 0 || delta > DURATION_TICKS) {
            // A newly visible entity has no intervening displayed motion to carry forward.
            bones.clear();
            blending = false;
            delta = 0;
        } else if (!this.animation.equals(animation) && (flying || this.flying)) {
            startedAt = age;
            blending = true;
            for (BoneMotion bone : bones.values()) {
                System.arraycopy(bone.displayed, 0, bone.origin, 0, 9);
                System.arraycopy(bone.velocity, 0, bone.originVelocity, 0, 9);
            }
        }
        this.age = age;
        this.animation = animation;
        this.flying = flying;
        if (age - startedAt >= DURATION_TICKS) blending = false;
    }

    public float blend(String boneName, Channel channel, float target) {
        BoneMotion bone = bones.computeIfAbsent(boneName, _ -> new BoneMotion());
        int index = channel.ordinal();
        int bit = 1 << index;
        if ((bone.initialized & bit) == 0) {
            bone.initialized |= bit;
            bone.displayed[index] = target;
            return target;
        }
        if (repeatedFrame) return bone.displayed[index];
        float previous = bone.displayed[index];
        if (index < 3) target = previous + shortestAngle(target - previous);
        float displayed = target;
        if (blending) {
            double elapsed = age - startedAt;
            double progress = Math.clamp(elapsed / DURATION_TICKS, 0, 1);
            double weight = progress * progress * (3 - 2 * progress);
            double momentum = elapsed * (1 - progress) * (1 - progress);
            float origin = bone.origin[index];
            float difference = index < 3 ? shortestAngle(target - origin) : target - origin;
            displayed = (float) (origin + difference * weight + bone.originVelocity[index] * momentum);
        }
        bone.velocity[index] = delta > 0 ? (float) ((displayed - previous) / delta) : 0;
        bone.displayed[index] = displayed;
        return displayed;
    }

    private static float shortestAngle(float radians) {
        double turn = Math.PI * 2;
        return (float) (radians - Math.floor((radians + Math.PI) / turn) * turn);
    }
}
