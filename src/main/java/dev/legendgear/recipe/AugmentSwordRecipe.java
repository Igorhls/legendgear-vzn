package dev.legendgear.recipe;

import dev.legendgear.item.MedallionItem;
import dev.legendgear.registry.ModComponents;
import dev.legendgear.registry.ModRecipes;
import net.minecraft.core.HolderLookup;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/** A charged medallion plus any sword. The sword keeps its enchantments and wear. */
public class AugmentSwordRecipe extends CustomRecipe {
    public AugmentSwordRecipe(CraftingBookCategory category) {
        super(category);
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return !result(input).isEmpty();
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        return result(input);
    }

    private static ItemStack result(CraftingInput input) {
        ItemStack sword = ItemStack.EMPTY;
        ItemStack medallion = ItemStack.EMPTY;
        for (ItemStack stack : input.items()) {
            if (stack.isEmpty()) {
                continue;
            }
            if (sword.isEmpty() && stack.is(ItemTags.SWORDS)) {
                sword = stack;
            } else if (medallion.isEmpty() && MedallionItem.isCharged(stack)) {
                medallion = stack;
            } else {
                return ItemStack.EMPTY;
            }
        }
        return sword.isEmpty() || medallion.isEmpty() ? ItemStack.EMPTY : augment(sword, medallion);
    }

    public static ItemStack augment(ItemStack sword, ItemStack medallion) {
        ItemStack result = sword.copyWithCount(1);
        result.set(ModComponents.AUGMENT, ((MedallionItem) medallion.getItem()).element());
        return result;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipes.AUGMENT_SWORD.get();
    }
}
