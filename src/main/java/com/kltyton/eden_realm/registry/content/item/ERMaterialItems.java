package com.kltyton.eden_realm.registry.content.item;

import com.kltyton.eden_realm.ERConstants;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ERMaterialItems {
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ERConstants.MOD_ID);
    private static final List<Entry> ENTRIES = new ArrayList<>();

    public static final DeferredItem<Item> RAW_PRIMAL_RADIANCE = material("raw_primal_radiance", "Raw Primal Radiance", "原辉粗矿");
    public static final DeferredItem<Item> PRIMAL_RADIANCE_INGOT = material("primal_radiance_ingot", "Primal Radiance Ingot", "原辉锭");
    public static final DeferredItem<Item> RAW_ROCK_STEEL = material("raw_rock_steel", "Raw Rock Steel", "岩钢粗矿");
    public static final DeferredItem<Item> ROCK_STEEL_INGOT = material("rock_steel_ingot", "Rock Steel Ingot", "岩钢锭");
    public static final DeferredItem<Item> RAW_SINKING_STAR = material("raw_sinking_star", "Raw Sinking Star", "沉星粗矿");
    public static final DeferredItem<Item> SINKING_STAR_INGOT = material("sinking_star_ingot", "Sinking Star Ingot", "沉星锭");

    private ERMaterialItems() { }

    public static void register(IEventBus bus) { ITEMS.register(bus); }
    public static List<Entry> entries() { return List.copyOf(ENTRIES); }

    private static DeferredItem<Item> material(String id, String english, String chinese) {
        DeferredItem<Item> item = ITEMS.registerSimpleItem(id);
        ENTRIES.add(new Entry(item, english, chinese));
        return item;
    }

    public record Entry(DeferredItem<Item> item, String english, String chinese) { }
}
