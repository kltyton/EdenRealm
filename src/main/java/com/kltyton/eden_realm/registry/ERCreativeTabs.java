package com.kltyton.eden_realm.registry;

import com.kltyton.eden_realm.ERConstants;
import com.kltyton.eden_realm.common.block.tree.ERWoodSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ERCreativeTabs {
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ERConstants.MOD_ID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> EDEN_REALM = TABS.register(
            "eden_realm",
            id -> new CreativeModeTab.Builder(CreativeModeTab.Row.TOP, 0)
                    .title(Component.translatable("itemGroup.eden_realm.eden_realm"))
                    .icon(() -> new ItemStack(ERItems.woodItems(ERWoodSet.ICE_CRYSTAL_PINE).sapling().get()))
                    .displayItems((parameters, output) -> {
                        for (ERWoodSet wood : ERWoodSet.values()) {
                            ERItems.WoodItems items = ERItems.woodItems(wood);
                            output.accept(items.log().get());
                            output.accept(items.wood().get());
                            output.accept(items.strippedLog().get());
                            output.accept(items.strippedWood().get());
                            output.accept(items.planks().get());
                            output.accept(items.stairs().get());
                            output.accept(items.slab().get());
                            output.accept(items.fence().get());
                            output.accept(items.fenceGate().get());
                            output.accept(items.button().get());
                            output.accept(items.pressurePlate().get());
                            output.accept(items.shelf().get());
                            output.accept(items.leaves().get());
                            if (wood == ERWoodSet.HONEY_MAPLE) {
                                output.accept(ERItems.HONEY_MAPLE_ORANGE_LEAVES.get());
                                output.accept(ERItems.HONEY_MAPLE_RED_LEAVES.get());
                            }
                            if (wood == ERWoodSet.GLOOMLIGHT) {
                                output.accept(ERItems.GLOOMLIGHT_ROOTS.get());
                            }
                            output.accept(items.sapling().get());
                            output.accept(items.door().get());
                            output.accept(items.trapdoor().get());
                            output.accept(items.sign().get());
                            output.accept(items.hangingSign().get());
                            output.accept(items.boat().get());
                            output.accept(items.chestBoat().get());
                        }
                        ERItems.contentEntries().forEach(item -> output.accept(item.get()));
                        ERItems.harvestEntries().forEach(item -> output.accept(item.get()));
                        com.kltyton.eden_realm.registry.content.item.ERCoconutItems.entries().forEach(entry -> output.accept(entry.item().get()));
                        com.kltyton.eden_realm.registry.content.item.ERToolItems.entries().forEach(entry -> output.accept(entry.item().get()));
                        com.kltyton.eden_realm.registry.content.item.ERMaterialItems.entries().forEach(entry -> output.accept(entry.item().get()));
                        output.accept(ERItems.DEWSPIKE_GRAIN_SEEDS.get());
                        output.accept(ERItems.MOSS_STONE_COLOSSUS_SPAWN_EGG.get());
                        output.accept(ERItems.PLAINS_VILLAGER_SPAWN_EGG.get());
                        output.accept(ERItems.HERCULES_BEETLE_SPAWN_EGG.get());
                        output.accept(ERItems.CAPYBARA_SPAWN_EGG.get());
                        output.accept(ERItems.SPIRIT_DEER_SPAWN_EGG.get());
                        output.accept(ERItems.KINGFISHER_SPAWN_EGG.get());
                        for (var variant : com.kltyton.eden_realm.common.entity.passive.unicorn.UnicornVariant.values()) {
                            output.accept(ERItems.unicornSpawnEgg(variant).get());
                        }
                        output.accept(ERItems.UNICORN_SADDLE.get());
                        for (var variant : com.kltyton.eden_realm.common.entity.passive.unicorn.UnicornVariant.values()) {
                            output.accept(ERItems.unicornSaddle(variant).get());
                        }
                    })
                    .build());

    private ERCreativeTabs() {
    }

    public static void register(IEventBus modEventBus) {
        TABS.register(modEventBus);
    }
}

