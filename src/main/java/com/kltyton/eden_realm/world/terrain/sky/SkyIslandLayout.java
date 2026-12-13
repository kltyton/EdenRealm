package com.kltyton.eden_realm.world.terrain.sky;

import com.kltyton.eden_realm.world.terrain.SkyIslandShape;
import com.kltyton.eden_realm.world.terrain.TerrainProfile;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.world.level.levelgen.DensityFunction.NoiseHolder;

/** Seeded island placement and conservative bounds shared by generation and previews. */
public final class SkyIslandLayout {
    private static final double JITTER = .04;
    private static final double GAP = 32;
    private static final double MARGIN = 3;
    private static final double MAX_BASE_DIAMETER = 1420.0;
    private final NoiseHolder noise;
    private final List<TerrainProfile> profiles;
    private final double maxScale;
    private final int totalWeight;
    private final double cellSize;
    private final double maxReach;
    private final ThreadLocal<Cache> raw = ThreadLocal.withInitial(Cache::new);
    private final ThreadLocal<Cache> fitted = ThreadLocal.withInitial(Cache::new);
    private final ThreadLocal<InfillCache> infillCandidates = ThreadLocal.withInitial(InfillCache::new);
    private final ThreadLocal<InfillCache> infillIslands = ThreadLocal.withInitial(InfillCache::new);

    public record Island(long seed, double x, double z, double angle, double variation, double scale,
                         int biome, boolean mega, double radius, double reach) { }

    private static final class Cache extends LinkedHashMap<Long, Island> {
        Cache() { super(64, .75F, true); }
        @Override protected boolean removeEldestEntry(Map.Entry<Long, Island> entry) { return size() > 1024; }
    }

    private static final class InfillCache extends LinkedHashMap<Long, Optional<Island>> {
        InfillCache() { super(64, .75F, true); }
        @Override protected boolean removeEldestEntry(Map.Entry<Long, Optional<Island>> entry) { return size() > 1024; }
    }

    public SkyIslandLayout(NoiseHolder noise, List<TerrainProfile> profiles, double maxScale) {
        this.noise = noise;
        this.profiles = List.copyOf(profiles);
        this.maxScale = maxScale;
        totalWeight = profiles.stream().mapToInt(TerrainProfile::generationChancePercent).sum();
        double defaultReach = SkyIslandShape.maximumReach(MAX_BASE_DIAMETER * maxScale) + MARGIN;
        cellSize = Math.ceil((defaultReach * 2 + GAP) / (1 - JITTER * 2));
        double profileScale = profiles.stream().mapToDouble(p -> Math.sqrt(p.biomeSizePercent() / 100.0)
                * p.spacingPercent() / 100.0).max().orElseThrow();
        maxReach = SkyIslandShape.maximumReach(MAX_BASE_DIAMETER * maxScale * profileScale) + MARGIN;
    }

    public double cellSize() { return cellSize; }

    public double scale(long seed) { return 1 + (maxScale - 1) * SkyIslandRelief.unit(SkyIslandRelief.mix(seed + 4)); }

    public Island cell(int gx, int gz) {
        long key = key(gx, gz);
        return fitted.get().computeIfAbsent(key, ignored -> {
            Island source = rawCell(gx, gz);
            double cap = source.reach();
            double halo = source.reach() + maxReach + GAP;
            int minX = grid(source.x() - halo), maxX = grid(source.x() + halo);
            int minZ = grid(source.z() - halo), maxZ = grid(source.z() + halo);
            for (int z = minZ; z <= maxZ; z++) for (int x = minX; x <= maxX; x++) {
                if (x == gx && z == gz) continue;
                Island neighbor = rawCell(x, z);
                double distance = Math.hypot(source.x() - neighbor.x(), source.z() - neighbor.z());
                if (distance >= source.reach() + neighbor.reach() + GAP) continue;
                cap = Math.min(cap, (distance - GAP) * source.reach() / (source.reach() + neighbor.reach()));
            }
            double fit = (cap - MARGIN) / (source.reach() - MARGIN);
            return new Island(source.seed(), source.x(), source.z(), source.angle(), source.variation(),
                    source.scale(), source.biome(), source.mega(), source.radius() * fit, cap);
        });
    }

    private Island rawCell(int gx, int gz) {
        return raw.get().computeIfAbsent(key(gx, gz), ignored -> {
            long seed = SkyIslandRelief.mix(Double.doubleToLongBits(noise.getValue(gx * 17.0, 0, gz * 19.0))
                    ^ gx * 0x9E3779B97F4A7C15L ^ gz * 0xC2B2AE3D27D4EB4FL);
            double x = (gx + .5 + (SkyIslandRelief.unit(seed) * 2 - 1) * JITTER) * cellSize;
            double z = (gz + .5 + (SkyIslandRelief.unit(SkyIslandRelief.mix(seed)) * 2 - 1) * JITTER) * cellSize;
            return island(seed, x, z, true);
        });
    }

    private Island island(long seed, double x, double z, boolean allowMega) {
        double choice = SkyIslandRelief.unit(SkyIslandRelief.mix(seed + 2)) * totalWeight;
        int biome = 0;
        while (choice >= profiles.get(biome).generationChancePercent()) {
            choice -= profiles.get(biome).generationChancePercent();
            biome++;
        }
        double angle = SkyIslandRelief.unit(SkyIslandRelief.mix(seed + 1)) * Math.PI * 2;
        double variation = SkyIslandRelief.unit(SkyIslandRelief.mix(seed + 3));
        boolean mega = allowMega && biome != 3 && SkyIslandRelief.unit(SkyIslandRelief.mix(seed + 31)) < 1.0 / 8;
        double scale = scale(seed);
        TerrainProfile profile = profiles.get(biome);
        double diameter = (mega ? 1260 + variation * 160 : 660 + variation * 200) * scale
                * Math.sqrt(profile.biomeSizePercent() / 100.0) * profile.spacingPercent() / 100.0;
        SkyIslandShape shape = new SkyIslandShape(Double.doubleToLongBits(variation), angle);
        double radius = diameter / shape.diameter();
        return new Island(seed, x, z, angle, variation, scale, biome, mega, radius,
                radius * shape.boundingRadius() + MARGIN);
    }

    private Optional<Island> infillCandidate(int gx, int gz) {
        return infillCandidates.get().computeIfAbsent(key(gx, gz), ignored -> {
            long seed = SkyIslandRelief.mix(rawCell(gx, gz).seed() + 401);
            if (SkyIslandRelief.unit(seed) >= .44) return Optional.empty();
            Island first = cell(gx, gz);
            boolean horizontal = (SkyIslandRelief.mix(seed + 1) & 1) == 0;
            Island second = cell(gx + (horizontal ? 1 : 0), gz + (horizontal ? 0 : 1));
            Island extra = island(SkyIslandRelief.mix(seed ^ second.seed()),
                    (first.x() + second.x()) * .5, (first.z() + second.z()) * .5, false);
            double halo = extra.reach() + maxReach + GAP;
            for (int z = grid(extra.z() - halo); z <= grid(extra.z() + halo); z++) {
                for (int x = grid(extra.x() - halo); x <= grid(extra.x() + halo); x++) {
                    Island base = cell(x, z);
                    if (Math.hypot(extra.x() - base.x(), extra.z() - base.z()) < extra.reach() + base.reach() + GAP)
                        return Optional.empty();
                }
            }
            return Optional.of(extra);
        });
    }

    private Optional<Island> infill(int gx, int gz) {
        return infillIslands.get().computeIfAbsent(key(gx, gz), ignored -> {
            Optional<Island> candidate = infillCandidate(gx, gz);
            if (candidate.isEmpty()) return candidate;
            Island extra = candidate.get();
            double halo = extra.reach() + maxReach + GAP + cellSize;
            for (int z = grid(extra.z() - halo); z <= grid(extra.z() + halo); z++) {
                for (int x = grid(extra.x() - halo); x <= grid(extra.x() + halo); x++) {
                    if (z > gz || z == gz && x >= gx) continue;
                    if (!infillMayReach(x, z, extra.x(), extra.z(), extra.reach() + maxReach + GAP)) continue;
                    Optional<Island> other = infillCandidate(x, z);
                    if (other.isPresent() && Math.hypot(extra.x() - other.get().x(), extra.z() - other.get().z())
                            < extra.reach() + other.get().reach() + GAP) return Optional.empty();
                }
            }
            return candidate;
        });
    }

    public List<Island> candidates(double x, double z) {
        return candidates(x, z, 0);
    }

    public List<Island> candidates(double x, double z, double extraRadius) {
        var result = new ArrayList<Island>(4);
        double halo = maxReach + extraRadius;
        for (int gz = grid(z - halo); gz <= grid(z + halo); gz++) {
            for (int gx = grid(x - halo); gx <= grid(x + halo); gx++) {
                Island island = cell(gx, gz);
                if (Math.hypot(x - island.x(), z - island.z()) <= island.reach() + extraRadius) result.add(island);
            }
        }
        double infillHalo = halo + cellSize;
        for (int gz = grid(z - infillHalo); gz <= grid(z + infillHalo); gz++) {
            for (int gx = grid(x - infillHalo); gx <= grid(x + infillHalo); gx++) {
                if (!infillMayReach(gx, gz, x, z, halo)) continue;
                Optional<Island> extra = infill(gx, gz);
                if (extra.isPresent() && Math.hypot(x - extra.get().x(), z - extra.get().z())
                        <= extra.get().reach() + extraRadius) result.add(extra.get());
            }
        }
        return result;
    }

    public Island nearest(double x, double z) {
        int gx = grid(x), gz = grid(z);
        Island nearest = cell(gx, gz);
        double distance = Math.hypot(x - nearest.x(), z - nearest.z());
        for (int dz = -1; dz <= 1; dz++) for (int dx = -1; dx <= 1; dx++) {
            Island candidate = cell(gx + dx, gz + dz);
            double next = Math.hypot(x - candidate.x(), z - candidate.z());
            if (next < distance) { nearest = candidate; distance = next; }
        }
        for (int dz = -2; dz <= 2; dz++) for (int dx = -2; dx <= 2; dx++) {
            if (!infillMayReach(gx + dx, gz + dz, x, z, distance)) continue;
            Optional<Island> extra = infill(gx + dx, gz + dz);
            if (extra.isEmpty()) continue;
            double next = Math.hypot(x - extra.get().x(), z - extra.get().z());
            if (next < distance) { nearest = extra.get(); distance = next; }
        }
        return nearest;
    }

    public int grid(double coordinate) { return (int) Math.floor(coordinate / cellSize); }
    private boolean infillMayReach(int gx, int gz, double x, double z, double distance) {
        double allowance = distance + (.25 + JITTER) * cellSize;
        return Math.abs(x - (gx + .75) * cellSize) <= allowance
                && Math.abs(z - (gz + .75) * cellSize) <= allowance;
    }
    private static long key(int x, int z) { return ((long) x << 32) | (z & 0xffffffffL); }
}
