package com.kltyton.eden_realm.world.terrain;

/** Three continuous terrace layouts with four flower colors in island-local coordinates. */
public final class SkyTerracePattern {
    private SkyTerracePattern() { }

    public record Sample(double grade, int flowerColor) { }

    public static Sample sample(double u, double v, double radius, double variation,
                                double amplitude, double broad, double rough) {
        long seed = mix(Double.doubleToLongBits(variation));
        int layout = (int) Math.floorMod(seed, 3L);
        double direction = variation * Math.PI * 2;
        double along = (u * Math.cos(direction) + v * Math.sin(direction)) / radius;
        double across = (v * Math.cos(direction) - u * Math.sin(direction)) / radius;
        double slope = switch (layout) {
            case 0 -> along * 0.90 + across * 0.12
                    + Math.sin(across * 3.2 + direction) * 0.16
                    + Math.sin(along * 1.8 - across * 1.3) * 0.08 + broad * 0.08;
            case 1 -> along + Math.sin(across * 3.4 + direction) * 0.16 + broad * 0.08;
            case 2 -> along * 0.82 + across * 0.18 + Math.sin(across * 2.9 + direction) * 0.24
                    + Math.sin(along * 2.1 - across * 1.4) * 0.13 + broad * 0.05;
            default -> throw new IllegalStateException("Unknown terrace layout: " + layout);
        };
        double grade = slope * amplitude;
        double stripe = grade / 9.0 + variation * 3.0 + rough * 0.018;
        double phase = stripe - Math.floor(stripe);
        double first = layout == 0 ? 0.42 : layout == 1 ? 0.34 : 0.58 + Math.sin(across * 4.3 + direction) * 0.08;
        double second = layout == 0 ? 0.70 : layout == 1 ? 0.72 : 0.83 + Math.cos(across * 3.1) * 0.05;
        int color;
        if (Math.min(phase, 1.0 - phase) < 0.018
                || Math.abs(phase - first) < 0.018 || Math.abs(phase - second) < 0.018) {
            color = -1;
        } else if (layout == 0) {
            color = phase < first ? 0 : phase < second ? 2 : 1;
        } else if (layout == 1) {
            color = phase < first ? 0 : phase < second ? 1 : 2;
        } else {
            color = phase < first ? 1 : phase < second ? 0 : 2;
        }
        if (color == 2) {
            double purpleStart = layout == 0 ? first : second;
            double purpleEnd = layout == 0 ? second : 1.0;
            double middle = (purpleStart + purpleEnd) * 0.5;
            if (Math.abs(phase - middle) < 0.012) color = -1;
            else if (phase < middle) color = 3;
        }
        return new Sample(grade, color);
    }

    private static long mix(long value) {
        value = (value ^ (value >>> 30)) * 0xBF58476D1CE4E5B9L;
        value = (value ^ (value >>> 27)) * 0x94D049BB133111EBL;
        return value ^ (value >>> 31);
    }
}
