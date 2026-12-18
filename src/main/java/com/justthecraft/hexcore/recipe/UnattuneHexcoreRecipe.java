package com.justthecraft.hexcore.recipe;

import com.justthecraft.hexcore.registry.ModDataComponents;
import com.justthecraft.hexcore.registry.ModItems;
import com.justthecraft.hexcore.registry.ModRecipes;
import com.mojang.serialization.MapCodec;

import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/**
 * Shapeless: attuned Hexcore Farming alone → unattuned Hexcore.
 */
public class UnattuneHexcoreRecipe extends CustomRecipe {
    public static final UnattuneHexcoreRecipe INSTANCE = new UnattuneHexcoreRecipe();
    public static final MapCodec<UnattuneHexcoreRecipe> MAP_CODEC = MapCodec.unit(INSTANCE);
    public static final StreamCodec<RegistryFriendlyByteBuf, UnattuneHexcoreRecipe> STREAM_CODEC = StreamCodec.unit(INSTANCE);
    public static final RecipeSerializer<UnattuneHexcoreRecipe> SERIALIZER = new RecipeSerializer<>(MAP_CODEC, STREAM_CODEC);

    private UnattuneHexcoreRecipe() {}

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return find(input) != null;
    }

    @Override
    public ItemStack assemble(CraftingInput input) {
        ItemStack matched = find(input);
        if (matched == null) {
            return ItemStack.EMPTY;
        }
        ItemStack result = matched.copyWithCount(1);
        result.remove(ModDataComponents.ATTUNED_CROP.get());
        return result;
    }

    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
        return NonNullList.withSize(input.size(), ItemStack.EMPTY);
    }

    private static @org.jspecify.annotations.Nullable ItemStack find(CraftingInput input) {
        ItemStack hexcore = ItemStack.EMPTY;
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack.isEmpty()) {
                continue;
            }
            if (stack.is(ModItems.HEXCORE_FARMING.get()) && stack.has(ModDataComponents.ATTUNED_CROP.get())) {
                if (!hexcore.isEmpty()) {
                    return null;
                }
                hexcore = stack;
            } else {
                return null;
            }
        }
        return hexcore.isEmpty() ? null : hexcore;
    }

    @Override
    public RecipeSerializer<? extends CustomRecipe> getSerializer() {
        return ModRecipes.UNATTUNE_HEXCORE.get();
    }
}
