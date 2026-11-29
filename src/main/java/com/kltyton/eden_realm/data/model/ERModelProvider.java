package com.kltyton.eden_realm.data.model;

import com.kltyton.eden_realm.data.model.block.ERContentModelGenerators;
import com.kltyton.eden_realm.data.model.block.ERCustomBlockModels;
import com.kltyton.eden_realm.data.model.block.ERHarvestModelGenerator;

import com.kltyton.eden_realm.ERConstants;
import com.kltyton.eden_realm.data.model.output.ERCategorizedModelOutput;
import java.util.concurrent.CompletableFuture;
import net.minecraft.data.CachedOutput;
import com.kltyton.eden_realm.common.block.tree.ERWoodSet;
import com.kltyton.eden_realm.registry.ERBlocks;
import com.kltyton.eden_realm.registry.ERItems;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.ModelProvider;
import net.minecraft.client.data.models.model.ModelLocationUtils;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.TexturedModel;
import net.minecraft.data.BlockFamily;
import net.minecraft.data.PackOutput;
import net.minecraft.world.level.block.Block;
import org.jspecify.annotations.NonNull;

public final class ERModelProvider extends ModelProvider {
    private final PackOutput output;

    public ERModelProvider(PackOutput output) {
        super(output, ERConstants.MOD_ID);
        this.output = output;
    }

    @Override
    public CompletableFuture<?> run(@NonNull CachedOutput cache) {
        return super.run(new ERCategorizedModelOutput(output, cache));
    }

    @Override
    protected void registerModels(@NonNull BlockModelGenerators blockModels, @NonNull ItemModelGenerators itemModels) {
        for (ERWoodSet wood : ERWoodSet.values()) {
            ERBlocks.WoodBlocks blocks = ERBlocks.woodBlocks(wood);
            ERItems.WoodItems items = ERItems.woodItems(wood);

            blockModels.woodProvider(blocks.log().get()).log(blocks.log().get()).wood(blocks.wood().get());
            blockModels.woodProvider(blocks.strippedLog().get()).log(blocks.strippedLog().get()).wood(blocks.strippedWood().get());
            createCubeWithItem(blockModels, blocks.leaves().get(), TexturedModel.LEAVES);
            blockModels.createDoor(blocks.door().get());
            blockModels.createShelf(blocks.shelf().get(), blocks.strippedLog().get());
            blockModels.createCrossBlockWithDefaultItem(blocks.sapling().get(), BlockModelGenerators.PlantType.NOT_TINTED);

            BlockFamily woodFamily = new BlockFamily.Builder(blocks.planks().get())
                    .strippedLog(blocks.strippedLog().get())
                    .stairs(blocks.stairs().get())
                    .slab(blocks.slab().get())
                    .fence(blocks.fence().get())
                    .fenceGate(blocks.fenceGate().get())
                    .button(blocks.button().get())
                    .pressurePlate(blocks.pressurePlate().get())
                    .trapdoor(blocks.trapdoor().get())
                    .sign(blocks.sign().get(), blocks.wallSign().get())
                    .hangingSign(blocks.hangingSign().get(), blocks.wallHangingSign().get())
                    .getFamily();
            blockModels.family(blocks.planks().get()).generateFor(woodFamily);
            blockModels.registerSimpleItemModel(blocks.planks().get(), ModelLocationUtils.getModelLocation(blocks.planks().get()));

            itemModels.generateFlatItem(items.boat().get(), ModelTemplates.FLAT_ITEM);
            itemModels.generateFlatItem(items.chestBoat().get(), ModelTemplates.FLAT_ITEM);
        }

        createCubeWithItem(blockModels, ERBlocks.HONEY_MAPLE_RED_LEAVES.get(), TexturedModel.LEAVES);
        createCubeWithItem(blockModels, ERBlocks.HONEY_MAPLE_ORANGE_LEAVES.get(), TexturedModel.LEAVES);
        Block gloomlightRoots = ERBlocks.GLOOMLIGHT_ROOTS.get();
        net.minecraft.resources.Identifier rootsModel = ModelLocationUtils.getModelLocation(gloomlightRoots);
        blockModels.modelOutput.accept(rootsModel, () -> ERCustomBlockModels.mangroveRoots("gloomlight_roots_side", "gloomlight_roots_top"));
        blockModels.blockStateOutput.accept(BlockModelGenerators.createSimpleBlock(
                gloomlightRoots, BlockModelGenerators.plainVariant(rootsModel)));
        blockModels.registerSimpleItemModel(gloomlightRoots, rootsModel);
        itemModels.generateFlatItem(ERItems.MOSS_STONE_COLOSSUS_SPAWN_EGG.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(ERItems.PLAINS_VILLAGER_SPAWN_EGG.get(), net.minecraft.world.item.Items.VILLAGER_SPAWN_EGG, ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(ERItems.HERCULES_BEETLE_SPAWN_EGG.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(ERItems.CAPYBARA_SPAWN_EGG.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(ERItems.SPIRIT_DEER_SPAWN_EGG.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(ERItems.KINGFISHER_SPAWN_EGG.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(ERItems.UNICORN_SADDLE.get(), ModelTemplates.FLAT_ITEM);
        for (var variant : com.kltyton.eden_realm.common.entity.passive.unicorn.UnicornVariant.values()) {
            itemModels.generateFlatItem(ERItems.unicornSpawnEgg(variant).get(), ModelTemplates.FLAT_ITEM);
            itemModels.generateFlatItem(ERItems.unicornSaddle(variant).get(), ModelTemplates.FLAT_ITEM);
        }

        ERContentModelGenerators.generate(blockModels);
        ERHarvestModelGenerator.generate(blockModels, itemModels);
        for (var entry : com.kltyton.eden_realm.registry.content.item.ERToolItems.entries()) {
            if (entry.tag().equals(net.minecraft.tags.ItemTags.SPEARS)) {
                itemModels.generateSpear(entry.item().get());
            } else {
                itemModels.generateFlatItem(entry.item().get(), ModelTemplates.FLAT_HANDHELD_ITEM);
            }
        }
        for (var entry : com.kltyton.eden_realm.registry.content.item.ERMaterialItems.entries()) {
            itemModels.generateFlatItem(entry.item().get(), ModelTemplates.FLAT_ITEM);
        }
        for (var entry : com.kltyton.eden_realm.registry.content.item.ERCoconutItems.entries()) {
            itemModels.generateFlatItem(entry.item().get(), ModelTemplates.FLAT_ITEM);
        }
    }

    private static void createCubeWithItem(BlockModelGenerators blockModels, Block block, TexturedModel.Provider modelProvider) {
        blockModels.createTrivialBlock(block, modelProvider);
        blockModels.registerSimpleItemModel(block, ModelLocationUtils.getModelLocation(block));
    }
}
