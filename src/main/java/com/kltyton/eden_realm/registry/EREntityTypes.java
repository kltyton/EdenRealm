package com.kltyton.eden_realm.registry;

import com.kltyton.eden_realm.ERConstants;
import com.kltyton.eden_realm.common.block.tree.ERWoodSet;
import com.kltyton.eden_realm.common.entity.boss.MossStoneColossus;
import com.kltyton.eden_realm.common.entity.fruit.ERFallingFruitEntity;
import com.kltyton.eden_realm.common.entity.projectile.ERTideSongCoconutBombEntity;
import com.kltyton.eden_realm.common.entity.passive.villager.PlainsVillager;
import com.kltyton.eden_realm.common.entity.passive.pegasus.IceCrystalPegasus;
import java.util.EnumMap;
import java.util.List;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.vehicle.boat.Boat;
import net.minecraft.world.entity.vehicle.boat.ChestBoat;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class EREntityTypes {
    private static final DeferredRegister.Entities ENTITY_TYPES = DeferredRegister.createEntities(ERConstants.MOD_ID);
    private static final EnumMap<ERWoodSet, WoodEntities> WOOD_ENTITIES = new EnumMap<>(ERWoodSet.class);

    public static final DeferredHolder<EntityType<?>, EntityType<ERFallingFruitEntity>> FALLING_FRUIT =
            ENTITY_TYPES.registerEntityType("falling_fruit", ERFallingFruitEntity::new, MobCategory.MISC,
                    builder -> builder.sized(0.98F, 0.98F).clientTrackingRange(10).updateInterval(20));

    public static final DeferredHolder<EntityType<?>, EntityType<ERTideSongCoconutBombEntity>> TIDE_SONG_COCONUT_BOMB =
            ENTITY_TYPES.registerEntityType("tide_song_coconut_bomb", ERTideSongCoconutBombEntity::new, MobCategory.MISC,
                    builder -> builder.sized(0.25F, 0.25F).clientTrackingRange(4).updateInterval(10));

    public static final DeferredHolder<EntityType<?>, EntityType<PlainsVillager>> PLAINS_VILLAGER =
            ENTITY_TYPES.registerEntityType("plains_villager", PlainsVillager::new, MobCategory.MISC,
                    builder -> builder.sized(0.6F, 1.95F).eyeHeight(1.62F).clientTrackingRange(10));

    public static final DeferredHolder<EntityType<?>, EntityType<IceCrystalPegasus>> ICE_CRYSTAL_PEGASUS =
            ENTITY_TYPES.registerEntityType("ice_crystal_pegasus", IceCrystalPegasus::new, MobCategory.CREATURE,
                    builder -> builder.sized(1.2F, 2.5F).eyeHeight(2.05F).clientTrackingRange(10).updateInterval(3));

    public static final DeferredHolder<EntityType<?>, EntityType<MossStoneColossus>> MOSS_STONE_COLOSSUS =
            ENTITY_TYPES.registerEntityType(
                    "moss_stone_colossus",
                    MossStoneColossus::new,
                    MobCategory.MONSTER,
                    builder -> builder
                            .sized(MossStoneColossus.HITBOX_WIDTH, MossStoneColossus.HITBOX_HEIGHT)
                            .clientTrackingRange(8)
                            .notInPeaceful());

    static {
        for (ERWoodSet wood : ERWoodSet.values()) {
            WOOD_ENTITIES.put(wood, registerWoodEntities(wood));
        }
    }

    private EREntityTypes() {
    }

    public static void register(IEventBus modEventBus) {
        ENTITY_TYPES.register(modEventBus);
    }

    public static void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(PLAINS_VILLAGER.get(), PlainsVillager.createAttributes().build());
        event.put(ICE_CRYSTAL_PEGASUS.get(), IceCrystalPegasus.createAttributes().build());
        event.put(MOSS_STONE_COLOSSUS.get(), MossStoneColossus.createAttributes().build());
    }

    public static DeferredHolder<EntityType<?>, EntityType<Boat>> boat(ERWoodSet wood) {
        return WOOD_ENTITIES.get(wood).boat();
    }

    public static DeferredHolder<EntityType<?>, EntityType<ChestBoat>> chestBoat(ERWoodSet wood) {
        return WOOD_ENTITIES.get(wood).chestBoat();
    }

    public static List<WoodEntities> woodEntries() {
        return List.copyOf(WOOD_ENTITIES.values());
    }

    private static WoodEntities registerWoodEntities(ERWoodSet wood) {
        DeferredHolder<EntityType<?>, EntityType<Boat>> boat = ENTITY_TYPES.registerEntityType(
                wood.boatName(),
                (type, level) -> new Boat(type, level, () -> ERItems.boatItem(wood).get()),
                MobCategory.MISC,
                builder -> builder.sized(1.375F, 0.5625F).clientTrackingRange(10));
        DeferredHolder<EntityType<?>, EntityType<ChestBoat>> chestBoat = ENTITY_TYPES.registerEntityType(
                wood.chestBoatName(),
                (type, level) -> new ChestBoat(type, level, () -> ERItems.chestBoatItem(wood).get()),
                MobCategory.MISC,
                builder -> builder.sized(1.375F, 0.5625F).clientTrackingRange(10));

        return new WoodEntities(boat, chestBoat);
    }

    public record WoodEntities(
            DeferredHolder<EntityType<?>, EntityType<Boat>> boat,
            DeferredHolder<EntityType<?>, EntityType<ChestBoat>> chestBoat) {
    }
}

