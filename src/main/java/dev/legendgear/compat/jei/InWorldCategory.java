package dev.legendgear.compat.jei;

import dev.legendgear.compat.jei.LegendGearJeiPlugin.InWorldRecipe;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Input, arrow, output. */
final class InWorldCategory implements IRecipeCategory<InWorldRecipe> {
    private final RecipeType<InWorldRecipe> type;
    private final IDrawable icon;

    InWorldCategory(IGuiHelper gui, RecipeType<InWorldRecipe> type, ItemStack icon) {
        this.type = type;
        this.icon = gui.createDrawableItemStack(icon);
    }

    @Override
    public RecipeType<InWorldRecipe> getRecipeType() {
        return type;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("jei.legendgear." + type.getUid().getPath());
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public int getWidth() {
        return 82;
    }

    @Override
    public int getHeight() {
        return 26;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, InWorldRecipe recipe, IFocusGroup focuses) {
        builder.addInputSlot(1, 5).setStandardSlotBackground().addItemStack(recipe.input());
        builder.addOutputSlot(61, 5).setOutputSlotBackground().addItemStack(recipe.output());
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, InWorldRecipe recipe, IFocusGroup focuses) {
        builder.addRecipeArrow().setPosition(26, 5);
    }
}
