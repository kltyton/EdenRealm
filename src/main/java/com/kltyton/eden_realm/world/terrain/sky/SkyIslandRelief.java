package com.kltyton.eden_realm.world.terrain.sky;

import com.kltyton.eden_realm.world.terrain.TerrainProfile;

/** Local vertical coordinates keep island thickness independent of horizontal placement. */
public final class SkyIslandRelief {
    public static final int MIN_BOTTOM = -49;
    public static final int MAX_SURFACE = 503;

    private SkyIslandRelief() { }

    public static double elevation(long seed, TerrainProfile profile) {
        // Multi-tiered sky archipelago altitudes spanning Y = 162..396 (straddling the 192.33 cloud sea).
        return Math.clamp(162 + unit(mix(seed + 71)) * 234 + profile.elevationOffset(), 96, 442);
    }

    public static double height(double altitude, double unscaledY, double scale) {
        return altitude + (unscaledY - altitude) * scale;
    }

    public static int surface(double altitude, double unscaledY, double scale) {
        return (int) Math.ceil(surfaceHeight(altitude, unscaledY, scale));
    }

    public static double surfaceHeight(double altitude, double unscaledY, double scale) {
        return Math.clamp(height(altitude, unscaledY, scale), MIN_BOTTOM + 8, MAX_SURFACE);
    }

    public static double rockDepth(double altitude, double lowestTop, double scale, double radius,
                                   double shape, boolean mega, long seed) {
        double growth = Math.clamp((radius - 96) / 112, 0, 1);
        growth = growth * growth * (3 - 2 * growth);
        double original = (mega ? 124 : 74) + unit(mix(seed + 103)) * 34;
        double broadDepth = (76 + 245 * -Math.expm1(-radius / 480.0))
                * (.97 + unit(mix(seed + 107)) * .06);
        double requested = (original * (1 - growth) + broadDepth * growth) * shape;
        double budget = (height(altitude, lowestTop, scale) - MIN_BOTTOM) / scale;
        return Math.max(4, Math.min(Math.min(requested, radius * (.72 + .34 * growth)), budget));
    }

    public static double shoulderDepth(double radius, double referenceDepth) {
        double growth = Math.clamp((radius - 48) / 144, 0, 1);
        growth = growth * growth * (3 - 2 * growth);
        return 5 + (14 + 10 * referenceDepth) * growth;
    }

    public static double ridgeProfile(double rootDistanceSquared, double toe, double amplitude,
                                      double shoulderFraction, double coast) {
        double root = 1 - rootDistanceSquared;
        double edge = 1 - Math.pow(1 - Math.clamp(coast, 0, 1), 3);
        return amplitude * root * (shoulderFraction + (1 - shoulderFraction) * toe) * edge;
    }

    public static double roundedSlope(double distance) {
        double position = Math.clamp(distance, 0, 1);
        double rounding = .30;
        return (Math.hypot(position, rounding) - rounding) / (Math.hypot(1, rounding) - rounding);
    }

    /** A local crest tapers to a point and rejoins the surrounding slope with the same derivative. */
    public static double crestDistance(double distance) {
        double position = Math.clamp(distance, 0, 1);
        double reach = .16;
        if (position >= reach) return position;
        double t = Math.sqrt(position / reach);
        return reach * t * (1 - t * t + t * t * t);
    }

    public static double mainPeakProfile(double distance, double coast) {
        double reach = Math.clamp(distance, 0, 1);
        double position = crestDistance(reach);
        double smooth = position * position * (3 - 2 * position);
        double core = 1 - .5 * smooth - .5 * roundedSlope(position);
        double mountain = .82 * core + .18 * (1 - position);
        double edge = 1 - Math.pow(1 - Math.clamp(coast, 0, 1), 3);
        return mountain * edge;
    }

    /** The continuous terrace slope converges at the main peak, which remains the lowest point. */
    public static double mountainBottom(double elevation, double rockOffset, double depth, double fraction) {
        double slope = depth * Math.tanh(rockOffset / depth);
        return elevation - depth * fraction + slope * (1 - fraction);
    }

    /** Joins the surface's physical support to the mountain with a continuous slope. */
    public static double supportedBottom(double surface, double mountainBottom, double minimumSupport,
                                         double deepestBottom) {
        double supportBottom = surface - minimumSupport;
        double available = Math.max(0, supportBottom - deepestBottom);
        double supportWidth = 2 * minimumSupport;
        double width = supportWidth * available / (supportWidth + available);
        if (width == 0) return Math.min(supportBottom, mountainBottom);
        double overlap = Math.max(0, width - Math.abs(supportBottom - mountainBottom)) / width;
        return Math.min(supportBottom, mountainBottom) - width * overlap * overlap * .25;
    }

    /** Blend only the coastal shoulder; interior depth belongs to the reference's independent lobes. */
    public static double undersideDepth(double depth, double shoulder, double inset) {
        if (depth <= 0) return 0;
        double edge = Math.min(depth, shoulder);
        double remaining = depth - edge;
        if (remaining <= 0 || inset <= 0) return edge;
        double shoreWidth = Math.clamp(shoulder, 6, 24);
        return edge + remaining * -Math.expm1(-inset / shoreWidth);
    }

    public static double subsidiaryElevation(double parent, long seed) {
        // Dramatic vertical staggering for cloud-chain islands and floating monoliths across Y = 72..468.
        return Math.clamp(parent + (unit(mix(seed + 113)) - .5) * 184, 72, 468);
    }

    public static double hills(long seed, double x, double z) {
        double height = 0;
        for (int i = 0; i < 5; i++) {
            long part = mix(seed + i * 17L + 137);
            double cx = (unit(part) - .5) * 1.15;
            double cz = (unit(mix(part)) - .5) * 1.15;
            double width = .34 + unit(mix(part + 1)) * .30;
            double t = Math.clamp(1 - Math.hypot(x - cx, z - cz) / width, 0, 1);
            height += t * t * (3 - 2 * t) * (7.5 + unit(mix(part + 2)) * 11.5);
        }
        return height;
    }

    public static double unit(long value) { return (value >>> 11) * 0x1.0p-53; }

    public static long mix(long value) {
        value = (value ^ (value >>> 30)) * 0xBF58476D1CE4E5B9L;
        value = (value ^ (value >>> 27)) * 0x94D049BB133111EBL;
        return value ^ (value >>> 31);
    }
}
