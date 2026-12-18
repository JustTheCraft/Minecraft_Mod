package com.justthecraft.hexcore.registry;

import com.justthecraft.hexcore.HexcoreMod;
import com.justthecraft.hexcore.recipe.AttuneHexcoreRecipe;
import com.justthecraft.hexcore.recipe.UnattuneHexcoreRecipe;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModRecipes {
    public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, HexcoreMod.MOD_ID);

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<AttuneHexcoreRecipe>> ATTUNE_HEXCORE =
            SERIALIZERS.register("attune_hexcore", () -> AttuneHexcoreRecipe.SERIALIZER);

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<UnattuneHexcoreRecipe>> UNATTUNE_HEXCORE =
            SERIALIZERS.register("unattune_hexcore", () -> UnattuneHexcoreRecipe.SERIALIZER);

    private ModRecipes() {}

    public static void register(IEventBus modEventBus) {
        SERIALIZERS.register(modEventBus);
    }
}
