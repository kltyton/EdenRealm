package com.kltyton.eden_realm.data.tag;

import com.kltyton.eden_realm.ERConstants;
import com.kltyton.eden_realm.common.block.tree.ERWoodSet;
import com.kltyton.eden_realm.registry.ERBlocks;
import com.kltyton.eden_realm.registry.content.block.ERCoralBlocks;
import com.kltyton.eden_realm.registry.content.block.ERHarvestBlocks;
import com.kltyton.eden_realm.registry.content.block.ERPlantBlocks;
import com.kltyton.eden_realm.registry.content.block.ERSkyBlocks;
import com.kltyton.eden_realm.registry.content.block.ERTerrainBlocks;
import com.kltyton.eden_realm.registry.content.block.ERMeadowBlocks;
import com.kltyton.eden_realm.registry.content.block.EROceanBlocks;
import com.kltyton.eden_realm.registry.content.block.ERSucculentBlocks;
import com.kltyton.eden_realm.registry.content.block.ERMineralBlocks;
import com.kltyton.eden_realm.registry.tag.ERTags;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.tags.BlockTags;
import net.neoforged.neoforge.common.data.BlockTagsProvider;
import org.jspecify.annotations.NonNull;

public final class ERBlockTagsProvider extends BlockTagsProvider {
    public ERBlockTagsProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> lookupProvider) {
        super(output, lookupProvider, ERConstants.MOD_ID);
    }

    @Override
    protected void addTags(HolderLookup.@NonNull Provider registries) {
        tag(BlockTags.LEAVES).add(ERBlocks.HONEY_MAPLE_RED_LEAVES.getKey());
        tag(ERTags.Blocks.EDEN_REALM_LEAVES).add(ERBlocks.HONEY_MAPLE_RED_LEAVES.getKey());
        tag(BlockTags.MINEABLE_WITH_HOE).add(ERBlocks.HONEY_MAPLE_RED_LEAVES.getKey());
        tag(BlockTags.LEAVES).add(ERBlocks.HONEY_MAPLE_ORANGE_LEAVES.getKey());
        tag(ERTags.Blocks.EDEN_REALM_LEAVES).add(ERBlocks.HONEY_MAPLE_ORANGE_LEAVES.getKey());
        tag(BlockTags.MINEABLE_WITH_HOE).add(ERBlocks.HONEY_MAPLE_ORANGE_LEAVES.getKey());
        tag(BlockTags.MINEABLE_WITH_AXE).add(ERBlocks.GLOOMLIGHT_ROOTS.getKey());
        for (var leaves : ERHarvestBlocks.floweringLeaves()) {
            tag(BlockTags.LEAVES).add(leaves.getKey());
            tag(ERTags.Blocks.EDEN_REALM_LEAVES).add(leaves.getKey());
        }
        tag(BlockTags.CROPS).add(ERHarvestBlocks.DEWSPIKE_GRAIN.getKey());
        for (var fruit : ERHarvestBlocks.fruits()) {
            tag(ERTags.Blocks.EDEN_REALM_TREE_FRUITS).add(fruit.getKey());
        }
        for (ERWoodSet wood : ERWoodSet.values()) {
            ERBlocks.WoodBlocks blocks = ERBlocks.woodBlocks(wood);

            tag(ERTags.Blocks.EDEN_REALM_LOGS)
                    .add(blocks.log().getKey())
                    .add(blocks.wood().getKey())
                    .add(blocks.strippedLog().getKey())
                    .add(blocks.strippedWood().getKey());
            tag(ERTags.Blocks.EDEN_REALM_PLANKS)
                    .add(blocks.planks().getKey());
            tag(ERTags.Blocks.EDEN_REALM_SHELVES)
                    .add(blocks.shelf().getKey());
            tag(ERTags.Blocks.EDEN_REALM_LEAVES)
                    .add(blocks.leaves().getKey());
            tag(ERTags.Blocks.EDEN_REALM_SAPLINGS)
                    .add(blocks.sapling().getKey());

            tag(BlockTags.LOGS)
                    .add(blocks.log().getKey())
                    .add(blocks.wood().getKey())
                    .add(blocks.strippedLog().getKey())
                    .add(blocks.strippedWood().getKey());
            tag(BlockTags.OVERWORLD_NATURAL_LOGS)
                    .add(blocks.log().getKey());
            tag(BlockTags.PLANKS)
                    .add(blocks.planks().getKey());
            tag(BlockTags.WOODEN_STAIRS)
                    .add(blocks.stairs().getKey());
            tag(BlockTags.STAIRS)
                    .add(blocks.stairs().getKey());
            tag(BlockTags.WOODEN_SLABS)
                    .add(blocks.slab().getKey());
            tag(BlockTags.SLABS)
                    .add(blocks.slab().getKey());
            tag(BlockTags.WOODEN_FENCES)
                    .add(blocks.fence().getKey());
            tag(BlockTags.FENCES)
                    .add(blocks.fence().getKey());
            tag(BlockTags.FENCE_GATES)
                    .add(blocks.fenceGate().getKey());
            tag(BlockTags.WOODEN_BUTTONS)
                    .add(blocks.button().getKey());
            tag(BlockTags.BUTTONS)
                    .add(blocks.button().getKey());
            tag(BlockTags.WOODEN_PRESSURE_PLATES)
                    .add(blocks.pressurePlate().getKey());
            tag(BlockTags.PRESSURE_PLATES)
                    .add(blocks.pressurePlate().getKey());
            tag(BlockTags.WOODEN_SHELVES)
                    .add(blocks.shelf().getKey());
            tag(BlockTags.LEAVES)
                    .add(blocks.leaves().getKey());
            tag(BlockTags.WOODEN_DOORS)
                    .add(blocks.door().getKey());
            tag(BlockTags.DOORS)
                    .add(blocks.door().getKey());
            tag(BlockTags.WOODEN_TRAPDOORS)
                    .add(blocks.trapdoor().getKey());
            tag(BlockTags.TRAPDOORS)
                    .add(blocks.trapdoor().getKey());
            tag(BlockTags.STANDING_SIGNS)
                    .add(blocks.sign().getKey());
            tag(BlockTags.WALL_SIGNS)
                    .add(blocks.wallSign().getKey());
            tag(BlockTags.SIGNS)
                    .add(blocks.sign().getKey())
                    .add(blocks.wallSign().getKey());
            tag(BlockTags.CEILING_HANGING_SIGNS)
                    .add(blocks.hangingSign().getKey());
            tag(BlockTags.WALL_HANGING_SIGNS)
                    .add(blocks.wallHangingSign().getKey());
            tag(BlockTags.ALL_HANGING_SIGNS)
                    .add(blocks.hangingSign().getKey())
                    .add(blocks.wallHangingSign().getKey());
            tag(BlockTags.ALL_SIGNS)
                    .add(blocks.sign().getKey())
                    .add(blocks.wallSign().getKey())
                    .add(blocks.hangingSign().getKey())
                    .add(blocks.wallHangingSign().getKey());

            tag(BlockTags.MINEABLE_WITH_AXE)
                    .add(blocks.log().getKey())
                    .add(blocks.wood().getKey())
                    .add(blocks.strippedLog().getKey())
                    .add(blocks.strippedWood().getKey())
                    .add(blocks.planks().getKey())
                    .add(blocks.stairs().getKey())
                    .add(blocks.slab().getKey())
                    .add(blocks.fence().getKey())
                    .add(blocks.fenceGate().getKey())
                    .add(blocks.button().getKey())
                    .add(blocks.pressurePlate().getKey())
                    .add(blocks.shelf().getKey())
                    .add(blocks.door().getKey())
                    .add(blocks.trapdoor().getKey())
                    .add(blocks.sign().getKey())
                    .add(blocks.wallSign().getKey())
                    .add(blocks.hangingSign().getKey())
                    .add(blocks.wallHangingSign().getKey());
            tag(BlockTags.MINEABLE_WITH_HOE)
                    .add(blocks.leaves().getKey());
        }

        var pickaxe = tag(BlockTags.MINEABLE_WITH_PICKAXE);
        tag(BlockTags.BASE_STONE_OVERWORLD).add(ERTerrainBlocks.RAW_ROCK.getKey());
        tag(BlockTags.STONE_ORE_REPLACEABLES).add(ERTerrainBlocks.RAW_ROCK.getKey());
        tag(BlockTags.OVERWORLD_CARVER_REPLACEABLES).add(ERTerrainBlocks.RAW_ROCK.getKey());
        ERMineralBlocks.entries().forEach(entry -> {
            pickaxe.add(entry.block().getKey());
            tag(net.neoforged.neoforge.common.Tags.Blocks.STORAGE_BLOCKS).add(entry.block().getKey());
        });
        tag(BlockTags.NEEDS_STONE_TOOL).add(ERMineralBlocks.PRIMAL_RADIANCE_BLOCK.getKey())
                .add(ERMineralBlocks.RAW_PRIMAL_RADIANCE_BLOCK.getKey());
        tag(BlockTags.NEEDS_IRON_TOOL).add(ERMineralBlocks.ROCK_STEEL_BLOCK.getKey())
                .add(ERMineralBlocks.RAW_ROCK_STEEL_BLOCK.getKey()).add(ERMineralBlocks.SINKING_STAR_BLOCK.getKey())
                .add(ERMineralBlocks.RAW_SINKING_STAR_BLOCK.getKey());
        EROceanBlocks.stones().forEach(holder -> pickaxe.add(holder.getKey()));
        pickaxe.add(ERTerrainBlocks.ERODED_SANDSTONE_PILLAR.getKey());
        List.of(
                        ERTerrainBlocks.WEATHERED_ROCK,
                        ERTerrainBlocks.ROOTED_ROCK,
                        ERTerrainBlocks.BOUNDARY_ROCK,
                        ERTerrainBlocks.RUBBLE,
                        ERTerrainBlocks.TUNDRA_ROCK,
                        ERTerrainBlocks.SHALE,
                        ERTerrainBlocks.RAW_ROCK,
                        ERTerrainBlocks.CHISELED_RAW_ROCK_BRICKS,
                        ERTerrainBlocks.MOSSY_RAW_ROCK_PILLAR,
                        ERTerrainBlocks.RAW_ROCK_PILLAR,
                        ERTerrainBlocks.SEA_VALLEY_STONE_PILLAR,
                        ERTerrainBlocks.TEMPLE_STONE_PILLAR,
                        ERTerrainBlocks.MOSSY_TEMPLE_STONE_PILLAR,
                        ERTerrainBlocks.COAST_SANDSTONE_PILLAR,
                        ERTerrainBlocks.AMBER_SANDSTONE_PILLAR,
                        ERTerrainBlocks.OASIS_SANDSTONE_PILLAR,
                        ERTerrainBlocks.STAR_SANDSTONE_PILLAR,
                        ERTerrainBlocks.MOSSY_RAW_ROCK_BRICKS,
                        ERTerrainBlocks.RAW_ROCK_BRICKS,
                        ERTerrainBlocks.RAW_ROCK_COAL_ORE,
                        ERTerrainBlocks.RAW_ROCK_IRON_ORE,
                        ERTerrainBlocks.PRIMAL_RADIANCE_ORE,
                        ERTerrainBlocks.ROCK_STEEL_ORE,
                        ERTerrainBlocks.SINKING_STAR_ORE,
                        ERTerrainBlocks.FLOATING_ISLAND_ROCK,
                        ERTerrainBlocks.WHITE_CLIFF_ROCK,
                        ERTerrainBlocks.SKY_PLATFORM_STONE,
                        ERTerrainBlocks.ICE_CRYSTAL_ROCK,
                        ERTerrainBlocks.FROST_PATTERN_STONE,
                        ERTerrainBlocks.AMBER_CRYSTAL_BLOCK,
                        ERTerrainBlocks.SUN_ROCK,
                        ERTerrainBlocks.SPRING_STONE,
                        ERTerrainBlocks.ERODED_SANDSTONE)
                .forEach(holder -> pickaxe.add(holder.getKey()));
        pickaxe.add(ERSkyBlocks.CLOUD_COURT_STONE.getKey())
                .add(ERSkyBlocks.CLOUD_COURT_STONE_PILLAR.getKey())
                .add(ERSkyBlocks.SKY_POOL_STONE.getKey());
        for (ERTerrainBlocks.SandstoneSet set : List.of(
                ERTerrainBlocks.COAST, ERTerrainBlocks.AMBER, ERTerrainBlocks.OASIS, ERTerrainBlocks.STAR,
                ERTerrainBlocks.ERODED)) {
            pickaxe.add(set.sandstone().getKey())
                    .add(set.smoothSandstone().getKey())
                    .add(set.cutSandstone().getKey())
                    .add(set.chiseledSandstone().getKey());
        }

        var shovel = tag(BlockTags.MINEABLE_WITH_SHOVEL)
                .add(EROceanBlocks.SEAWEED_SAND.getKey())
                .add(ERTerrainBlocks.ERODED.sand().getKey())
                .add(ERTerrainBlocks.EDEN_DIRT.getKey())
                .add(ERTerrainBlocks.EDEN_DIRT_PATH.getKey())
                .add(ERTerrainBlocks.EDEN_FARMLAND.getKey())
                .add(ERTerrainBlocks.THIN_CLOUD_SOIL.getKey())
                .add(ERTerrainBlocks.SEDIMENTARY_SILT.getKey())
                .add(ERTerrainBlocks.PEAT_BLOCK.getKey())
                .add(ERTerrainBlocks.WET_SWAMP_SOIL.getKey())
                .add(ERTerrainBlocks.RIVER_MUD.getKey())
                .add(ERTerrainBlocks.CRACKED_SOIL.getKey())
                .add(ERTerrainBlocks.PARCHED_SOIL.getKey())
                .add(ERTerrainBlocks.EDEN_PODZOL.getKey())
                .add(ERTerrainBlocks.EDEN_MYCELIUM.getKey())
                .add(ERTerrainBlocks.COAST.sand().getKey())
                .add(ERTerrainBlocks.AMBER.sand().getKey())
                .add(ERTerrainBlocks.OASIS.sand().getKey())
                .add(ERTerrainBlocks.STAR.sand().getKey());
        shovel.add(ERSkyBlocks.CLOUD.getKey())
                .add(ERSkyBlocks.DENSE_CLOUD.getKey())
                .add(ERSkyBlocks.ROSY_CLOUD.getKey())
                .add(ERSkyBlocks.DENSE_ROSY_CLOUD.getKey());
        shovel.add(ERTerrainBlocks.EDEN_GRASS_BLOCK.getKey())
                .add(ERTerrainBlocks.GRASS_COVERED_RAW_ROCK.getKey())
                .add(ERTerrainBlocks.GRASS_COVERED_FLOATING_ISLAND_ROCK.getKey());

        tag(BlockTags.MINEABLE_WITH_HOE)
                .add(ERPlantBlocks.ROTTING_WOOD_FUNGUS_MAT.getKey());
        tag(BlockTags.CLIMBABLE)
                .add(ERSkyBlocks.CLOUD_FLEECE_VINE.getKey())
                .add(ERPlantBlocks.ANCIENT_SPIRIT_VINE.getKey())
                .add(ERPlantBlocks.FALLEN_BLOSSOM_VINE.getKey())
                .add(ERPlantBlocks.MISTWOOD_VINE.getKey());
        tag(BlockTags.NEEDS_STONE_TOOL)
                .add(ERTerrainBlocks.PRIMAL_RADIANCE_ORE.getKey());
        tag(BlockTags.NEEDS_IRON_TOOL).add(ERTerrainBlocks.RAW_ROCK_IRON_ORE.getKey())
                .add(ERTerrainBlocks.RAW_ROCK_COAL_ORE.getKey())
                .add(ERTerrainBlocks.ROCK_STEEL_ORE.getKey()).add(ERTerrainBlocks.SINKING_STAR_ORE.getKey());
        tag(BlockTags.CROPS).add(ERHarvestBlocks.STAR_PATTERN_YAM.getKey());
        for (var crop : ERHarvestBlocks.gardenCrops()) {
            tag(BlockTags.CROPS).add(crop.getKey());
        }
        tag(BlockTags.IRON_ORES)
                .add(ERTerrainBlocks.RAW_ROCK_IRON_ORE.getKey());

        var dirt = tag(BlockTags.DIRT)
                .add(ERTerrainBlocks.EDEN_DIRT.getKey())
                .add(ERTerrainBlocks.EDEN_PODZOL.getKey())
                .add(ERTerrainBlocks.EDEN_MYCELIUM.getKey())
                .add(ERTerrainBlocks.THIN_CLOUD_SOIL.getKey())
                .add(ERTerrainBlocks.WET_SWAMP_SOIL.getKey())
                .add(ERTerrainBlocks.RIVER_MUD.getKey())
                .add(ERTerrainBlocks.CRACKED_SOIL.getKey())
                .add(ERTerrainBlocks.PARCHED_SOIL.getKey());
        var vegetationSupport = tag(BlockTags.SUPPORTS_VEGETATION)
                .add(ERTerrainBlocks.EDEN_DIRT.getKey())
                .add(ERTerrainBlocks.EDEN_PODZOL.getKey())
                .add(ERTerrainBlocks.EDEN_MYCELIUM.getKey())
                .add(ERTerrainBlocks.THIN_CLOUD_SOIL.getKey())
                .add(ERTerrainBlocks.WET_SWAMP_SOIL.getKey())
                .add(ERTerrainBlocks.RIVER_MUD.getKey())
                .add(ERTerrainBlocks.CRACKED_SOIL.getKey())
                .add(ERTerrainBlocks.PARCHED_SOIL.getKey())
                .add(ERTerrainBlocks.EDEN_FARMLAND.getKey());
        dirt.add(ERTerrainBlocks.EDEN_GRASS_BLOCK.getKey())
                .add(ERTerrainBlocks.GRASS_COVERED_RAW_ROCK.getKey())
                .add(ERTerrainBlocks.GRASS_COVERED_FLOATING_ISLAND_ROCK.getKey());
        vegetationSupport.add(ERTerrainBlocks.EDEN_GRASS_BLOCK.getKey())
                .add(ERTerrainBlocks.GRASS_COVERED_RAW_ROCK.getKey())
                .add(ERTerrainBlocks.GRASS_COVERED_FLOATING_ISLAND_ROCK.getKey());
        tag(BlockTags.SUPPORTS_CROPS)
                .add(ERTerrainBlocks.EDEN_FARMLAND.getKey());
        tag(BlockTags.SAND)
                .add(EROceanBlocks.SEAWEED_SAND.getKey())
                .add(ERTerrainBlocks.ERODED.sand().getKey())
                .add(ERTerrainBlocks.COAST.sand().getKey())
                .add(ERTerrainBlocks.AMBER.sand().getKey())
                .add(ERTerrainBlocks.OASIS.sand().getKey())
                .add(ERTerrainBlocks.STAR.sand().getKey());
        tag(BlockTags.SUPPORTS_DRY_VEGETATION)
                .add(EROceanBlocks.SEAWEED_SAND.getKey())
                .add(ERTerrainBlocks.ERODED.sand().getKey())
                .add(ERTerrainBlocks.COAST.sand().getKey())
                .add(ERTerrainBlocks.AMBER.sand().getKey())
                .add(ERTerrainBlocks.OASIS.sand().getKey())
                .add(ERTerrainBlocks.STAR.sand().getKey())
                .add(ERTerrainBlocks.EDEN_DIRT.getKey());
        tag(BlockTags.UNDERWATER_BONEMEALS)
                .add(ERPlantBlocks.BUBBLE_GRASS.getKey())
                .add(ERPlantBlocks.BLUE_COURT_SEAGRASS.getKey())
                .add(ERPlantBlocks.STAR_DOT_SEAWEED.getKey())
                .add(ERPlantBlocks.CRIMSON_SKIRT_SEAWEED.getKey())
                .add(ERPlantBlocks.SILVER_THREAD_SEAWEED.getKey())
                .add(ERPlantBlocks.WATER_FERN.getKey())
                .add(ERPlantBlocks.UMBRELLA_HYGROPHILA.getKey());
        tag(BlockTags.REPLACEABLE)
                .add(ERPlantBlocks.BLUE_COURT_SEAGRASS.getKey());
        tag(BlockTags.REPLACEABLE_BY_TREES)
                .add(ERPlantBlocks.BLUE_COURT_SEAGRASS.getKey());
        tag(BlockTags.REPLACEABLE_BY_MUSHROOMS)
                .add(ERPlantBlocks.BLUE_COURT_SEAGRASS.getKey());

        var replaceable = tag(BlockTags.REPLACEABLE);
        var replaceableByTrees = tag(BlockTags.REPLACEABLE_BY_TREES);
        var replaceableByMushrooms = tag(BlockTags.REPLACEABLE_BY_MUSHROOMS);
        replaceable.add(ERPlantBlocks.FALLEN_BLOSSOM_VINE.getKey());
        replaceableByTrees.add(ERPlantBlocks.FALLEN_BLOSSOM_VINE.getKey());
        replaceableByMushrooms.add(ERPlantBlocks.FALLEN_BLOSSOM_VINE.getKey());
        for (var entry : ERMeadowBlocks.entries()) {
            replaceable.add(entry.block().getKey());
            replaceableByTrees.add(entry.block().getKey());
            replaceableByMushrooms.add(entry.block().getKey());
        }
        for (var entry : ERSucculentBlocks.entries()) {
            replaceable.add(entry.block().getKey());
            replaceableByTrees.add(entry.block().getKey());
            replaceableByMushrooms.add(entry.block().getKey());
        }
        List.of(
                        ERSkyBlocks.CLOUD_EDGE_GRASS,
                        ERSkyBlocks.SKY_WIND_GRASS,
                        ERSkyBlocks.TALL_SKY_WIND_GRASS,
                        ERSkyBlocks.CLOUD_CROWN_FLOWER,
                        ERSkyBlocks.CLOUD_FLEECE_VINE,
                        ERPlantBlocks.DUSKY_PURPLE_FOREST_FLOWER,
                        ERPlantBlocks.SPIKE_GRASS_FLOWER,
                        ERPlantBlocks.MOSSBORN_FLOWER,
                        ERPlantBlocks.BLUEBELL,
                        ERPlantBlocks.GOLDEN_STAMEN_FLOWER,
                        ERPlantBlocks.MOONWHITE_ORCHID,
                        ERPlantBlocks.WATER_FERN,
                        ERPlantBlocks.LONGLEAF_SEDGE,
                        ERPlantBlocks.GREEN_SPIKE_GRASS,
                        ERPlantBlocks.GOLDEN_SPIKE_GRASS,
                        ERPlantBlocks.PURPLE_GLOW_CATTAIL,
                        ERPlantBlocks.GRAY_SPIKE_REED,
                        ERPlantBlocks.WATER_SCALLION,
                        ERPlantBlocks.UMBRELLA_HYGROPHILA,
                        ERPlantBlocks.SMALL_PARASOL_MUSHROOM,
                        ERPlantBlocks.CRUMBLY_MUSHROOM,
                        ERPlantBlocks.BLUE_GLOW_MUSHROOM)
                .forEach(holder -> {
                    replaceable.add(holder.getKey());
                    replaceableByTrees.add(holder.getKey());
                    replaceableByMushrooms.add(holder.getKey());
                });

        var smallFlowers = tag(BlockTags.SMALL_FLOWERS);
        var flowers = tag(BlockTags.FLOWERS);
        ERMeadowBlocks.smallFlowers().forEach(holder -> {
            smallFlowers.add(holder.getKey());
            flowers.add(holder.getKey());
        });
        ERMeadowBlocks.tallFlowers().forEach(holder -> {
            flowers.add(holder.getKey());
        });
        List.of(
                        ERSkyBlocks.CLOUD_CROWN_FLOWER,
                        ERPlantBlocks.DUSKY_PURPLE_FOREST_FLOWER,
                        ERPlantBlocks.SPIKE_GRASS_FLOWER,
                        ERPlantBlocks.MOSSBORN_FLOWER,
                        ERPlantBlocks.BLUEBELL,
                        ERPlantBlocks.GOLDEN_STAMEN_FLOWER,
                        ERPlantBlocks.MOONWHITE_ORCHID)
                .forEach(holder -> {
                    smallFlowers.add(holder.getKey());
                    flowers.add(holder.getKey());
                });

        var coralBlocks = tag(BlockTags.CORAL_BLOCKS);
        var coralPlants = tag(BlockTags.CORAL_PLANTS);
        var corals = tag(BlockTags.CORALS);
        var wallCorals = tag(BlockTags.WALL_CORALS);
        for (ERCoralBlocks.CoralFamily family : ERCoralBlocks.families()) {
            coralBlocks.add(family.block().getKey());
            coralPlants.add(family.plant().getKey());
            corals.add(family.plant().getKey()).add(family.fan().getKey());
            wallCorals.add(family.wallFan().getKey());
            pickaxe.add(family.block().getKey()).add(family.deadBlock().getKey());
        }
    }
}
