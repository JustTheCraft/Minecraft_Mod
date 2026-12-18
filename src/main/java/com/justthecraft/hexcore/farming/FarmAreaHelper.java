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

    /** Dirt/grass → farmland in the 9×9. Returns how many blocks changed. */
    public static int tillArea(ServerLevel level, BlockPos center) {
        int changed = 0;
        for (BlockPos soilPos : areaSoilPositions(center)) {
            BlockState state = level.getBlockState(soilPos);
            if (state.is(Blocks.DIRT) || state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.DIRT_PATH)) {
                level.setBlock(soilPos, Blocks.FARMLAND.defaultBlockState().setValue(FarmlandBlock.MOISTURE, 7), 3);
                changed++;
                level.sendParticles(
                        ParticleTypes.HAPPY_VILLAGER,
                        soilPos.getX() + 0.5,
                        soilPos.getY() + 1.05,
                        soilPos.getZ() + 0.5,
                        4,
                        0.25,
                        0.05,
                        0.25,
                        0.0
                );
                level.sendParticles(
                        ParticleTypes.ENCHANT,
                        soilPos.getX() + 0.5,
                        soilPos.getY() + 1.1,
                        soilPos.getZ() + 0.5,
                        3,
                        0.3,
                        0.02,
                        0.3,
                        0.0
                );
                level.sendParticles(
                        ParticleTypes.END_ROD,
                        soilPos.getX() + 0.5,
                        soilPos.getY() + 1.02,
                        soilPos.getZ() + 0.5,
                        1,
                        0.15,
                        0.0,
                        0.15,
                        0.01
                );
            }
        }
        if (changed > 0) {
            level.playSound(null, center, ModSounds.TILL.get(), SoundSource.BLOCKS, 0.75f, 1.0f);
        }
        return changed;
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
