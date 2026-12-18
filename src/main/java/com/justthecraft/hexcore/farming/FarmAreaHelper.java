package com.justthecraft.hexcore.farming;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import com.justthecraft.hexcore.entity.BoundWorkerEntity;
import com.justthecraft.hexcore.registry.ModSounds;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class FarmAreaHelper {
    public static final int RADIUS = 4; // 9x9 centered

    private FarmAreaHelper() {}

    public static boolean isWaterSourceBelow(ServerLevel level, BlockPos hexcorePos) {
        return level.getFluidState(hexcorePos.below()).is(Fluids.WATER) && level.getFluidState(hexcorePos.below()).isSource();
    }

    public static Iterable<BlockPos> areaSoilPositions(BlockPos center) {
        List<BlockPos> list = new ArrayList<>(81);
        BlockPos origin = center.below();
        for (int dx = -RADIUS; dx <= RADIUS; dx++) {
            for (int dz = -RADIUS; dz <= RADIUS; dz++) {
                list.add(origin.offset(dx, 0, dz));
            }
        }
        return list;
    }

    public static boolean canTill(BlockState state) {
        // Dirt / grass / path — includes trampled farmland (becomes dirt)
        return state.is(Blocks.DIRT) || state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.DIRT_PATH)
                || state.is(Blocks.COARSE_DIRT) || state.is(Blocks.ROOTED_DIRT);
    }

    /** Till a single soil block. Returns true if changed. */
    public static boolean tillOne(ServerLevel level, BlockPos soilPos) {
        BlockState state = level.getBlockState(soilPos);
        if (!canTill(state)) {
            return false;
        }
        level.setBlock(soilPos, Blocks.FARMLAND.defaultBlockState().setValue(FarmlandBlock.MOISTURE, 7), 3);
        level.sendParticles(
                ParticleTypes.HAPPY_VILLAGER,
                soilPos.getX() + 0.5,
                soilPos.getY() + 1.05,
                soilPos.getZ() + 0.5,
                2,
                0.15,
                0.04,
                0.15,
                0.0
        );
        level.playSound(null, soilPos, ModSounds.TILL.get(), SoundSource.BLOCKS, 0.3f, 1.05f);
        return true;
    }

    /**
     * Build one full work pass: for each plot, till-then-plant (or harvest) before moving on.
     * No artificial sortie cap — complete the whole 9×9.
     */
    public static List<BoundWorkerEntity.WorkTask> buildWorkPass(
            ServerLevel level,
            BlockPos center,
            CropAttunement.CropInfo crop
    ) {
        List<BoundWorkerEntity.WorkTask> tasks = new ArrayList<>(160);
        for (BlockPos soilPos : areaSoilPositions(center)) {
            BlockState soil = level.getBlockState(soilPos);
            BlockPos plantPos = soilPos.above();
            BlockState plant = level.getBlockState(plantPos);

            if (canTill(soil)) {
                // Untilled / trampled — till this plot, then plant if clear
                tasks.add(new BoundWorkerEntity.WorkTask(soilPos.immutable(), BoundWorkerEntity.TaskType.TILL));
                if (plant.isAir()) {
                    tasks.add(new BoundWorkerEntity.WorkTask(plantPos.immutable(), BoundWorkerEntity.TaskType.PLANT));
                }
                continue;
            }

            if (!soil.is(Blocks.FARMLAND)) {
                continue;
            }

            if (CropAttunement.isMatureAttunedCrop(plant, crop)) {
                tasks.add(new BoundWorkerEntity.WorkTask(plantPos.immutable(), BoundWorkerEntity.TaskType.HARVEST));
            } else if (CropAttunement.isEmptyFarmlandPlantable(plant, crop)) {
                tasks.add(new BoundWorkerEntity.WorkTask(plantPos.immutable(), BoundWorkerEntity.TaskType.PLANT));
            }
        }
        return tasks;
    }

    /**
     * Break every crop of the given attunement in the area and deposit drops.
     * Used when re-attuning so old harvestables clear out of the way.
     */
    public static int clearAttunedCrops(
            ServerLevel level,
            BlockPos center,
            CropAttunement.CropInfo crop,
            Consumer<ItemStack> deposit
    ) {
        int cleared = 0;
        for (BlockPos soilPos : areaSoilPositions(center)) {
            BlockPos plantPos = soilPos.above();
            BlockState plant = level.getBlockState(plantPos);
            if (!plant.is(crop.cropBlock())) {
                continue;
            }
            List<ItemStack> drops = Block.getDrops(plant, level, plantPos, null);
            level.setBlock(plantPos, Blocks.AIR.defaultBlockState(), 3);
            for (ItemStack drop : drops) {
                if (!drop.isEmpty()) {
                    deposit.accept(drop);
                }
            }
            level.sendParticles(
                    ParticleTypes.CLOUD,
                    plantPos.getX() + 0.5,
                    plantPos.getY() + 0.4,
                    plantPos.getZ() + 0.5,
                    4,
                    0.15,
                    0.1,
                    0.15,
                    0.01
            );
            cleared++;
        }
        if (cleared > 0) {
            level.playSound(null, center, ModSounds.HARVEST.get(), SoundSource.BLOCKS, 0.35f, 0.9f);
        }
        return cleared;
    }

    /** Crop collision height in blocks (0 if air / empty). */
    public static double cropHeight(ServerLevel level, BlockPos plantPos) {
        BlockState state = level.getBlockState(plantPos);
        if (state.isAir()) {
            return 0.0;
        }
        VoxelShape shape = state.getCollisionShape(level, plantPos);
        if (shape.isEmpty()) {
            shape = state.getShape(level, plantPos);
        }
        if (shape.isEmpty()) {
            return 0.25;
        }
        return shape.max(Direction.Axis.Y);
    }

    /** Hover Y = block Y + crop height + 1. */
    public static double hoverY(ServerLevel level, BoundWorkerEntity.WorkTask task) {
        BlockPos pos = task.pos();
        if (task.type() == BoundWorkerEntity.TaskType.TILL) {
            // Soil block: hover one block above the plant space (crop height 0 + 1)
            return pos.getY() + 1.0 + 1.0;
        }
        return pos.getY() + cropHeight(level, pos) + 1.0;
    }
}
