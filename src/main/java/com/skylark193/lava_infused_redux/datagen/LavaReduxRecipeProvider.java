package com.skylark193.lava_infused_redux.datagen;

import com.skylark193.lava_infused_redux.LavaInfusedRedux;
import com.skylark193.lava_infused_redux.crusher.CrusherTier;
import com.skylark193.lava_infused_redux.furnace.LavaFurnaceTier;

import net.minecraft.core.HolderLookup;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.SimpleCookingRecipeBuilder;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Blocks;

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
        buildFurnaceRecipes();
        buildCrusherRecipes();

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

    /**
     * Furnace crafting: the base furnace is a ring of Lava-Infused Cobblestone and/or
     * Cobbled Deepslate (any mix) around an empty centre; each upgrade wraps the previous
     * tier's furnace in a ring of that tier's block.
     */
    private void buildFurnaceRecipes() {
        // base: 8 Lava-Infused cobbles in a ring
        Ingredient ring = Ingredient.of(
                LavaInfusedRedux.LAVA_INFUSED_COBBLESTONE.get(),
                LavaInfusedRedux.LAVA_INFUSED_COBBLED_DEEPSLATE.get());
        ShapedRecipeBuilder.shaped(this.items, RecipeCategory.DECORATIONS, LavaInfusedRedux.LAVA_FURNACE.get())
                .pattern("ccc")
                .pattern("c c")
                .pattern("ccc")
                .define('c', ring)
                .unlockedBy("has_lava_infused_cobblestone",
                        this.has(LavaInfusedRedux.LAVA_INFUSED_COBBLESTONE.get()))
                .save(this.output);

        buildUpgrade(LavaFurnaceTier.IRON, Blocks.IRON_BLOCK);
        buildUpgrade(LavaFurnaceTier.GOLD, Blocks.GOLD_BLOCK);
        buildUpgrade(LavaFurnaceTier.DIAMOND, Blocks.DIAMOND_BLOCK);
    }

    /**
     * Crusher crafting: the base crusher is a ring of Lava-Infused Stone and/or
     * Deepslate (any mix) around an empty centre; each upgrade wraps the previous
     * tier's crusher in a ring of that tier's block — same shape language as the furnaces.
     */
    private void buildCrusherRecipes() {
        Ingredient stoneRing = Ingredient.of(
                LavaInfusedRedux.LAVA_INFUSED_STONE.get(),
                LavaInfusedRedux.LAVA_INFUSED_DEEPSLATE.get());
        ShapedRecipeBuilder.shaped(this.items, RecipeCategory.DECORATIONS, LavaInfusedRedux.LAVA_CRUSHER.get())
                .pattern("sss")
                .pattern("s s")
                .pattern("sss")
                .define('s', stoneRing)
                .unlockedBy("has_lava_infused_stone",
                        this.has(LavaInfusedRedux.LAVA_INFUSED_STONE.get()))
                .save(this.output);

        buildCrusherUpgrade(CrusherTier.IRON, Blocks.IRON_BLOCK);
        buildCrusherUpgrade(CrusherTier.GOLD, Blocks.GOLD_BLOCK);
        buildCrusherUpgrade(CrusherTier.DIAMOND, Blocks.DIAMOND_BLOCK);
    }

    private void buildCrusherUpgrade(final CrusherTier tier, final net.minecraft.world.level.block.Block tierBlock) {
        final CrusherTier previous = switch (tier) {
            case IRON -> CrusherTier.BASE;
            case GOLD -> CrusherTier.IRON;
            case DIAMOND -> CrusherTier.GOLD;
            default -> throw new IllegalArgumentException("no upgrade into " + tier);
        };
        ShapedRecipeBuilder.shaped(this.items, RecipeCategory.DECORATIONS, LavaInfusedRedux.crusherBlockFor(tier).get())
                .pattern("ttt")
                .pattern("tct")
                .pattern("ttt")
                .define('t', tierBlock)
                .define('c', LavaInfusedRedux.crusherBlockFor(previous).get())
                .unlockedBy("has_crusher", this.has(LavaInfusedRedux.crusherBlockFor(previous).get()))
                .save(this.output);
    }

    private void buildUpgrade(final LavaFurnaceTier tier, final net.minecraft.world.level.block.Block tierBlock) {
        final LavaFurnaceTier previous = switch (tier) {
            case IRON -> LavaFurnaceTier.BASE;
            case GOLD -> LavaFurnaceTier.IRON;
            case DIAMOND -> LavaFurnaceTier.GOLD;
            default -> throw new IllegalArgumentException("no upgrade into " + tier);
        };
        ShapedRecipeBuilder.shaped(this.items, RecipeCategory.DECORATIONS, LavaInfusedRedux.blockFor(tier).get())
                .pattern("ttt")
                .pattern("tft")
                .pattern("ttt")
                .define('t', tierBlock)
                .define('f', LavaInfusedRedux.blockFor(previous).get())
                .unlockedBy("has_furnace", this.has(LavaInfusedRedux.blockFor(previous).get()))
                .save(this.output);
    }
}
