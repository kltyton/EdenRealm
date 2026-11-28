package com.kltyton.eden_realm.world.terrain;

import com.kltyton.eden_realm.ERConstants;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicIntegerArray;
import java.util.concurrent.atomic.AtomicReferenceArray;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.BiomeResolver;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.RandomState;

/** The icy biome source has five identical climate intervals and one discrete, Y-independent region axis. */
final class IcyPreviewBiomes implements BiomeResolver {
    private final DensityFunction regions;
    private final List<? extends Holder<Biome>> biomes;
    private final Climate.Sampler sampler;
    private final int firstQuartX, firstQuartZ, side;
    private final int firstBlockX, firstBlockZ, blockSide;
    private final AtomicReferenceArray<Holder<Biome>> columns;
    private final Map<Long, Holder<Biome>> outsideColumns = new ConcurrentHashMap<>();

    IcyPreviewBiomes(RegistryAccess.Frozen registries, RandomState randomState, boolean sky,
                     int firstChunkX, int firstChunkZ, int chunks) {
        regions = randomState.router().temperature();
        sampler = randomState.sampler();
        var lookup = registries.lookupOrThrow(Registries.BIOME);
        biomes = (sky ? SkyLandformDensity.ALL_BIOMES : IcyLandformDensity.BIOMES).stream().map(id ->
                lookup.getOrThrow(ResourceKey.create(Registries.BIOME, ERConstants.id(id)))).toList();
        firstQuartX = firstChunkX * 4 - 1;
        firstQuartZ = firstChunkZ * 4 - 1;
        side = chunks * 4 + 2;
        firstBlockX = firstChunkX * 16;
        firstBlockZ = firstChunkZ * 16;
        blockSide = chunks * 16;
        columns = new AtomicReferenceArray<>(side * side);
    }

    BiomeManager manager(long zoomSeed) {
        AtomicIntegerArray uniformColumns = new AtomicIntegerArray(blockSide * blockSide);
        return new BiomeManager((x, y, z) -> getNoiseBiome(x, y, z, sampler), zoomSeed) {
            @Override
            public Holder<Biome> getBiome(BlockPos pos) {
                int localX = pos.getX() - firstBlockX, localZ = pos.getZ() - firstBlockZ;
                if (localX < 0 || localX >= blockSide || localZ < 0 || localZ >= blockSide) {
                    return super.getBiome(pos);
                }
                int index = localZ * blockSide + localX;
                int uniform = uniformColumns.get(index);
                if (uniform == 0) {
                    int quartX = (pos.getX() - 2) >> 2, quartZ = (pos.getZ() - 2) >> 2;
                    Holder<Biome> biome = getNoiseBiome(quartX, 0, quartZ, sampler);
                    boolean same = biome == getNoiseBiome(quartX + 1, 0, quartZ, sampler)
                            && biome == getNoiseBiome(quartX, 0, quartZ + 1, sampler)
                            && biome == getNoiseBiome(quartX + 1, 0, quartZ + 1, sampler);
                    uniform = same ? biomes.indexOf(biome) + 1 : -1;
                    uniformColumns.compareAndSet(index, 0, uniform);
                }
                return uniform > 0 ? biomes.get(uniform - 1) : super.getBiome(pos);
            }
        };
    }

    @Override
    public Holder<Biome> getNoiseBiome(int x, int y, int z, Climate.Sampler sampler) {
        int localX = x - firstQuartX, localZ = z - firstQuartZ;
        if (localX >= 0 && localX < side && localZ >= 0 && localZ < side) {
            int index = localZ * side + localX;
            Holder<Biome> cached = columns.get(index);
            if (cached != null) return cached;
            Holder<Biome> sampled = sample(x, z);
            columns.compareAndSet(index, null, sampled);
            return sampled;
        }
        long key = ((long) x << 32) | (z & 0xffffffffL);
        return outsideColumns.computeIfAbsent(key, ignored -> sample(x, z));
    }

    private Holder<Biome> sample(int x, int z) {
        return biomes.get((int) Math.round(
                Math.clamp((regions.compute(new DensityFunction.SinglePointContext(
                        QuartPos.toBlock(x), 64, QuartPos.toBlock(z))) + 0.9) * (biomes.size() - 1) / 1.8, 0, biomes.size() - 1)));
    }
}
