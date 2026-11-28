package com.kltyton.eden_realm.registry.content.block;

import com.kltyton.eden_realm.ERConstants;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Shared deferred registration and catalog plumbing for one block content domain. */
public final class ERBlockCatalog {
    private final DeferredRegister.Blocks registry = DeferredRegister.createBlocks(ERConstants.MOD_ID);
    private final List<ERBlockEntry> entries = new ArrayList<>();

    public void register(IEventBus modEventBus) {
        registry.register(modEventBus);
    }

    public List<ERBlockEntry> entries() {
        return List.copyOf(entries);
    }

    public List<Block> blocks() {
        return entries.stream().map(entry -> (Block) entry.block().get()).toList();
    }

    public <T extends Block> DeferredBlock<T> register(
            String id,
            String englishName,
            String chineseName,
            Function<BlockBehaviour.Properties, ? extends T> factory,
            Supplier<BlockBehaviour.Properties> properties) {
        return register(id, englishName, chineseName, factory, properties, true);
    }

    public <T extends Block> DeferredBlock<T> register(
            String id,
            String englishName,
            String chineseName,
            Function<BlockBehaviour.Properties, ? extends T> factory,
            Supplier<BlockBehaviour.Properties> properties,
            boolean hasItem) {
        DeferredBlock<T> block = registry.registerBlock(id, factory, properties);
        entries.add(new ERBlockEntry(id, englishName, chineseName, block, hasItem));
        return block;
    }
}
