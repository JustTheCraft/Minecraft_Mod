package com.justthecraft.hexcore.storage;

import com.justthecraft.hexcore.registry.ModBlockEntities;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Stub Storage Hexcore block entity. Will pull from same-owner Farming inventories into the block below.
 */
public class HexcoreStorageBlockEntity extends BlockEntity {
    public HexcoreStorageBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.HEXCORE_STORAGE.get(), pos, state);
    }
}
