package com.kltyton.eden_realm.data.model.block;

import com.kltyton.eden_realm.ERConstants;
import com.kltyton.eden_realm.common.block.plant.ERHangingPlantBlock;
import com.kltyton.eden_realm.common.block.plant.aquatic.ERSeaweedBlock;
import com.kltyton.eden_realm.registry.content.block.ERCoralBlocks;
import com.kltyton.eden_realm.registry.content.block.ERPlantBlocks;
import com.kltyton.eden_realm.registry.content.block.ERSkyBlocks;
import com.kltyton.eden_realm.registry.content.block.ERTerrainBlocks;
import com.kltyton.eden_realm.registry.content.block.ERMeadowBlocks;
import com.kltyton.eden_realm.registry.content.block.EROceanBlocks;
import com.kltyton.eden_realm.registry.content.block.ERSucculentBlocks;
import com.kltyton.eden_realm.registry.content.block.ERMineralBlocks;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.MultiVariant;
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.client.data.models.blockstates.PropertyDispatch;
import net.minecraft.client.data.models.model.ModelLocationUtils;
import net.minecraft.client.data.models.model.ModelTemplate;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.data.models.model.TextureSlot;
import net.minecraft.client.data.models.model.TexturedModel;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

public final class ERContentModelGenerators {
    private static final ModelTemplate DIRT_PATH_TEMPLATE = new ModelTemplate(
            Optional.of(Identifier.withDefaultNamespace("block/dirt_path")),
            Optional.empty(),
            TextureSlot.PARTICLE,
            TextureSlot.BOTTOM,
            TextureSlot.TOP,
            TextureSlot.SIDE);

    private ERContentModelGenerators() {
    }

    public static void generate(BlockModelGenerators blockModels) {
        generateTerrain(blockModels);
        generateSky(blockModels);
        generatePlants(blockModels);
        generateCorals(blockModels);
        generateMeadow(blockModels);
        generateOcean(blockModels);
        generateSucculents(blockModels);
        ERMineralBlocks.entries().forEach(entry -> createCubeWithItem(blockModels, entry.block().get()));
    }

    private static void generateTerrain(BlockModelGenerators blockModels) {
        List.of(
                        ERTerrainBlocks.WEATHERED_ROCK,
                        ERTerrainBlocks.ROOTED_ROCK,
                        ERTerrainBlocks.BOUNDARY_ROCK,
                        ERTerrainBlocks.RUBBLE,
                        ERTerrainBlocks.TUNDRA_ROCK,
                        ERTerrainBlocks.SHALE,
                        ERTerrainBlocks.RAW_ROCK,
                        ERTerrainBlocks.CHISELED_RAW_ROCK_BRICKS,
                        ERTerrainBlocks.MOSSY_RAW_ROCK_BRICKS,
                        ERTerrainBlocks.RAW_ROCK_BRICKS,
                        ERTerrainBlocks.EDEN_DIRT,
                        ERTerrainBlocks.WHITE_CLIFF_ROCK,
                        ERTerrainBlocks.THIN_CLOUD_SOIL,
                        ERTerrainBlocks.FLOATING_ISLAND_ROCK,
                        ERTerrainBlocks.SKY_PLATFORM_STONE,
                        ERTerrainBlocks.ICE_CRYSTAL_ROCK,
                        ERTerrainBlocks.FROST_PATTERN_STONE,
                        ERTerrainBlocks.SEDIMENTARY_SILT,
                        ERTerrainBlocks.PEAT_BLOCK,
                        ERTerrainBlocks.WET_SWAMP_SOIL,
                        ERTerrainBlocks.RIVER_MUD,
                        ERTerrainBlocks.CRACKED_SOIL,
                        ERTerrainBlocks.PARCHED_SOIL,
                        ERTerrainBlocks.AMBER_CRYSTAL_BLOCK,
                        ERTerrainBlocks.SUN_ROCK)
                .forEach(holder -> createCubeWithItem(blockModels, holder.get()));
        generateSnowySoil(blockModels, ERTerrainBlocks.EDEN_PODZOL.get(), "eden_podzol_side", "eden_podzol_top");
        generateSnowySoil(blockModels, ERTerrainBlocks.EDEN_MYCELIUM.get(), "eden_mycelium_side", "eden_mycelium_top");

        for (var holder : List.of(ERTerrainBlocks.RAW_ROCK_COAL_ORE, ERTerrainBlocks.RAW_ROCK_IRON_ORE,
                ERTerrainBlocks.PRIMAL_RADIANCE_ORE, ERTerrainBlocks.ROCK_STEEL_ORE, ERTerrainBlocks.SINKING_STAR_ORE)) {
            Block block = holder.get();
            Identifier model = ModelLocationUtils.getModelLocation(block);
            blockModels.modelOutput.accept(model, () -> ERCustomBlockModels.emissiveOre(holder.getId().getPath()));
            blockModels.blockStateOutput.accept(MultiVariantGenerator.dispatch(block, BlockModelGenerators.plainVariant(model)));
            blockModels.registerSimpleItemModel(block, model);
        }

        List.of(ERTerrainBlocks.MOSSY_RAW_ROCK_PILLAR, ERTerrainBlocks.RAW_ROCK_PILLAR, ERTerrainBlocks.SEA_VALLEY_STONE_PILLAR,
                ERTerrainBlocks.TEMPLE_STONE_PILLAR, ERTerrainBlocks.MOSSY_TEMPLE_STONE_PILLAR,
                ERTerrainBlocks.COAST_SANDSTONE_PILLAR, ERTerrainBlocks.AMBER_SANDSTONE_PILLAR,
                ERTerrainBlocks.OASIS_SANDSTONE_PILLAR, ERTerrainBlocks.STAR_SANDSTONE_PILLAR,
                ERTerrainBlocks.ERODED_SANDSTONE_PILLAR)
                .forEach(holder -> ERConnectedPillarModelGenerator.generate(blockModels, holder.get()));

        ERGrassModelGenerator.generate(blockModels);
        generateDirtPath(blockModels);
        generateFarmland(blockModels);

        generateSandstoneSet(blockModels, "coast", ERTerrainBlocks.COAST);
        generateSandstoneSet(blockModels, "amber", ERTerrainBlocks.AMBER);
        generateSandstoneSet(blockModels, "oasis", ERTerrainBlocks.OASIS);
        generateSandstoneSet(blockModels, "star", ERTerrainBlocks.STAR);
        generateSandstoneSet(blockModels, "eroded", ERTerrainBlocks.ERODED);
        generateTopBottom(
                blockModels,
                ERTerrainBlocks.SPRING_STONE.get(),
                "spring_stone",
                "spring_stone_top",
                "spring_stone_top");
    }

    private static void generateSky(BlockModelGenerators blockModels) {
        List.of(
                        ERSkyBlocks.CLOUD_COURT_STONE,
                        ERSkyBlocks.CLOUD,
                        ERSkyBlocks.SKY_POOL_STONE,
                        ERSkyBlocks.DENSE_CLOUD,
                        ERSkyBlocks.ROSY_CLOUD,
                        ERSkyBlocks.DENSE_ROSY_CLOUD)
                .forEach(holder -> createCubeWithItem(blockModels, holder.get()));

        ERConnectedPillarModelGenerator.generate(blockModels, ERSkyBlocks.CLOUD_COURT_STONE_PILLAR.get());

        List.of(
                        ERSkyBlocks.CLOUD_EDGE_GRASS,
                        ERSkyBlocks.SKY_WIND_GRASS,
                        ERSkyBlocks.CLOUD_CROWN_FLOWER)
                .forEach(holder -> blockModels.createCrossBlockWithDefaultItem(
                        holder.get(), BlockModelGenerators.PlantType.NOT_TINTED));
        generateTreeVine(blockModels, ERSkyBlocks.CLOUD_FLEECE_VINE.get(), "cloud_fleece_vine");
        generateTallSkyWindGrass(blockModels);
    }

    private static void generateTallSkyWindGrass(BlockModelGenerators blockModels) {
        Block tallBlock = ERSkyBlocks.TALL_SKY_WIND_GRASS.get();
        Identifier bottomModel = ModelTemplates.CROSS.create(
                ModelLocationUtils.getModelLocation(tallBlock, "_bottom"),
                TextureMapping.cross(material("tall_sky_wind_grass_bottom")),
                blockModels.modelOutput);
        Identifier topModel = ModelTemplates.CROSS.create(
                ModelLocationUtils.getModelLocation(tallBlock, "_top"),
                TextureMapping.cross(material("tall_sky_wind_grass_top")),
                blockModels.modelOutput);
        blockModels.createDoubleBlock(
                tallBlock,
                BlockModelGenerators.plainVariant(topModel),
                BlockModelGenerators.plainVariant(bottomModel));
    }

    private static void generateDirtPath(BlockModelGenerators blockModels) {
        Block block = ERTerrainBlocks.EDEN_DIRT_PATH.get();
        TextureMapping textures = new TextureMapping()
                .put(TextureSlot.PARTICLE, material("eden_dirt"))
                .put(TextureSlot.BOTTOM, material("eden_dirt"))
                .put(TextureSlot.TOP, material("eden_dirt_path_top"))
                .put(TextureSlot.SIDE, material("eden_dirt_path_side"));
        Identifier model = DIRT_PATH_TEMPLATE.create(block, textures, blockModels.modelOutput);
        blockModels.blockStateOutput.accept(MultiVariantGenerator.dispatch(
                block, BlockModelGenerators.createRotatedVariants(BlockModelGenerators.plainModel(model))));
        blockModels.registerSimpleItemModel(block, model);
    }

    private static void generateFarmland(BlockModelGenerators blockModels) {
        Block block = ERTerrainBlocks.EDEN_FARMLAND.get();
        TextureMapping dryTextures = new TextureMapping()
                .put(TextureSlot.DIRT, material("eden_dirt"))
                .put(TextureSlot.TOP, material("eden_farmland"));
        TextureMapping moistTextures = new TextureMapping()
                .put(TextureSlot.DIRT, material("eden_dirt"))
                .put(TextureSlot.TOP, material("eden_farmland_moist"));
        MultiVariant dry = BlockModelGenerators.plainVariant(
                ModelTemplates.FARMLAND.create(block, dryTextures, blockModels.modelOutput));
        MultiVariant moist = BlockModelGenerators.plainVariant(ModelTemplates.FARMLAND.create(
                ModelLocationUtils.getModelLocation(block, "_moist"), moistTextures, blockModels.modelOutput));
        blockModels.blockStateOutput.accept(MultiVariantGenerator.dispatch(block)
                .with(BlockModelGenerators.createEmptyOrFullDispatch(
                        BlockStateProperties.MOISTURE, 7, moist, dry)));
        blockModels.registerSimpleItemModel(block, ModelLocationUtils.getModelLocation(block));
    }

    private static void generateSandstoneSet(
            BlockModelGenerators blockModels,
            String prefix,
            ERTerrainBlocks.SandstoneSet set) {
        createCubeWithItem(blockModels, set.sand().get());
        generateTopBottom(
                blockModels,
                set.sandstone().get(),
                prefix + "_sandstone",
                "smooth_" + prefix + "_sandstone",
                prefix + "_sandstone_bottom");
        createCubeWithItem(blockModels, set.smoothSandstone().get());
        String endTexture = "smooth_" + prefix + "_sandstone";
        generateTopBottom(
                blockModels,
                set.cutSandstone().get(),
                "cut_" + prefix + "_sandstone",
                endTexture,
                endTexture);
        generateTopBottom(
                blockModels,
                set.chiseledSandstone().get(),
                "chiseled_" + prefix + "_sandstone",
                endTexture,
                endTexture);
    }

    private static void generateSnowySoil(
            BlockModelGenerators blockModels, Block block, String sideTexture, String topTexture) {
        TextureMapping normalTextures = new TextureMapping()
                .put(TextureSlot.PARTICLE, material("eden_dirt"))
                .put(TextureSlot.BOTTOM, material("eden_dirt"))
                .put(TextureSlot.TOP, material(topTexture))
                .put(TextureSlot.SIDE, material(sideTexture));
        Identifier normalModel = ModelTemplates.CUBE_BOTTOM_TOP.create(block, normalTextures, blockModels.modelOutput);
        TextureMapping snowyTextures = new TextureMapping()
                .put(TextureSlot.PARTICLE, material("eden_dirt"))
                .put(TextureSlot.BOTTOM, material("eden_dirt"))
                .put(TextureSlot.TOP, material("eden_grass_block_snow_top"))
                .put(TextureSlot.SIDE, material("eden_grass_block_snow"));
        Identifier snowyModel = ModelTemplates.CUBE_BOTTOM_TOP.createWithSuffix(
                block, "_snow", snowyTextures, blockModels.modelOutput);
        blockModels.createGrassLikeBlock(
                block,
                BlockModelGenerators.plainVariant(normalModel),
                BlockModelGenerators.plainVariant(snowyModel));
        blockModels.registerSimpleItemModel(block, normalModel);
    }

    private static void generateTopBottom(
            BlockModelGenerators blockModels,
            Block block,
            String sideTexture,
            String topTexture,
            String bottomTexture) {
        TextureMapping textures = new TextureMapping()
                .put(TextureSlot.PARTICLE, material(sideTexture))
                .put(TextureSlot.SIDE, material(sideTexture))
                .put(TextureSlot.TOP, material(topTexture))
                .put(TextureSlot.BOTTOM, material(bottomTexture));
        Identifier model = ModelTemplates.CUBE_BOTTOM_TOP.create(block, textures, blockModels.modelOutput);
        blockModels.blockStateOutput.accept(BlockModelGenerators.createSimpleBlock(
                block, BlockModelGenerators.plainVariant(model)));
        blockModels.registerSimpleItemModel(block, model);
    }

    private static void generatePlants(BlockModelGenerators blockModels) {
        generateTreeVine(blockModels, ERPlantBlocks.ANCIENT_SPIRIT_VINE.get(), "ancient_spirit_vine");
        generateTreeVine(blockModels, ERPlantBlocks.MISTWOOD_VINE.get(), "mistwood_vine");
        generateTreeVine(blockModels, ERPlantBlocks.FALLEN_BLOSSOM_VINE.get(), "fallen_blossom_vine");
        List.of(
                        ERPlantBlocks.FROST_CRYSTAL_GRASS,
                        ERPlantBlocks.FROST_DOWN_FLOWER,
                        ERPlantBlocks.DUSKY_PURPLE_FOREST_FLOWER,
                        ERPlantBlocks.SPIKE_GRASS_FLOWER,
                        ERPlantBlocks.MOSSBORN_FLOWER,
                        ERPlantBlocks.BLUEBELL,
                        ERPlantBlocks.GOLDEN_STAMEN_FLOWER,
                        ERPlantBlocks.MOONWHITE_ORCHID,
                        ERPlantBlocks.LONGLEAF_SEDGE,
                        ERPlantBlocks.GREEN_SPIKE_GRASS,
                        ERPlantBlocks.DROUGHT_RESISTANT_SHORT_GRASS,
                        ERPlantBlocks.THORN_BRANCH_BUSH,
                        ERPlantBlocks.SANDLAND_SHORT_GRASS)
                .forEach(holder -> blockModels.createCrossBlockWithDefaultItem(
                        holder.get(), BlockModelGenerators.PlantType.NOT_TINTED));

        generateDuckweed(blockModels);
        blockModels.createTrivialBlock(ERPlantBlocks.BUBBLE_GRASS.get(), TexturedModel.SEAGRASS);
        blockModels.registerSimpleFlatItemModel(ERPlantBlocks.BUBBLE_GRASS.get());
        blockModels.createTrivialBlock(ERPlantBlocks.WATER_FERN.get(), TexturedModel.SEAGRASS);
        blockModels.registerSimpleFlatItemModel(ERPlantBlocks.WATER_FERN.get());
        generateSeaweed(blockModels, ERPlantBlocks.STAR_DOT_SEAWEED.get(), "star_dot_seaweed", true);
        generateSeaweed(blockModels, ERPlantBlocks.CRIMSON_SKIRT_SEAWEED.get(), "crimson_skirt_seaweed", false);
        generateSeaweed(blockModels, ERPlantBlocks.BLUE_COURT_SEAGRASS.get(), "blue_court_seagrass", false);
        generateSeaweed(blockModels, ERPlantBlocks.SILVER_THREAD_SEAWEED.get(), "silver_thread_seaweed", false);
        blockModels.createTrivialBlock(ERPlantBlocks.ROTTING_WOOD_FUNGUS_MAT.get(), TexturedModel.CARPET);
        blockModels.registerSimpleItemModel(
                ERPlantBlocks.ROTTING_WOOD_FUNGUS_MAT.get(),
                ModelLocationUtils.getModelLocation(ERPlantBlocks.ROTTING_WOOD_FUNGUS_MAT.get()));
        ERPlantModelGenerator.generate(blockModels);
    }

    private static void generateSeaweed(
            BlockModelGenerators models, ERSeaweedBlock block, String id, boolean emissive) {
        var dispatch = PropertyDispatch.initial(ERSeaweedBlock.SEGMENT);
        for (ERSeaweedBlock.Segment segment : ERSeaweedBlock.Segment.values()) {
            String suffix = "_" + segment.getSerializedName();
            String texName = id + suffix;
            Identifier modelId = ModelLocationUtils.getModelLocation(block, suffix);
            if (emissive) {
                models.modelOutput.accept(modelId, () -> ERCustomBlockModels.emissiveSeagrass(texName, texName + "_glow"));
            } else {
                ModelTemplates.SEAGRASS.create(
                        modelId,
                        new TextureMapping().put(TextureSlot.TEXTURE, material(texName)),
                        models.modelOutput);
            }
            dispatch = dispatch.select(segment, BlockModelGenerators.plainVariant(modelId));
        }
        models.blockStateOutput.accept(MultiVariantGenerator.dispatch(block).with(dispatch));
        models.registerSimpleFlatItemModel(block.asItem());
    }

    private static void generateTreeVine(BlockModelGenerators models, ERHangingPlantBlock block, String texture) {
        Identifier body = ModelTemplates.CROSS.create(block, TextureMapping.cross(material(texture)), models.modelOutput);
        Identifier tip = ModelTemplates.CROSS.create(ModelLocationUtils.getModelLocation(block, "_tip"),
                TextureMapping.cross(material(texture + "_tip")), models.modelOutput);
        models.blockStateOutput.accept(MultiVariantGenerator.dispatch(block).with(
                PropertyDispatch.initial(ERHangingPlantBlock.TIP)
                        .select(false, BlockModelGenerators.plainVariant(body))
                        .select(true, BlockModelGenerators.plainVariant(tip))));
        generatePlantItem(models, block, texture + "_tip");
    }

    private static void generatePlantItem(BlockModelGenerators models, Block block, String texture) {
        Identifier itemModel = ModelTemplates.FLAT_ITEM.create(ModelLocationUtils.getModelLocation(block.asItem()),
                TextureMapping.layer0(material(texture)), models.modelOutput);
        models.registerSimpleItemModel(block, itemModel);
    }

    private static void generateMeadow(BlockModelGenerators models) {
        for (var entry : ERMeadowBlocks.entries()) {
            Block block = entry.block().get();
            if (block instanceof net.minecraft.world.level.block.DoublePlantBlock) {
                Identifier bottom = ModelTemplates.CROSS.create(ModelLocationUtils.getModelLocation(block, "_bottom"),
                        TextureMapping.cross(material(entry.id() + "_bottom")), models.modelOutput);
                Identifier top = ModelTemplates.CROSS.create(ModelLocationUtils.getModelLocation(block, "_top"),
                        TextureMapping.cross(material(entry.id() + "_top")), models.modelOutput);
                models.createDoubleBlock(block, BlockModelGenerators.plainVariant(top), BlockModelGenerators.plainVariant(bottom));
                generatePlantItem(models, block, entry.id() + "_top");
            } else {
                models.createCrossBlockWithDefaultItem(block, BlockModelGenerators.PlantType.NOT_TINTED);
            }
        }
    }

    private static void generateSucculents(BlockModelGenerators models) {
        for (var entry : ERSucculentBlocks.entries()) {
            Block block = entry.block().get();
            Identifier model = ModelLocationUtils.getModelLocation(block);
            models.modelOutput.accept(model, () -> {
                var json = new com.google.gson.JsonObject();
                json.addProperty("parent", ERConstants.id("block/plant/succulent/succulent").toString());
                var textures = new com.google.gson.JsonObject();
                textures.addProperty("plant", ERConstants.id("block/plant/succulent/" + entry.id()).toString());
                json.add("textures", textures);
                return json;
            });
            models.blockStateOutput.accept(BlockModelGenerators.createSimpleBlock(block, BlockModelGenerators.plainVariant(model)));
            generatePlantItem(models, block, entry.id());
        }
    }

    private static void generateOcean(BlockModelGenerators models) {
        EROceanBlocks.stones().forEach(holder -> createCubeWithItem(models, holder.get()));
        Block sand = EROceanBlocks.SEAWEED_SAND.get();
        Identifier model = ModelLocationUtils.getModelLocation(sand);
        models.modelOutput.accept(model, ERCustomBlockModels::seaweedSand);
        models.blockStateOutput.accept(BlockModelGenerators.createSimpleBlock(sand, BlockModelGenerators.plainVariant(model)));
        models.registerSimpleItemModel(sand, model);
    }

    private static void generateDuckweed(BlockModelGenerators blockModels) {
        Block duckweed = ERPlantBlocks.DUCKWEED.get();
        Identifier model = ModelLocationUtils.getModelLocation(duckweed);
        blockModels.modelOutput.accept(model, ERCustomBlockModels::duckweed);
        blockModels.blockStateOutput.accept(BlockModelGenerators.createSimpleBlock(
                duckweed, BlockModelGenerators.plainVariant(model)));
        blockModels.registerSimpleFlatItemModel(duckweed);
    }

    private static void generateCorals(BlockModelGenerators blockModels) {
        for (ERCoralBlocks.CoralFamily family : ERCoralBlocks.families()) {
            blockModels.createCoral(
                    family.plant().get(),
                    family.deadPlant().get(),
                    family.block().get(),
                    family.deadBlock().get(),
                    family.fan().get(),
                    family.deadFan().get(),
                    family.wallFan().get(),
                    family.deadWallFan().get());
        }
    }

    private static void createCubeWithItem(BlockModelGenerators blockModels, Block block) {
        blockModels.createTrivialBlock(block, TexturedModel.CUBE);
        blockModels.registerSimpleItemModel(block, ModelLocationUtils.getModelLocation(block));
    }

    static Material material(String texture) {
        return new Material(ERConstants.id("block/" + texture));
    }

}
