package dev.legendgear.compat.jei;

import dev.legendgear.LegendGear;
import dev.legendgear.recipe.AugmentSwordRecipe;
import dev.legendgear.registry.ModDataMaps;
import dev.legendgear.registry.ModItems;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.level.block.Block;

/** Shows in JEI everything that happens outside a crafting grid, plus a page of explanation per item. */
@JeiPlugin
public final class LegendGearJeiPlugin implements IModPlugin {
    static final RecipeType<InWorldRecipe> MAGIC_POWDER =
            RecipeType.create(LegendGear.MOD_ID, "magic_powder", InWorldRecipe.class);
    static final RecipeType<InWorldRecipe> INFUSION =
            RecipeType.create(LegendGear.MOD_ID, "infusion", InWorldRecipe.class);

    /** One item turned into another without a crafting grid. */
    record InWorldRecipe(ItemStack input, ItemStack output) {}

    @Override
    public ResourceLocation getPluginUid() {
        return LegendGear.id("jei");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        var gui = registration.getJeiHelpers().getGuiHelper();
        registration.addRecipeCategories(
                new InWorldCategory(gui, MAGIC_POWDER, ModItems.MAGIC_POWDER.toStack()),
                new InWorldCategory(gui, INFUSION, ModItems.INFUSED_STAR_PIECE.toStack()));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        registration.addRecipes(MAGIC_POWDER, powderRecipes());
        registration.addRecipes(INFUSION, List.of(
                new InWorldRecipe(ModItems.STAR_PIECE.toStack(), ModItems.INFUSED_STAR_PIECE.toStack())));
        registration.addRecipes(RecipeTypes.CRAFTING, swordRecipes());

        ModItems.ITEMS.getEntries().forEach(item -> {
            String key = "item.legendgear." + item.getId().getPath() + ".desc";
            if (I18n.exists(key)) {
                registration.addIngredientInfo(item.get(), Component.translatable(key));
            }
        });
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(ModItems.MAGIC_POWDER.toStack(), MAGIC_POWDER);
    }

    private static List<InWorldRecipe> powderRecipes() {
        List<InWorldRecipe> recipes = new ArrayList<>();
        BuiltInRegistries.BLOCK.getDataMap(ModDataMaps.MAGIC_POWDER).entrySet().stream()
                .sorted(Comparator.comparing(entry -> entry.getKey().location())).forEach(entry -> {
                    Block from = BuiltInRegistries.BLOCK.get(entry.getKey());
                    if (from != null && from.asItem() != Items.AIR && entry.getValue().asItem() != Items.AIR) {
                        recipes.add(new InWorldRecipe(new ItemStack(from), new ItemStack(entry.getValue())));
                    }
                });
        return recipes;
    }

    /** The real recipe takes any sword, which JEI cannot work out by itself. */
    private static List<RecipeHolder<CraftingRecipe>> swordRecipes() {
        List<RecipeHolder<CraftingRecipe>> recipes = new ArrayList<>();
        for (var medallion : List.of(ModItems.EARTH_MEDALLION, ModItems.WIND_MEDALLION, ModItems.FIRE_MEDALLION)) {
            for (var item : BuiltInRegistries.ITEM) {
                if (item instanceof SwordItem) {
                    ItemStack result = AugmentSwordRecipe.augment(item.getDefaultInstance(), medallion.toStack());
                    ResourceLocation id = LegendGear.id("jei/" + medallion.getId().getPath() + "/"
                            + BuiltInRegistries.ITEM.getKey(item).toString().replace(':', '/'));
                    recipes.add(new RecipeHolder<>(id, new ShapelessRecipe("legendgear.augment",
                            CraftingBookCategory.EQUIPMENT, result,
                            NonNullList.of(Ingredient.EMPTY, Ingredient.of(item), Ingredient.of(medallion)))));
                }
            }
        }
        return recipes;
    }
}
