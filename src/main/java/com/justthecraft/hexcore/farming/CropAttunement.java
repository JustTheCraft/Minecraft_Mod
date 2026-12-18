package com.justthecraft.hexcore.farming;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.registries.BuiltInRegistries;

/**
 * Supported attunement crops (classic farmland set).
 */
public final class CropAttunement {
    public record CropInfo(Item seedItem, CropBlock cropBlock, float tintR, float tintG, float tintB) {}

    private static final Map<Identifier, CropInfo> BY_SEED = new LinkedHashMap<>();

    static {
        register(Items.WHEAT_SEEDS, (CropBlock) Blocks.WHEAT, 0.55f, 0.75f, 1.0f);
        register(Items.CARROT, (CropBlock) Blocks.CARROTS, 1.0f, 0.55f, 0.25f);
        register(Items.POTATO, (CropBlock) Blocks.POTATOES, 0.95f, 0.85f, 0.45f);
        register(Items.BEETROOT_SEEDS, (CropBlock) Blocks.BEETROOTS, 0.85f, 0.25f, 0.45f);
    }

    private static void register(Item seed, CropBlock crop, float r, float g, float b) {
        Identifier id = BuiltInRegistries.ITEM.getKey(seed);
        BY_SEED.put(id, new CropInfo(seed, crop, r, g, b));
    }

    private CropAttunement() {}

    public static boolean isAttunable(Item item) {
        return BY_SEED.containsKey(BuiltInRegistries.ITEM.getKey(item));
    }

    public static Optional<CropInfo> get(Identifier seedId) {
        return Optional.ofNullable(BY_SEED.get(seedId));
    }

    public static Optional<CropInfo> get(Item item) {
        return get(BuiltInRegistries.ITEM.getKey(item));
    }

    public static Map<Identifier, CropInfo> all() {
        return Collections.unmodifiableMap(BY_SEED);
    }

    public static boolean isMatureAttunedCrop(BlockState state, CropInfo info) {
        return state.is(info.cropBlock()) && info.cropBlock().isMaxAge(state);
    }

    public static boolean isEmptyFarmlandPlantable(BlockState aboveFarmland, CropInfo info) {
        return aboveFarmland.isAir();
    }

    public static BlockState youngCrop(CropInfo info) {
        return info.cropBlock().getStateForAge(0);
    }
}
