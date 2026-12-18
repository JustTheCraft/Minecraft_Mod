package com.justthecraft.hexcore.farming;

import com.justthecraft.hexcore.registry.ModBlockEntities;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Stub Farming Hexcore block entity. Will hold placer UUID, attunement, sealed inventory, and worker binding.
 */
public class HexcoreFarmingBlockEntity extends BlockEntity {
    public HexcoreFarmingBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.HEXCORE_FARMING.get(), pos, state);
    }
}
