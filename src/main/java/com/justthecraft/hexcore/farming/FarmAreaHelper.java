package com.justthecraft.hexcore.farming;

import java.util.ArrayList;
import java.util.List;

import com.justthecraft.hexcore.registry.ModSounds;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;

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
        return state.is(Blocks.DIRT) || state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.DIRT_PATH);
    }

    /** Soil positions in the 9×9 that still need tilling. */
    public static List<BlockPos> findTillTargets(ServerLevel level, BlockPos center) {
        List<BlockPos> targets = new ArrayList<>();
        for (BlockPos soilPos : areaSoilPositions(center)) {
            if (canTill(level.getBlockState(soilPos))) {
                targets.add(soilPos.immutable());
            }
        }
        return targets;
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
                3,
                0.2,
                0.05,
                0.2,
                0.0
        );
        level.sendParticles(
                ParticleTypes.ENCHANT,
                soilPos.getX() + 0.5,
                soilPos.getY() + 1.1,
                soilPos.getZ() + 0.5,
                2,
                0.2,
                0.02,
                0.2,
                0.0
        );
        level.playSound(null, soilPos, ModSounds.TILL.get(), SoundSource.BLOCKS, 0.35f, 1.05f);
        return true;
    }

    public static List<BlockPos> findPlantTargets(ServerLevel level, BlockPos center, CropAttunement.CropInfo crop) {
        List<BlockPos> targets = new ArrayList<>();
        for (BlockPos soilPos : areaSoilPositions(center)) {
            if (!level.getBlockState(soilPos).is(Blocks.FARMLAND)) {
                continue;
            }
            BlockPos plantPos = soilPos.above();
            if (CropAttunement.isEmptyFarmlandPlantable(level.getBlockState(plantPos), crop)) {
                targets.add(plantPos.immutable());
            }
        }
        return targets;
    }

    public static List<BlockPos> findHarvestTargets(ServerLevel level, BlockPos center, CropAttunement.CropInfo crop) {
        List<BlockPos> targets = new ArrayList<>();
        for (BlockPos soilPos : areaSoilPositions(center)) {
            BlockPos plantPos = soilPos.above();
            if (CropAttunement.isMatureAttunedCrop(level.getBlockState(plantPos), crop)) {
                targets.add(plantPos.immutable());
            }
        }
        return targets;
    }
}
