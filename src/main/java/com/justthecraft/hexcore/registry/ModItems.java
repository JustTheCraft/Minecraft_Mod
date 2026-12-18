package com.justthecraft.hexcore.registry;

import com.justthecraft.hexcore.HexcoreMod;
import com.justthecraft.hexcore.item.HexcoreFarmingItem;
import com.justthecraft.hexcore.item.HexcoreStorageItem;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(HexcoreMod.MOD_ID);

    public static final DeferredItem<HexcoreFarmingItem> HEXCORE_FARMING = ITEMS.registerItem(
            "hexcore_farming",
            props -> new HexcoreFarmingItem(ModBlocks.HEXCORE_FARMING.get(), props)
    );

    public static final DeferredItem<HexcoreStorageItem> HEXCORE_STORAGE = ITEMS.registerItem(
            "hexcore_storage",
            props -> new HexcoreStorageItem(ModBlocks.HEXCORE_STORAGE.get(), props)
    );

    private ModItems() {}

    public static void register(IEventBus modEventBus) {
        ITEMS.register(modEventBus);
    }
}
