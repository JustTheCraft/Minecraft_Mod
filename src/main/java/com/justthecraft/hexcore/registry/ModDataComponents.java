package com.justthecraft.hexcore.registry;

import com.justthecraft.hexcore.HexcoreMod;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModDataComponents {
    public static final DeferredRegister.DataComponents DATA_COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, HexcoreMod.MOD_ID);

    /** Item id of the seed/crop this Farming Hexcore is attuned to. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Identifier>> ATTUNED_CROP =
            DATA_COMPONENTS.registerComponentType(
                    "attuned_crop",
                    builder -> builder.persistent(Identifier.CODEC).networkSynchronized(Identifier.STREAM_CODEC)
            );

    /** Inventory block position bound to a Storage Hexcore for remote transfer. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<BlockPos>> BOUND_INVENTORY =
            DATA_COMPONENTS.registerComponentType(
                    "bound_inventory",
                    builder -> builder.persistent(BlockPos.CODEC).networkSynchronized(BlockPos.STREAM_CODEC)
            );

    private ModDataComponents() {}

    public static void register(IEventBus modEventBus) {
        DATA_COMPONENTS.register(modEventBus);
    }
}
