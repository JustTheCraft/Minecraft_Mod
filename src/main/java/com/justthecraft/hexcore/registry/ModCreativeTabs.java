package com.justthecraft.hexcore.registry;

import com.justthecraft.hexcore.HexcoreMod;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, HexcoreMod.MOD_ID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> HEXCORE_TAB =
            CREATIVE_MODE_TABS.register("hexcore", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.hexcore"))
                    .withTabsBefore(CreativeModeTabs.SPAWN_EGGS)
                    .icon(() -> ModItems.HEXCORE_FARMING.get().getDefaultInstance())
                    .displayItems((parameters, output) -> {
                        output.accept(ModItems.HEXCORE_FARMING.get());
                        output.accept(ModItems.HEXCORE_STORAGE.get());
                    })
                    .build());

    private ModCreativeTabs() {}

    public static void register(IEventBus modEventBus) {
        CREATIVE_MODE_TABS.register(modEventBus);
    }
}
