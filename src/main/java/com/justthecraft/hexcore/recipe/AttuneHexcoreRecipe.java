package com.justthecraft.hexcore.recipe;

import com.justthecraft.hexcore.farming.CropAttunement;
import com.justthecraft.hexcore.registry.ModDataComponents;
import com.justthecraft.hexcore.registry.ModItems;
import com.justthecraft.hexcore.registry.ModRecipes;
import com.mojang.serialization.MapCodec;

import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/**
 * Shapeless: unattuned Hexcore Farming + attunable seed/crop → attuned Hexcore.
 */
public class AttuneHexcoreRecipe extends CustomRecipe {
    public static final AttuneHexcoreRecipe INSTANCE = new AttuneHexcoreRecipe();
    public static final MapCodec<AttuneHexcoreRecipe> MAP_CODEC = MapCodec.unit(INSTANCE);
    public static final StreamCodec<RegistryFriendlyByteBuf, AttuneHexcoreRecipe> STREAM_CODEC = StreamCodec.unit(INSTANCE);
    public static final RecipeSerializer<AttuneHexcoreRecipe> SERIALIZER = new RecipeSerializer<>(MAP_CODEC, STREAM_CODEC);

    private AttuneHexcoreRecipe() {}

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return find(input) != null;
    }

    @Override
    public ItemStack assemble(CraftingInput input) {
        Match match = find(input);
        if (match == null) {
            return ItemStack.EMPTY;
        }
        ItemStack result = match.hexcore().copyWithCount(1);
        result.set(ModDataComponents.ATTUNED_CROP.get(), BuiltInRegistries.ITEM.getKey(match.seed().getItem()));
        return result;
    }

    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
        return NonNullList.withSize(input.size(), ItemStack.EMPTY);
    }

    private static @org.jspecify.annotations.Nullable Match find(CraftingInput input) {
        ItemStack hexcore = ItemStack.EMPTY;
        ItemStack seed = ItemStack.EMPTY;
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack.isEmpty()) {
                continue;
            }
            if (stack.is(ModItems.HEXCORE_FARMING.get()) && !stack.has(ModDataComponents.ATTUNED_CROP.get())) {
                if (!hexcore.isEmpty()) {
                    return null;
                }
                hexcore = stack;
            } else if (CropAttunement.isAttunable(stack.getItem())) {
                if (!seed.isEmpty()) {
                    return null;
                }
                seed = stack;
            } else {
                return null;
            }
        }
        if (hexcore.isEmpty() || seed.isEmpty()) {
            return null;
        }
        return new Match(hexcore, seed);
    }

    private record Match(ItemStack hexcore, ItemStack seed) {}

    @Override
    public RecipeSerializer<? extends CustomRecipe> getSerializer() {
        return ModRecipes.ATTUNE_HEXCORE.get();
    }
}
