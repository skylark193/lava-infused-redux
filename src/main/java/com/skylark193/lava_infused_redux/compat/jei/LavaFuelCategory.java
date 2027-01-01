package com.skylark193.lava_infused_redux.compat.jei;

import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.recipe.types.IRecipeType;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * Shows every fuel item with the burn time and items-per-fuel a specific Lava-Infused
 * machine tier actually gets, honouring the speed and fuel-adjustment config. One
 * category per machine tier (furnace and crusher alike); the flame in each machine GUI
 * opens it (see {@link LavaFurnaceGuiHandler} / {@link LavaCrusherGuiHandler}).
 */
public final class LavaFuelCategory implements IRecipeCategory<LavaFuelRecipe> {
    private final IRecipeType<LavaFuelRecipe> recipeType;
    private final Component title;
    private final IDrawable icon;

    public LavaFuelCategory(final IGuiHelper guiHelper, final ItemStack iconStack,
                            final Component title, final IRecipeType<LavaFuelRecipe> recipeType) {
        this.title = title;
        this.recipeType = recipeType;
        this.icon = guiHelper.createDrawableIngredient(VanillaTypes.ITEM_STACK, iconStack);
    }

    @Override
    public IRecipeType<LavaFuelRecipe> getRecipeType() {
        return recipeType;
    }

    @Override
    public Component getTitle() {
        return title;
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public int getWidth() {
        return 74;
    }

    @Override
    public int getHeight() {
        return 30;
    }

    @Override
    public void setRecipe(final IRecipeLayoutBuilder builder, final LavaFuelRecipe recipe,
                          final IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.INPUT, 29, 7)
                .addRichTooltipCallback((slotView, tooltip) -> addValues(tooltip, recipe))
                .add(recipe.fuel());
    }

    // No category-level getTooltip on purpose: JEI only calls the slot's rich callback when
    // the mouse is exactly over the slot, but fires getTooltip everywhere else in the card —
    // which showed a second, item-name-less copy of the stats above/below the fuel item.

    private static void addValues(final ITooltipBuilder tooltip, final LavaFuelRecipe recipe) {
        tooltip.add(Component.translatable("lava_infused_redux.jei.fuel.base_time", recipe.baseBurnTicks()));
        if (recipe.bonusFuel()) {
            tooltip.add(Component.translatable("lava_infused_redux.jei.fuel.bonus_note",
                    com.skylark193.lava_infused_redux.machine.MachineBonus.SPEED_BONUS_PERCENT));
        }
        tooltip.add(Component.translatable("lava_infused_redux.jei.fuel.adjusted_time", recipe.adjustedBurnTicks()));
        tooltip.add(Component.translatable("lava_infused_redux.jei.fuel.items_per_fuel",
                String.format("%.1f", recipe.itemsPerFuel())));
    }
}
