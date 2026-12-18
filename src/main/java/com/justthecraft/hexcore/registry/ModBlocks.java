package com.justthecraft.hexcore.registry;

import com.justthecraft.hexcore.HexcoreMod;
import com.justthecraft.hexcore.farming.HexcoreFarmingBlock;
import com.justthecraft.hexcore.storage.HexcoreStorageBlock;

import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(HexcoreMod.MOD_ID);

    public static final DeferredBlock<HexcoreFarmingBlock> HEXCORE_FARMING = BLOCKS.registerBlock(
            "hexcore_farming",
            HexcoreFarmingBlock::new,
            props -> props
                    .mapColor(MapColor.COLOR_PURPLE)
                    .strength(3.0f, 6.0f)
                    .sound(SoundType.AMETHYST)
                    .lightLevel(state -> 7)
                    .noOcclusion()
    );

    public static final DeferredBlock<HexcoreStorageBlock> HEXCORE_STORAGE = BLOCKS.registerBlock(
            "hexcore_storage",
            HexcoreStorageBlock::new,
            props -> props
                    .mapColor(MapColor.COLOR_BLUE)
                    .strength(3.0f, 6.0f)
                    .sound(SoundType.AMETHYST)
                    .lightLevel(state -> 7)
                    .noOcclusion()
    );

    private ModBlocks() {}

    public static void register(IEventBus modEventBus) {
        BLOCKS.register(modEventBus);
    }
}
