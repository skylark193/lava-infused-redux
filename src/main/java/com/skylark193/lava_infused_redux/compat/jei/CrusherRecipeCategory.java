package com.skylark193.lava_infused_redux.compat.jei;

import com.skylark193.lava_infused_redux.LavaInfusedRedux;
import com.skylark193.lava_infused_redux.crusher.CrusherTier;
import com.skylark193.lava_infused_redux.crusher.CrushingRecipe;

import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.drawable.IDrawableStatic;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.recipe.types.IRecipeType;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * Shows every {@code lava_infused_redux:crushing} recipe — raw ore to dust, lava-infused
 * ore blocks to materials, and the 1:1 dust conversions between this mod's dusts and other
 * mods' canonical dusts — as input -> output in JEI. Without this category the crusher's
 * recipes have no viewer at all: they are a custom recipe type, so the vanilla recipe book
 * never shows them, and the dust conversions looked impossible to players.
 */
public final class CrusherRecipeCategory implements IRecipeCategory<CrushingRecipe> {
    private final IDrawable icon;
    private final IDrawableStatic arrow;

    public CrusherRecipeCategory(final IGuiHelper guiHelper) {
        this.icon = guiHelper.createDrawableIngredient(VanillaTypes.ITEM_STACK,
                new ItemStack(LavaInfusedRedux.crusherItemFor(CrusherTier.BASE).get()));
        this.arrow = guiHelper.getRecipeArrow();
    }

    @Override
    public IRecipeType<CrushingRecipe> getRecipeType() {
        return LavaJeiRecipeTypes.CRUSHING;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("lava_infused_redux.jei.category.crushing");
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    // Vanilla smelting's geometry (jei-lib AbstractCookingCategory at width 82): the 22px
    // recipe arrow sits centred between the slots with real gaps on both sides. The old
    // 5/15/38 layout let the arrow overlap the input slot and touch the output.
    @Override
    public int getWidth() {
        return 82;
    }

    @Override
    public int getHeight() {
        return 28;
    }

    @Override
    public void setRecipe(final IRecipeLayoutBuilder builder, final CrushingRecipe recipe,
                          final IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.INPUT, 1, 5)
                .add(recipe.ingredient());
        // add(ItemStackTemplate) keeps the stack count (2 dust per ore, 3 materials per
        // ore block, 1 for dust conversions) visible on the output slot
        builder.addSlot(RecipeIngredientRole.OUTPUT, 61, 5)
                .add(recipe.result());
    }

    @Override
    public void draw(final CrushingRecipe recipe, final mezz.jei.api.gui.ingredient.IRecipeSlotsView recipeSlotsView,
                     final GuiGraphicsExtractor guiGraphics, final double mouseX, final double mouseY) {
        arrow.draw(guiGraphics, 26, 6);
    }
}
