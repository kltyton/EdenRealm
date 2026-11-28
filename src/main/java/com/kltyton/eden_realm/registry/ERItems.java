package com.kltyton.eden_realm.registry;

import com.kltyton.eden_realm.ERConstants;
import com.kltyton.eden_realm.common.block.tree.ERWoodSet;
import com.kltyton.eden_realm.common.item.vehicle.ERBoatItem;
import com.kltyton.eden_realm.registry.content.block.ERBlockEntry;
import com.kltyton.eden_realm.registry.content.block.ERCoralBlocks;
import com.kltyton.eden_realm.registry.content.block.ERHarvestBlocks;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.core.component.DataComponents;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.core.Direction;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DoubleHighBlockItem;
import net.minecraft.world.item.HangingSignItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.PlaceOnWaterBlockItem;
import net.minecraft.world.item.SignItem;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.StandingAndWallBlockItem;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ERItems {
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ERConstants.MOD_ID);
    private static final EnumMap<ERWoodSet, WoodItems> WOOD_ITEMS = new EnumMap<>(ERWoodSet.class);
    private static final Map<String, DeferredItem<BlockItem>> CONTENT_ITEMS = new LinkedHashMap<>();
    private static final Map<String, DeferredItem<Item>> HARVEST_ITEMS = new LinkedHashMap<>();
    public static final DeferredItem<BlockItem> HONEY_MAPLE_ORANGE_LEAVES =
            registerBlockItem("honey_maple_leaves_orange", ERBlocks.HONEY_MAPLE_ORANGE_LEAVES);
    public static final DeferredItem<BlockItem> HONEY_MAPLE_RED_LEAVES =
            registerBlockItem("honey_maple_leaves_red", ERBlocks.HONEY_MAPLE_RED_LEAVES);
    public static final DeferredItem<Item> TIDE_SONG_COCONUT = fruit("tide_song_coconut", ERHarvestBlocks.TIDE_SONG_COCONUT_GROUND);
    public static final DeferredItem<Item> SACRED_LIGHT_FRUIT = fruit("sacred_light_fruit", ERHarvestBlocks.SACRED_LIGHT_FRUIT_GROUND);
    public static final DeferredItem<Item> CLOUD_CROWN_FRUIT = fruit("cloud_crown_fruit", ERHarvestBlocks.CLOUD_CROWN_FRUIT_GROUND);
    public static final DeferredItem<Item> TWILIGHT_POMEGRANATE = fruit("twilight_pomegranate", ERHarvestBlocks.TWILIGHT_POMEGRANATE_GROUND);
    public static final DeferredItem<Item> DEWSPIKE_GRAIN = harvest("dewspike_grain");
    public static final DeferredItem<Item> STAR_PATTERN_YAM = fruit("star_pattern_yam", ERHarvestBlocks.STAR_PATTERN_YAM);
    public static final DeferredItem<Item> MOON_CLOVER = harvest("moon_clover");
    public static final DeferredItem<Item> CRYSTAL_DEW_FRUIT = harvest("crystal_dew_fruit");
    public static final DeferredItem<Item> VINE_BEAN = harvest("vine_bean");
    public static final DeferredItem<Item> MOON_CLOVER_SEEDS = seeds("moon_clover_seeds", ERHarvestBlocks.MOON_CLOVER);
    public static final DeferredItem<Item> CRYSTAL_DEW_FRUIT_SEEDS = seeds("crystal_dew_fruit_seeds", ERHarvestBlocks.CRYSTAL_DEW_FRUIT);
    public static final DeferredItem<Item> VINE_BEAN_SEEDS = seeds("vine_bean_seeds", ERHarvestBlocks.VINE_BEAN);
    public static final DeferredItem<BlockItem> DEWSPIKE_GRAIN_SEEDS = ITEMS.registerItem(
            "dewspike_grain_seeds", properties -> new DoubleHighBlockItem(ERHarvestBlocks.DEWSPIKE_GRAIN.get(), properties));

    public static final DeferredItem<SpawnEggItem> MOSS_STONE_COLOSSUS_SPAWN_EGG = ITEMS.registerItem(
            "moss_stone_colossus_spawn_egg",
            SpawnEggItem::new,
            properties -> properties.spawnEgg(EREntityTypes.MOSS_STONE_COLOSSUS.get()));

    public static final DeferredItem<SpawnEggItem> PLAINS_VILLAGER_SPAWN_EGG = ITEMS.registerItem(
            "plains_villager_spawn_egg", SpawnEggItem::new,
            properties -> properties.spawnEgg(EREntityTypes.PLAINS_VILLAGER.get()));

    public static final DeferredItem<SpawnEggItem> ICE_CRYSTAL_PEGASUS_SPAWN_EGG = ITEMS.registerItem(
            "ice_crystal_pegasus_spawn_egg", SpawnEggItem::new,
            properties -> properties.spawnEgg(EREntityTypes.ICE_CRYSTAL_PEGASUS.get()));

    public static final DeferredItem<Item> DOUBLE_SADDLE = ITEMS.registerItem("double_saddle", Item::new,
            properties -> properties.stacksTo(1).component(DataComponents.EQUIPPABLE,
                    Equippable.builder(EquipmentSlot.SADDLE).setEquipSound(SoundEvents.HORSE_SADDLE)
                            .setAllowedEntities(EREntityTypes.ICE_CRYSTAL_PEGASUS.get()).setEquipOnInteract(true)
                            .setCanBeSheared(true).setShearingSound(SoundEvents.SADDLE_UNEQUIP).build()));

    static {
        for (ERWoodSet wood : ERWoodSet.values()) {
            WOOD_ITEMS.put(wood, registerWoodItems(wood));
        }
        for (ERBlockEntry entry : ERBlocks.contentEntries()) {
            if (entry.hasItem()) {
                CONTENT_ITEMS.put(entry.id(), registerContentBlockItem(entry));
            }
        }
    }

    private ERItems() {
    }

    public static void register(IEventBus modEventBus) {
        ITEMS.register(modEventBus);
        com.kltyton.eden_realm.registry.content.item.ERCoconutItems.register(modEventBus);
        com.kltyton.eden_realm.registry.content.item.ERToolItems.register(modEventBus);
        com.kltyton.eden_realm.registry.content.item.ERMaterialItems.register(modEventBus);
    }

    public static WoodItems woodItems(ERWoodSet wood) {
        return WOOD_ITEMS.get(wood);
    }

    public static DeferredItem<ERBoatItem> boatItem(ERWoodSet wood) {
        return WOOD_ITEMS.get(wood).boat();
    }

    public static DeferredItem<ERBoatItem> chestBoatItem(ERWoodSet wood) {
        return WOOD_ITEMS.get(wood).chestBoat();
    }

    public static List<WoodItems> woodEntries() {
        return List.copyOf(WOOD_ITEMS.values());
    }

    public static DeferredItem<BlockItem> contentItem(String id) {
        DeferredItem<BlockItem> item = CONTENT_ITEMS.get(id);
        if (item == null) {
            throw new IllegalArgumentException("Unknown Eden Realm content item: " + id);
        }
        return item;
    }

    public static List<DeferredItem<BlockItem>> contentEntries() {
        return List.copyOf(CONTENT_ITEMS.values());
    }

    public static List<DeferredItem<Item>> harvestEntries() {
        return List.copyOf(HARVEST_ITEMS.values());
    }

    public static DeferredItem<Item> harvestItem(String id) {
        return java.util.Objects.requireNonNull(HARVEST_ITEMS.get(id), id);
    }

    private static DeferredItem<Item> harvest(String id) {
        DeferredItem<Item> item = ITEMS.registerSimpleItem(id);
        HARVEST_ITEMS.put(id, item);
        return item;
    }

    private static DeferredItem<Item> fruit(String id, Supplier<? extends Block> block) {
        DeferredItem<Item> item = ITEMS.registerItem(id, properties -> new BlockItem(block.get(), properties));
        HARVEST_ITEMS.put(id, item);
        return item;
    }

    private static DeferredItem<Item> seeds(String id, Supplier<? extends Block> block) {
        DeferredItem<Item> item = ITEMS.registerItem(id, properties -> new DoubleHighBlockItem(block.get(), properties));
        HARVEST_ITEMS.put(id, item);
        return item;
    }

    private static WoodItems registerWoodItems(ERWoodSet wood) {
        ERBlocks.WoodBlocks blocks = ERBlocks.woodBlocks(wood);
        DeferredItem<BlockItem> log = registerBlockItem(wood.logName(), blocks.log());
        DeferredItem<BlockItem> woodItem = registerBlockItem(wood.woodName(), blocks.wood());
        DeferredItem<BlockItem> strippedLog = registerBlockItem(wood.strippedLogName(), blocks.strippedLog());
        DeferredItem<BlockItem> strippedWood = registerBlockItem(wood.strippedWoodName(), blocks.strippedWood());
        DeferredItem<BlockItem> planks = registerBlockItem(wood.planksName(), blocks.planks());
        DeferredItem<BlockItem> stairs = registerBlockItem(wood.stairsName(), blocks.stairs());
        DeferredItem<BlockItem> slab = registerBlockItem(wood.slabName(), blocks.slab());
        DeferredItem<BlockItem> fence = registerBlockItem(wood.fenceName(), blocks.fence());
        DeferredItem<BlockItem> fenceGate = registerBlockItem(wood.fenceGateName(), blocks.fenceGate());
        DeferredItem<BlockItem> button = registerBlockItem(wood.buttonName(), blocks.button());
        DeferredItem<BlockItem> pressurePlate = registerBlockItem(wood.pressurePlateName(), blocks.pressurePlate());
        DeferredItem<BlockItem> shelf = ITEMS.registerItem(
                wood.shelfName(),
                properties -> new BlockItem(blocks.shelf().get(), properties.component(DataComponents.CONTAINER, ItemContainerContents.EMPTY)));
        DeferredItem<BlockItem> leaves = registerBlockItem(wood.leavesName(), blocks.leaves());
        DeferredItem<BlockItem> sapling = registerBlockItem(wood.saplingName(), blocks.sapling());
        DeferredItem<BlockItem> door = registerBlockItem(wood.doorName(), blocks.door());
        DeferredItem<BlockItem> trapdoor = registerBlockItem(wood.trapdoorName(), blocks.trapdoor());
        DeferredItem<SignItem> sign = ITEMS.registerItem(
                wood.signName(),
                properties -> new SignItem(blocks.sign().get(), blocks.wallSign().get(), properties.stacksTo(16).useBlockDescriptionPrefix()));
        DeferredItem<HangingSignItem> hangingSign = ITEMS.registerItem(
                wood.hangingSignName(),
                properties -> new HangingSignItem(blocks.hangingSign().get(), blocks.wallHangingSign().get(), properties.stacksTo(16).useBlockDescriptionPrefix()));
        DeferredItem<ERBoatItem> boat = ITEMS.registerItem(
                wood.boatName(),
                properties -> new ERBoatItem(() -> EREntityTypes.boat(wood).get(), properties.stacksTo(1)));
        DeferredItem<ERBoatItem> chestBoat = ITEMS.registerItem(
                wood.chestBoatName(),
                properties -> new ERBoatItem(() -> EREntityTypes.chestBoat(wood).get(), properties.stacksTo(1)));

        return new WoodItems(log, woodItem, strippedLog, strippedWood, planks, stairs, slab, fence, fenceGate, button, pressurePlate, shelf, leaves, sapling, door, trapdoor, sign, hangingSign, boat, chestBoat);
    }

    private static DeferredItem<BlockItem> registerBlockItem(String name, Supplier<? extends Block> block) {
        return ITEMS.registerSimpleBlockItem(name, block);
    }

    private static DeferredItem<BlockItem> registerContentBlockItem(ERBlockEntry entry) {
        if (entry.id().equals("duckweed")) {
            return registerCustomBlockItem(
                    entry.id(), properties -> new PlaceOnWaterBlockItem(entry.block().get(), properties));
        }

        for (ERCoralBlocks.CoralSpecies species : ERCoralBlocks.CoralSpecies.values()) {
            ERCoralBlocks.CoralFamily family = ERCoralBlocks.family(species);
            if (entry.id().equals(species.id() + "_coral_fan")) {
                return registerStandingAndWallBlockItem(entry.id(), family.fan(), family.wallFan());
            }
            if (entry.id().equals("dead_" + species.id() + "_coral_fan")) {
                return registerStandingAndWallBlockItem(entry.id(), family.deadFan(), family.deadWallFan());
            }
        }

        return registerCustomBlockItem(entry.id(), properties -> {
            Block block = entry.block().get();
            return block instanceof DoublePlantBlock
                    ? new DoubleHighBlockItem(block, properties)
                    : new BlockItem(block, properties);
        });
    }

    private static DeferredItem<BlockItem> registerCustomBlockItem(
            String name, Function<Item.Properties, BlockItem> factory) {
        return ITEMS.registerItem(name, factory, properties -> properties.useBlockDescriptionPrefix());
    }

    private static DeferredItem<BlockItem> registerStandingAndWallBlockItem(
            String name, Supplier<? extends Block> floorBlock, Supplier<? extends Block> wallBlock) {
        return registerCustomBlockItem(
                name,
                properties -> new StandingAndWallBlockItem(
                        floorBlock.get(), wallBlock.get(), Direction.DOWN, properties));
    }

    public record WoodItems(
            DeferredItem<BlockItem> log,
            DeferredItem<BlockItem> wood,
            DeferredItem<BlockItem> strippedLog,
            DeferredItem<BlockItem> strippedWood,
            DeferredItem<BlockItem> planks,
            DeferredItem<BlockItem> stairs,
            DeferredItem<BlockItem> slab,
            DeferredItem<BlockItem> fence,
            DeferredItem<BlockItem> fenceGate,
            DeferredItem<BlockItem> button,
            DeferredItem<BlockItem> pressurePlate,
            DeferredItem<BlockItem> shelf,
            DeferredItem<BlockItem> leaves,
            DeferredItem<BlockItem> sapling,
            DeferredItem<BlockItem> door,
            DeferredItem<BlockItem> trapdoor,
            DeferredItem<SignItem> sign,
            DeferredItem<HangingSignItem> hangingSign,
            DeferredItem<ERBoatItem> boat,
            DeferredItem<ERBoatItem> chestBoat) {
    }
}
