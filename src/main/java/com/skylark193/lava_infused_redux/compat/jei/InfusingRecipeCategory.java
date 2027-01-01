package com.skylark193.lava_infused_redux.compat.jei;

import com.skylark193.lava_infused_redux.LavaInfusedRedux;
import com.skylark193.lava_infused_redux.infuser.InfusingRecipe;
import com.skylark193.lava_infused_redux.infuser.LavaInfuserTier;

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
 * Shows every {@code lava_infused_redux:infusing} recipe — vanilla coal, iron, gold,
 * redstone, lapis and diamond becoming their Lava-Infused versions (plus anything datapack
 * authors add) — as input -> output in JEI. Infusing recipes deliberately stay out of the
 * vanilla recipe book (no category), so without this category they would have no viewer.
 */
public final class InfusingRecipeCategory implements IRecipeCategory<InfusingRecipe> {
    private final IDrawable icon;
    private final IDrawableStatic arrow;

    public InfusingRecipeCategory(final IGuiHelper guiHelper) {
        this.icon = guiHelper.createDrawableIngredient(VanillaTypes.ITEM_STACK,
                new ItemStack(LavaInfusedRedux.infuserItemFor(LavaInfuserTier.BASE).get()));
        this.arrow = guiHelper.getRecipeArrow();
    }

    @Override
    public IRecipeType<InfusingRecipe> getRecipeType() {
        return LavaJeiRecipeTypes.INFUSING;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("lava_infused_redux.jei.category.infusing");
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
    public void setRecipe(final IRecipeLayoutBuilder builder, final InfusingRecipe recipe,
                          final IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.INPUT, 1, 5)
                .add(recipe.input());
        builder.addSlot(RecipeIngredientRole.OUTPUT, 61, 5)
                .add(recipe.result());
    }

    @Override
    public void draw(final InfusingRecipe recipe,
                     final mezz.jei.api.gui.ingredient.IRecipeSlotsView recipeSlotsView,
                     final GuiGraphicsExtractor guiGraphics, final double mouseX, final double mouseY) {
        arrow.draw(guiGraphics, 26, 6);
    }
}
