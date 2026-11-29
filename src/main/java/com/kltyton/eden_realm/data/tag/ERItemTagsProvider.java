package com.kltyton.eden_realm.data.tag;

import com.kltyton.eden_realm.ERConstants;
import com.kltyton.eden_realm.common.block.tree.ERWoodSet;
import com.kltyton.eden_realm.registry.ERItems;
import com.kltyton.eden_realm.registry.content.block.ERPlantBlocks;
import com.kltyton.eden_realm.registry.content.block.ERHarvestBlocks;
import com.kltyton.eden_realm.registry.content.block.ERSkyBlocks;
import com.kltyton.eden_realm.registry.content.block.ERTerrainBlocks;
import com.kltyton.eden_realm.registry.content.block.ERMeadowBlocks;
import com.kltyton.eden_realm.registry.content.block.ERMineralBlocks;
import com.kltyton.eden_realm.registry.content.item.ERMaterialItems;
import com.kltyton.eden_realm.registry.content.item.ERToolItems;
import com.kltyton.eden_realm.registry.tag.ERTags;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.TagsProvider;
import net.minecraft.tags.BlockItemTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.common.data.ItemTagsProvider;
import net.neoforged.neoforge.common.Tags;
import org.jspecify.annotations.NonNull;

public final class ERItemTagsProvider extends ItemTagsProvider {
    public ERItemTagsProvider(
            PackOutput output,
            CompletableFuture<HolderLookup.Provider> lookupProvider,
            CompletableFuture<TagsProvider.TagLookup<Block>> blockTags) {
        super(output, lookupProvider, ERConstants.MOD_ID);
    }

    @Override
    protected void addTags(HolderLookup.@NonNull Provider registries) {
        var mountEquipment = tag(ERTags.Items.MOUNT_EQUIPMENT).add(ERItems.UNICORN_SADDLE.getKey());
        for (var variant : com.kltyton.eden_realm.common.entity.passive.unicorn.UnicornVariant.values()) {
            mountEquipment.add(ERItems.unicornSaddle(variant).getKey());
        }
        tag(ItemTags.LEAVES).add(ERItems.HONEY_MAPLE_RED_LEAVES.getKey());
        tag(ERTags.Items.EDEN_REALM_LEAVES).add(ERItems.HONEY_MAPLE_RED_LEAVES.getKey());
        tag(ItemTags.LEAVES).add(ERItems.HONEY_MAPLE_ORANGE_LEAVES.getKey());
        tag(ERTags.Items.EDEN_REALM_LEAVES).add(ERItems.HONEY_MAPLE_ORANGE_LEAVES.getKey());
        tag(ERToolItems.PRIMAL_RADIANCE_REPAIR).add(ERMaterialItems.PRIMAL_RADIANCE_INGOT.getKey());
        tag(ERToolItems.ROCK_STEEL_REPAIR).add(ERMaterialItems.ROCK_STEEL_INGOT.getKey());
        tag(ERToolItems.SINKING_STAR_REPAIR).add(ERMaterialItems.SINKING_STAR_INGOT.getKey());
        tag(Tags.Items.INGOTS).add(ERMaterialItems.PRIMAL_RADIANCE_INGOT.getKey())
                .add(ERMaterialItems.ROCK_STEEL_INGOT.getKey()).add(ERMaterialItems.SINKING_STAR_INGOT.getKey());
        tag(Tags.Items.RAW_MATERIALS).add(ERMaterialItems.RAW_PRIMAL_RADIANCE.getKey())
                .add(ERMaterialItems.RAW_ROCK_STEEL.getKey()).add(ERMaterialItems.RAW_SINKING_STAR.getKey());
        ERMineralBlocks.entries().forEach(entry -> tag(Tags.Items.STORAGE_BLOCKS).add(ERItems.contentItem(entry.id()).getKey()));
        for (var tool : com.kltyton.eden_realm.registry.content.item.ERToolItems.entries()) {
            tag(tool.tag()).add(tool.item().getKey());
        }
        tag(Tags.Items.SEEDS).add(ERItems.DEWSPIKE_GRAIN_SEEDS.getKey())
                .add(ERItems.MOON_CLOVER_SEEDS.getKey()).add(ERItems.CRYSTAL_DEW_FRUIT_SEEDS.getKey())
                .add(ERItems.VINE_BEAN_SEEDS.getKey());
        for (var harvest : ERItems.harvestEntries()) {
            if (!harvest.getId().getPath().endsWith("_seeds")) {
                tag(Tags.Items.CROPS).add(harvest.getKey());
            }
        }
        for (var leaves : ERHarvestBlocks.floweringLeaves()) {
            var item = ERItems.contentItem(leaves.getId().getPath());
            tag(ItemTags.LEAVES).add(item.getKey());
            tag(ERTags.Items.EDEN_REALM_LEAVES).add(item.getKey());
        }
        for (ERWoodSet wood : ERWoodSet.values()) {
            ERItems.WoodItems items = ERItems.woodItems(wood);

            tag(ERTags.Items.EDEN_REALM_LOGS)
                    .add(items.log().getKey())
                    .add(items.wood().getKey())
                    .add(items.strippedLog().getKey())
                    .add(items.strippedWood().getKey());
            tag(ERTags.Items.EDEN_REALM_PLANKS)
                    .add(items.planks().getKey());
            tag(ERTags.Items.EDEN_REALM_SHELVES)
                    .add(items.shelf().getKey());
            tag(ERTags.Items.EDEN_REALM_LEAVES)
                    .add(items.leaves().getKey());
            tag(ERTags.Items.EDEN_REALM_SAPLINGS)
                    .add(items.sapling().getKey());
            tag(ERTags.Items.EDEN_REALM_BOATS)
                    .add(items.boat().getKey());
            tag(ERTags.Items.EDEN_REALM_CHEST_BOATS)
                    .add(items.chestBoat().getKey());

            tag(ItemTags.LOGS)
                    .add(items.log().getKey())
                    .add(items.wood().getKey())
                    .add(items.strippedLog().getKey())
                    .add(items.strippedWood().getKey());
            tag(ItemTags.LOGS_THAT_BURN)
                    .add(items.log().getKey())
                    .add(items.wood().getKey())
                    .add(items.strippedLog().getKey())
                    .add(items.strippedWood().getKey());
            tag(ItemTags.PLANKS)
                    .add(items.planks().getKey());
            tag(ItemTags.WOODEN_STAIRS)
                    .add(items.stairs().getKey());
            tag(ItemTags.WOODEN_SLABS)
                    .add(items.slab().getKey());
            tag(ItemTags.WOODEN_FENCES)
                    .add(items.fence().getKey());
            tag(ItemTags.FENCE_GATES)
                    .add(items.fenceGate().getKey());
            tag(ItemTags.WOODEN_BUTTONS)
                    .add(items.button().getKey());
            tag(ItemTags.WOODEN_PRESSURE_PLATES)
                    .add(items.pressurePlate().getKey());
            tag(ItemTags.WOODEN_SHELVES)
                    .add(items.shelf().getKey());
            tag(ItemTags.LEAVES)
                    .add(items.leaves().getKey());
            tag(ItemTags.SAPLINGS)
                    .add(items.sapling().getKey());
            tag(ItemTags.WOODEN_DOORS)
                    .add(items.door().getKey());
            tag(ItemTags.WOODEN_TRAPDOORS)
                    .add(items.trapdoor().getKey());
            tag(ItemTags.SIGNS)
                    .add(items.sign().getKey());
            tag(ItemTags.HANGING_SIGNS)
                    .add(items.hangingSign().getKey());
            tag(ItemTags.BOATS)
                    .add(items.boat().getKey());
            tag(ItemTags.CHEST_BOATS)
                    .add(items.chestBoat().getKey());
        }

        var dirt = tag(ItemTags.DIRT)
                .add(ERItems.contentItem("eden_dirt").getKey())
                .add(ERItems.contentItem("eden_podzol").getKey())
                .add(ERItems.contentItem("eden_mycelium").getKey())
                .add(ERItems.contentItem("thin_cloud_soil").getKey())
                .add(ERItems.contentItem("wet_swamp_soil").getKey())
                .add(ERItems.contentItem("river_mud").getKey())
                .add(ERItems.contentItem("cracked_soil").getKey())
                .add(ERItems.contentItem("parched_soil").getKey());
        dirt.add(ERItems.contentItem("eden_grass_block").getKey())
                .add(ERItems.contentItem("grass_covered_raw_rock").getKey())
                .add(ERItems.contentItem("grass_covered_floating_island_rock").getKey());
        tag(ItemTags.SAND)
                .add(ERItems.contentItem("eroded_sand").getKey())
                .add(ERItems.contentItem("seaweed_sand").getKey())
                .add(ERItems.contentItem("coast_sand").getKey())
                .add(ERItems.contentItem("amber_sand").getKey())
                .add(ERItems.contentItem("oasis_sand").getKey())
                .add(ERItems.contentItem("star_sand").getKey());
        tag(ItemTags.TURTLE_FOOD)
                .add(ERItems.contentItem("bubble_grass").getKey())
                .add(ERItems.contentItem("blue_court_seagrass").getKey())
                .add(ERItems.contentItem("water_fern").getKey());

        var smallFlowers = tag(BlockItemTags.SMALL_FLOWERS.item());
        var flowers = tag(BlockItemTags.FLOWERS.item());
        ERMeadowBlocks.smallFlowers().forEach(holder -> {
            var key = ERItems.contentItem(holder.getId().getPath()).getKey();
            smallFlowers.add(key);
            flowers.add(key);
        });
        ERMeadowBlocks.tallFlowers().forEach(holder -> {
            var key = ERItems.contentItem(holder.getId().getPath()).getKey();
            flowers.add(key);
        });
        for (String id : List.of(
                ERSkyBlocks.CLOUD_CROWN_FLOWER.getKey().identifier().getPath(),
                ERPlantBlocks.DUSKY_PURPLE_FOREST_FLOWER.getKey().identifier().getPath(),
                ERPlantBlocks.SPIKE_GRASS_FLOWER.getKey().identifier().getPath(),
                ERPlantBlocks.MOSSBORN_FLOWER.getKey().identifier().getPath(),
                ERPlantBlocks.BLUEBELL.getKey().identifier().getPath(),
                ERPlantBlocks.GOLDEN_STAMEN_FLOWER.getKey().identifier().getPath(),
                ERPlantBlocks.MOONWHITE_ORCHID.getKey().identifier().getPath())) {
            smallFlowers.add(ERItems.contentItem(id).getKey());
            flowers.add(ERItems.contentItem(id).getKey());
        }
    }
}
