package com.kltyton.eden_realm.registry.content.item;

import com.kltyton.eden_realm.ERConstants;
import com.kltyton.eden_realm.common.item.fruit.ERTideSongCoconutBombItem;
import java.util.List;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ERCoconutItems {
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ERConstants.MOD_ID);

    public static final DeferredItem<Item> TIDE_SONG_COCONUT_SHELL = ITEMS.registerSimpleItem("tide_song_coconut_shell");
    public static final DeferredItem<Item> HALF_TIDE_SONG_COCONUT = ITEMS.registerItem(
            "tide_song_coconut_half",
            Item::new,
            properties -> properties.craftRemainder(TIDE_SONG_COCONUT_SHELL.get()));
    public static final DeferredItem<Item> TIDE_SONG_COCONUT_FLESH = ITEMS.registerSimpleItem("tide_song_coconut_flesh");
    public static final DeferredItem<Item> TIDE_SONG_COCONUT_BOMB = ITEMS.registerItem(
            "tide_song_coconut_bomb", ERTideSongCoconutBombItem::new);

    private static final List<Entry> ENTRIES = List.of(
            new Entry(HALF_TIDE_SONG_COCONUT, "Half Tide Song Coconut", "半个潮歌椰"),
            new Entry(TIDE_SONG_COCONUT_FLESH, "Tide Song Coconut Flesh", "潮歌椰肉"),
            new Entry(TIDE_SONG_COCONUT_SHELL, "Tide Song Coconut Shell", "潮歌椰壳"),
            new Entry(TIDE_SONG_COCONUT_BOMB, "Tide Song Coconut Bomb", "潮歌椰炸弹"));

    private ERCoconutItems() {
    }

    public static void register(IEventBus modEventBus) {
        ITEMS.register(modEventBus);
    }

    public static List<Entry> entries() {
        return ENTRIES;
    }

    public record Entry(DeferredItem<Item> item, String english, String chinese) {
    }
}
