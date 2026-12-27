package dev.legendgear.registry;

import dev.legendgear.LegendGear;
import dev.legendgear.recipe.AugmentSwordRecipe;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModRecipes {
    public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, LegendGear.MOD_ID);

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<AugmentSwordRecipe>> AUGMENT_SWORD =
            SERIALIZERS.register("augment_sword", () -> new SimpleCraftingRecipeSerializer<>(AugmentSwordRecipe::new));

    private ModRecipes() {}
}
