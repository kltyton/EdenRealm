package com.kltyton.eden_realm.world.feature;

import com.kltyton.eden_realm.common.block.tree.ERWoodSet;
import com.kltyton.eden_realm.registry.ERBlocks;
import com.kltyton.eden_realm.world.terrain.SkyLandformDensity;
import com.kltyton.eden_realm.world.tree.TreeDecorations;
import com.kltyton.eden_realm.world.tree.TreePlacement;
import com.kltyton.eden_realm.world.tree.TreeSpecies;
import com.kltyton.eden_realm.world.tree.shape.TreeShape;
import com.kltyton.eden_realm.world.tree.shape.TreeShapeFactory;
import com.mojang.serialization.Codec;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.TreeFeature;
import net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

/** Checks the complete tree before committing its trunk, supported canopy and rooted base. */
public final class EdenTreeFeature extends Feature<TreeConfiguration> {
    private final ERWoodSet wood;
    private final int variant;
    private final boolean natural;

    public EdenTreeFeature(Codec<TreeConfiguration> codec, ERWoodSet wood) {
        this(codec, wood, 0);
    }

    public EdenTreeFeature(Codec<TreeConfiguration> codec, ERWoodSet wood, int variant) {
        this(codec, wood, variant, false);
    }

    public EdenTreeFeature(Codec<TreeConfiguration> codec, ERWoodSet wood, int variant, boolean natural) {
        super(codec);
        this.wood = wood;
        this.variant = variant;
        this.natural = natural;
    }

    @Override
    public boolean place(FeaturePlaceContext<TreeConfiguration> context) {
        var level = context.level();
        var origin = context.origin();
        boolean lakeIslet = false;
        boolean smallCloudIsland = false;
        if (natural) {
            var biome = level.getBiome(origin);
            boolean skyMirror = wood == ERWoodSet.STARSHINE
                    && biome.is(com.kltyton.eden_realm.ERConstants.id("sky_mirror_lake"));
            boolean cloudChain = wood == ERWoodSet.STARSHINE
                    && biome.is(com.kltyton.eden_realm.ERConstants.id("cloud_island_chain"));
            if (skyMirror || cloudChain) {
                var column = SkyLandformDensity.from(level.getLevel().getChunkSource().randomState())
                        .sample(origin.getX(), origin.getZ());
                boolean onSurface = column.top() == origin.getY();
                lakeIslet = skyMirror && column.lakeIslet() && onSurface;
                smallCloudIsland = cloudChain && column.smallCloudIsland() && onSurface;
            }
            if ((wood == ERWoodSet.SILVER_FROST_FIR
                    && (biome.is(com.kltyton.eden_realm.ERConstants.id("frost_stream_valley"))
                    || biome.is(com.kltyton.eden_realm.ERConstants.id("silver_frost_lakeshore")))
                    || skyMirror && !lakeIslet)
                    && !IcyPineFeature.nearRealWaterShore(level, origin)) return false;
            if (wood == ERWoodSet.SILVER_FROST_FIR
                    && biome.is(com.kltyton.eden_realm.ERConstants.id("frost_rock_plateau"))
                    && !IcyPineFeature.onBroadLevelGround(level, origin)) return false;
        }
        var random = context.random();
        if (smallCloudIsland && random.nextInt(3) != 0) return false;
        var config = context.config();
        var material = ERBlocks.woodBlocks(wood);
        BlockPos soil = origin.below();
        if (!TreePlacement.canWrite(level, origin) || !TreePlacement.canWrite(level, soil)
                || !material.sapling().get().defaultBlockState().canSurvive(level, origin)) return false;
        int height;
        if (lakeIslet || smallCloudIsland) {
            height = TreeSpecies.smallIslandStarshineHeight(random);
        } else {
            height = config.trunkPlacer.getTreeHeight(random);
            height += config.foliagePlacer.foliageHeight(random, height, config);
        }
        if (height < 6 || !level.isInsideBuildHeight(origin.above(height + 3))) return false;
        TreeShape shape = TreeShapeFactory.create(wood, height, random, variant);
        var planned = shape.finish();
        BoundingBox plannedBounds = BoundingBox.encapsulatingPositions(planned.keySet()).orElseThrow();
        if (!TreePlacement.canWrite(level, origin.offset(plannedBounds.minX() - 1, plannedBounds.minY() - 1, plannedBounds.minZ() - 1))
                || !TreePlacement.canWrite(level, origin.offset(plannedBounds.maxX() + 1, plannedBounds.maxY() + 1, plannedBounds.maxZ() + 1))) return false;
        Map<BlockPos, BlockState> blocks = new LinkedHashMap<>();
        Set<BlockPos> logs = new HashSet<>();
        Set<BlockPos> leaves = new HashSet<>();
        Set<BlockPos> optionalRoots = new HashSet<>();
        BlockState mapleLeaves = wood == ERWoodSet.HONEY_MAPLE ? config.foliageProvider.getState(level, random, origin) : null;
        for (var entry : planned.entrySet()) {
            var part = entry.getValue();
            BlockPos pos = origin.offset(entry.getKey());
            boolean writable = TreePlacement.canWrite(level, pos);
            if (!writable) {
                if (part == TreeShape.Part.ROOT) continue;
                return false;
            }
            boolean replaceable = TreeFeature.validTreePos(level, pos)
                    || pos.equals(origin) && level.getBlockState(pos).is(material.sapling().get());
            if (part == TreeShape.Part.ROOT) {
                if (!replaceable || !TreePlacement.canWrite(level, pos.below())
                        || !material.sapling().get().defaultBlockState().canSurvive(level, pos)) continue;
                optionalRoots.add(pos);
                blocks.put(pos, material.wood().get().defaultBlockState());
                continue;
            }
            if (!replaceable) return false;
            if (part == TreeShape.Part.LEAF) {
                blocks.put(pos, mapleLeaves == null ? config.foliageProvider.getState(level, random, pos) : mapleLeaves);
                leaves.add(pos);
            } else {
                Direction.Axis axis = switch (part) {
                    case LOG_X -> Direction.Axis.X;
                    case LOG_Z -> Direction.Axis.Z;
                    default -> Direction.Axis.Y;
                };
                BlockState timber = part == TreeShape.Part.BARK ? material.wood().get().defaultBlockState()
                        : config.trunkProvider.getState(level, random, pos);
                blocks.put(pos, timber.setValue(BlockStateProperties.AXIS, axis));
                logs.add(pos);
            }
        }
        // Optional surface roots must remain attached when terrain or existing blocks trim a ray.
        var rootQueue = new ArrayDeque<BlockPos>(logs);
        Set<BlockPos> attachedRoots = new HashSet<>();
        while (!rootQueue.isEmpty()) {
            BlockPos pos = rootQueue.removeFirst();
            for (Direction direction : Direction.values()) {
                BlockPos neighbor = pos.relative(direction);
                if (optionalRoots.contains(neighbor) && attachedRoots.add(neighbor)) rootQueue.addLast(neighbor);
            }
        }
        optionalRoots.stream().filter(pos -> !attachedRoots.contains(pos)).forEach(blocks::remove);
        logs.addAll(attachedRoots);
        if (!level.getBlockState(soil).onTreeGrow(level, (pos, state) -> level.setBlock(pos, state, 19), random, soil, config)) {
            BlockState below = config.belowTrunkProvider.getOptionalState(level, random, soil);
            if (below != null) level.setBlock(soil, below, 19);
        }
        blocks.forEach((pos, state) -> level.setBlock(pos, state, 19));
        BoundingBox bounds = BoundingBox.encapsulatingPositions(blocks.keySet()).orElseThrow();
        var filled = TreeFeature.updateLeaves(level, bounds, logs, Set.of(), Set.of(soil));
        StructureTemplate.updateShapeAtEdge(level, 3, filled, bounds.minX(), bounds.minY(), bounds.minZ());
        TreeDecorations.vines(level, wood, leaves, random);
        return true;
    }
}
