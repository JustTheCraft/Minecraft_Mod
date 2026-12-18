package com.justthecraft.hexcore.registry;

import java.util.function.Supplier;

import com.justthecraft.hexcore.HexcoreMod;
import com.justthecraft.hexcore.farming.HexcoreFarmingBlockEntity;
import com.justthecraft.hexcore.storage.HexcoreStorageBlockEntity;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITY_TYPES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, HexcoreMod.MOD_ID);

    public static final Supplier<BlockEntityType<HexcoreFarmingBlockEntity>> HEXCORE_FARMING =
            BLOCK_ENTITY_TYPES.register(
                    "hexcore_farming",
                    () -> new BlockEntityType<>(
                            HexcoreFarmingBlockEntity::new,
                            false,
                            ModBlocks.HEXCORE_FARMING.get()
                    )
            );

    public static final Supplier<BlockEntityType<HexcoreStorageBlockEntity>> HEXCORE_STORAGE =
            BLOCK_ENTITY_TYPES.register(
                    "hexcore_storage",
                    () -> new BlockEntityType<>(
                            HexcoreStorageBlockEntity::new,
                            false,
                            ModBlocks.HEXCORE_STORAGE.get()
                    )
            );

    private ModBlockEntities() {}

    public static void register(IEventBus modEventBus) {
        BLOCK_ENTITY_TYPES.register(modEventBus);
    }
}
