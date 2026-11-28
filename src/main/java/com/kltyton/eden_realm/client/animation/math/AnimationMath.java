package com.kltyton.eden_realm.client.animation.math;

/** Continuous interpolation primitives shared by procedural entity animation. */
public final class AnimationMath {
    private AnimationMath() { }

    public static double clamp(double value, double minimum, double maximum) {
        return Math.max(minimum, Math.min(maximum, value));
    }

    public static double wrap(double degrees) {
        return degrees - Math.floor((degrees + 180) / 360) * 360;
    }

    public static double damp(double current, double target, double rate, double delta) {
        return current + (target - current) * -Math.expm1(-rate * Math.max(0, delta));
    }

    public static double smooth(double value) {
        value = clamp(value, 0, 1);
        return value * value * (3 - 2 * value);
    }

    public static double blinkCurve(double seconds) {
        if (seconds < 0 || seconds >= .2) return 0;
        if (seconds < .055) return smooth(seconds / .055);
        if (seconds < .08) return 1;
        return 1 - smooth((seconds - .08) / .12);
    }
}
