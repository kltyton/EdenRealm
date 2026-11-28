package com.kltyton.eden_realm.registry.content.block;

import java.util.List;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;

public final class ERMineralBlocks {
    private static final ERBlockCatalog CATALOG = new ERBlockCatalog();

    public static final DeferredBlock<Block> PRIMAL_RADIANCE_BLOCK = mineral("primal_radiance_block", "Primal Radiance Block", "原辉块", Blocks.IRON_BLOCK);
    public static final DeferredBlock<Block> RAW_PRIMAL_RADIANCE_BLOCK = mineral("raw_primal_radiance_block", "Raw Primal Radiance Block", "原辉粗块", Blocks.RAW_IRON_BLOCK);
    public static final DeferredBlock<Block> ROCK_STEEL_BLOCK = mineral("rock_steel_block", "Rock Steel Block", "岩钢块", Blocks.IRON_BLOCK);
    public static final DeferredBlock<Block> RAW_ROCK_STEEL_BLOCK = mineral("raw_rock_steel_block", "Raw Rock Steel Block", "岩钢粗块", Blocks.RAW_IRON_BLOCK);
    public static final DeferredBlock<Block> SINKING_STAR_BLOCK = mineral("sinking_star_block", "Sinking Star Block", "沉星块", Blocks.IRON_BLOCK);
    public static final DeferredBlock<Block> RAW_SINKING_STAR_BLOCK = mineral("raw_sinking_star_block", "Raw Sinking Star Block", "沉星粗块", Blocks.RAW_IRON_BLOCK);

    private ERMineralBlocks() { }
    public static void register(IEventBus bus) { CATALOG.register(bus); }
    public static List<ERBlockEntry> entries() { return CATALOG.entries(); }

    private static DeferredBlock<Block> mineral(String id, String english, String chinese, Block source) {
        return CATALOG.register(id, english, chinese, Block::new,
                () -> BlockBehaviour.Properties.ofFullCopy(source));
    }
}
