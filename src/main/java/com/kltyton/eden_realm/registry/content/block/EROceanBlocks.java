package com.kltyton.eden_realm.registry.content.block;

import java.util.List;
import net.minecraft.util.ColorRGBA;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ColoredFallingBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;

public final class EROceanBlocks {
    private static final ERBlockCatalog CATALOG = new ERBlockCatalog();

    public static final DeferredBlock<Block> STAR_PATTERN_SEA_ROCK = stone(
            "star_pattern_sea_rock", "Star-Pattern Sea Rock", "星纹海岩");
    public static final DeferredBlock<Block> SHALLOW_REEF_ROCK = stone(
            "shallow_reef_rock", "Shallow Reef Rock", "浅海礁石");
    public static final DeferredBlock<Block> ABYSSAL_BLACK_ROCK = stone(
            "abyssal_black_rock", "Abyssal Black Rock", "海渊黑岩");
    public static final DeferredBlock<Block> SEA_VALLEY_STONE = stone(
            "sea_valley_stone", "Sea Valley Stone", "海谷石");
    public static final DeferredBlock<Block> SEA_VALLEY_STONE_BRICKS = stone(
            "sea_valley_stone_bricks", "Sea Valley Stone Bricks", "海谷石砖");
    public static final DeferredBlock<Block> SEA_VALLEY_REEF_ROCK = stone(
            "sea_valley_reef_rock", "Sea Valley Reef Rock", "海谷礁石");
    public static final DeferredBlock<Block> CHISELED_SEA_VALLEY_STONE_BRICKS = stone(
            "chiseled_sea_valley_stone_bricks", "Chiseled Sea Valley Stone Bricks", "雕纹海谷石砖");
    public static final DeferredBlock<Block> REEF_ROCK = stone(
            "reef_rock", "Reef Rock", "礁石");
    public static final DeferredBlock<ColoredFallingBlock> SEAWEED_SAND = sand();

    private EROceanBlocks() { }

    public static void register(IEventBus bus) {
        CATALOG.register(bus);
    }

    public static List<ERBlockEntry> entries() {
        return CATALOG.entries();
    }

    public static List<DeferredBlock<Block>> stones() {
        return List.of(STAR_PATTERN_SEA_ROCK, SHALLOW_REEF_ROCK, ABYSSAL_BLACK_ROCK,
                SEA_VALLEY_STONE, SEA_VALLEY_STONE_BRICKS, SEA_VALLEY_REEF_ROCK,
                CHISELED_SEA_VALLEY_STONE_BRICKS, REEF_ROCK);
    }

    private static DeferredBlock<Block> stone(String id, String english, String chinese) {
        return CATALOG.register(id, english, chinese, Block::new,
                () -> BlockBehaviour.Properties.ofFullCopy(Blocks.STONE));
    }

    private static DeferredBlock<ColoredFallingBlock> sand() {
        return CATALOG.register("seaweed_sand", "Seaweed Sand", "海藻沙",
                properties -> new ColoredFallingBlock(new ColorRGBA(0xFFE3D19A), properties),
                () -> BlockBehaviour.Properties.ofFullCopy(Blocks.SAND));
    }
}
