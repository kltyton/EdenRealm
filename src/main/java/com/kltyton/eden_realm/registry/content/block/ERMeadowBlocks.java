package com.kltyton.eden_realm.registry.content.block;

import com.kltyton.eden_realm.common.block.plant.ERShapedBushBlock;
import com.kltyton.eden_realm.common.block.plant.ERShapedDoublePlantBlock;
import java.util.List;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;

public final class ERMeadowBlocks {
    private static final ERBlockCatalog CATALOG = new ERBlockCatalog();

    public static final DeferredBlock<ERShapedBushBlock> SCARLET_CLOUD_MALLOW = flower(
            "scarlet_cloud_mallow", "Scarlet Cloud Mallow", "朱霞锦葵", 11, 16);
    public static final DeferredBlock<ERShapedBushBlock> SWALLOWTAIL_ORCHID = flower(
            "swallowtail_orchid", "Swallowtail Orchid", "燕尾蕊兰", 14, 16);
    public static final DeferredBlock<ERShapedBushBlock> AMBER_LANTERN_FLOWER = flower(
            "amber_lantern_flower", "Amber Lantern Flower", "琥珀灯笼草", 14, 16);
    public static final DeferredBlock<ERShapedBushBlock> PURPLE_SPIKE_FLOWER = flower(
            "purple_spike_flower", "Purple Spike Flower", "紫穗花", 14, 16);
    public static final DeferredBlock<ERShapedBushBlock> SCARLET_AMARANTH = flower(
            "scarlet_amaranth", "Scarlet Amaranth", "绯穗苋", 15, 16);
    public static final DeferredBlock<ERShapedBushBlock> BLUE_POM_FLOWER = flower(
            "blue_pom_flower", "Blue Pom Flower", "蓝绒球花", 15, 14);
    public static final DeferredBlock<ERShapedBushBlock> COCKSCOMB = flower(
            "cockscomb", "Cockscomb", "鸡冠花", 14, 15);
    public static final DeferredBlock<ERShapedBushBlock> PINK_CLOUD_FLOWER = flower(
            "pink_cloud_flower", "Pink Cloud Flower", "粉霞花", 14, 15);
    public static final DeferredBlock<ERShapedBushBlock> PALE_PINK_CLOUD_FLOWER = flower(
            "pale_pink_cloud_flower", "Pale Pink Cloud Flower", "淡粉霞花", 14, 15);
    public static final DeferredBlock<ERShapedBushBlock> PURPLE_CLOUD_FLOWER = flower(
            "purple_cloud_flower", "Purple Cloud Flower", "紫霞花", 14, 15);
    public static final DeferredBlock<ERShapedBushBlock> PALE_PURPLE_CLOUD_FLOWER = flower(
            "pale_purple_cloud_flower", "Pale Purple Cloud Flower", "淡紫霞花", 14, 15);
    public static final DeferredBlock<ERShapedBushBlock> KNOTTED_GRASS = grass(
            "knotted_grass", "Knotted Grass", "盘结草", 12, 16);
    public static final DeferredBlock<ERShapedBushBlock> GOLDEN_AWN_GRASS = grass(
            "golden_awn_grass", "Golden Awn Grass", "芒金草", 15, 15);
    public static final DeferredBlock<ERShapedBushBlock> BUD_MOSS = grass(
            "bud_moss", "Bud Moss", "芽苔", 14, 11);

    public static final DeferredBlock<ERShapedDoublePlantBlock> TALL_PINK_CLOUD_FLOWER = tall(
            "tall_pink_cloud_flower", "Tall Pink Cloud Flower", "高粉霞花", 9);
    public static final DeferredBlock<ERShapedDoublePlantBlock> TALL_PALE_PINK_CLOUD_FLOWER = tall(
            "tall_pale_pink_cloud_flower", "Tall Pale Pink Cloud Flower", "高淡粉霞花", 9);
    public static final DeferredBlock<ERShapedDoublePlantBlock> TALL_PURPLE_CLOUD_FLOWER = tall(
            "tall_purple_cloud_flower", "Tall Purple Cloud Flower", "高紫霞花", 9);
    public static final DeferredBlock<ERShapedDoublePlantBlock> TALL_PALE_PURPLE_CLOUD_FLOWER = tall(
            "tall_pale_purple_cloud_flower", "Tall Pale Purple Cloud Flower", "高淡紫霞花", 9);
    public static final DeferredBlock<ERShapedDoublePlantBlock> TALL_KNOTTED_GRASS = tall(
            "tall_knotted_grass", "Tall Knotted Grass", "高盘结草", 12);

    private ERMeadowBlocks() { }

    public static void register(IEventBus bus) {
        CATALOG.register(bus);
    }

    public static List<ERBlockEntry> entries() {
        return CATALOG.entries();
    }

    public static List<DeferredBlock<ERShapedBushBlock>> smallFlowers() {
        return List.of(SCARLET_CLOUD_MALLOW, SWALLOWTAIL_ORCHID, AMBER_LANTERN_FLOWER,
                PURPLE_SPIKE_FLOWER, SCARLET_AMARANTH, BLUE_POM_FLOWER, COCKSCOMB,
                PINK_CLOUD_FLOWER, PALE_PINK_CLOUD_FLOWER, PURPLE_CLOUD_FLOWER, PALE_PURPLE_CLOUD_FLOWER);
    }

    public static List<DeferredBlock<ERShapedDoublePlantBlock>> tallFlowers() {
        return List.of(TALL_PINK_CLOUD_FLOWER, TALL_PALE_PINK_CLOUD_FLOWER, TALL_PURPLE_CLOUD_FLOWER, TALL_PALE_PURPLE_CLOUD_FLOWER);
    }

    public static List<DeferredBlock<ERShapedBushBlock>> grasses() {
        return List.of(KNOTTED_GRASS, GOLDEN_AWN_GRASS, BUD_MOSS);
    }

    private static DeferredBlock<ERShapedBushBlock> flower(
            String id, String english, String chinese, double width, double height) {
        return single(id, english, chinese, width, height, Blocks.DANDELION);
    }

    private static DeferredBlock<ERShapedBushBlock> grass(
            String id, String english, String chinese, double width, double height) {
        return single(id, english, chinese, width, height, Blocks.SHORT_GRASS);
    }

    private static DeferredBlock<ERShapedBushBlock> single(
            String id, String english, String chinese, double width, double height, Block source) {
        return CATALOG.register(id, english, chinese,
                properties -> new ERShapedBushBlock(width, height, properties),
                () -> BlockBehaviour.Properties.ofFullCopy(source));
    }

    private static DeferredBlock<ERShapedDoublePlantBlock> tall(
            String id, String english, String chinese, double upperHeight) {
        return CATALOG.register(id, english, chinese,
                properties -> new ERShapedDoublePlantBlock(14, 16, 14, upperHeight, properties),
                () -> BlockBehaviour.Properties.ofFullCopy(Blocks.PEONY));
    }
}
