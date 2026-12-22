package com.mochiv2.item;

import com.mochiv2.MochiMod;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Rarity;

public final class MochiItems {
    private MochiItems() {}

    // Từ 1.21.2, Item.Settings bắt buộc có registryKey trước khi tạo Item
    public static final RegistryKey<Item> AWAKENED_DOUGH_FRUIT_KEY =
            RegistryKey.of(RegistryKeys.ITEM, MochiMod.id("awakened_dough_fruit"));

    public static final Item AWAKENED_DOUGH_FRUIT = Registry.register(
            Registries.ITEM,
            AWAKENED_DOUGH_FRUIT_KEY,
            new AwakenedDoughFruitItem(new Item.Settings()
                    .registryKey(AWAKENED_DOUGH_FRUIT_KEY)
                    .maxCount(1)
                    .rarity(Rarity.EPIC)));

    public static void register() {
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.FOOD_AND_DRINK)
                .register(entries -> entries.add(AWAKENED_DOUGH_FRUIT));
    }
}
