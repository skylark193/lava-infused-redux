package com.skylark193.lava_infused_redux.datagen;

import com.skylark193.lava_infused_redux.LavaInfusedRedux;

import net.minecraft.core.HolderLookup;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.SimpleCookingRecipeBuilder;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;

/**
 * Smelting recipes mirroring vanilla stone crafting:
 * Lava-Infused Cobblestone -> Lava-Infused Stone and
 * Lava-Infused Cobbled Deepslate -> Lava-Infused Deepslate.
 */
public final class LavaReduxRecipeProvider extends RecipeProvider {
    public LavaReduxRecipeProvider(final HolderLookup.Provider registries, final RecipeOutput output) {
        super(registries, output);
    }

    @Override
    protected void buildRecipes() {
        SimpleCookingRecipeBuilder.smelting(
                        Ingredient.of(LavaInfusedRedux.LAVA_INFUSED_COBBLESTONE.get()),
                        RecipeCategory.BUILDING_BLOCKS, CookingBookCategory.BLOCKS,
                        LavaInfusedRedux.LAVA_INFUSED_STONE.get(), 0.1F, 200)
                .unlockedBy("has_lava_infused_cobblestone",
                        this.has(LavaInfusedRedux.LAVA_INFUSED_COBBLESTONE.get()))
                .save(this.output);

        SimpleCookingRecipeBuilder.smelting(
                        Ingredient.of(LavaInfusedRedux.LAVA_INFUSED_COBBLED_DEEPSLATE.get()),
                        RecipeCategory.BUILDING_BLOCKS, CookingBookCategory.BLOCKS,
                        LavaInfusedRedux.LAVA_INFUSED_DEEPSLATE.get(), 0.1F, 200)
                .unlockedBy("has_lava_infused_cobbled_deepslate",
                        this.has(LavaInfusedRedux.LAVA_INFUSED_COBBLED_DEEPSLATE.get()))
                .save(this.output);
    }
}
