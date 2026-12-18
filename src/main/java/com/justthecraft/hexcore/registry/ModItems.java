package com.justthecraft.hexcore.registry;

import com.justthecraft.hexcore.HexcoreMod;
import com.justthecraft.hexcore.item.HexcoreFarmingItem;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(HexcoreMod.MOD_ID);

    public static final DeferredItem<HexcoreFarmingItem> HEXCORE_FARMING = ITEMS.registerItem(
            "hexcore_farming",
            props -> new HexcoreFarmingItem(ModBlocks.HEXCORE_FARMING.get(), props)
    );

    public static final DeferredItem<BlockItem> HEXCORE_STORAGE = ITEMS.registerSimpleBlockItem(
            "hexcore_storage",
            ModBlocks.HEXCORE_STORAGE
    );

    private ModItems() {}

    public static void register(IEventBus modEventBus) {
        ITEMS.register(modEventBus);
    }
}
