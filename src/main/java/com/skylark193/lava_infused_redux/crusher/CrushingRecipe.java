package com.skylark193.lava_infused_redux.crusher;

import java.util.List;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.skylark193.lava_infused_redux.LavaInfusedRedux;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.level.Level;

/**
 * A crushing recipe: one raw ore in, its dust out (the dust count — normally 2 — lives
 * in the {@link ItemStackTemplate} result). Only accepted by Lava-Infused Crushers, since
 * the block entities only ever look up recipes of {@code lava_infused_redux:crushing}.
 *
 * <p>These recipes are injected at datapack-load time by
 * {@link com.skylark193.lava_infused_redux.dust.DustRecipeJsons}, which generates the
 * JSON for every raw material detected across all loaded mods.</p>
 */
public record CrushingRecipe(Ingredient ingredient, ItemStackTemplate result) implements Recipe<SingleRecipeInput> {
    public static final MapCodec<CrushingRecipe> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Ingredient.CODEC.fieldOf("ingredient").forGetter(CrushingRecipe::ingredient),
            ItemStackTemplate.CODEC.fieldOf("result").forGetter(CrushingRecipe::result)
    ).apply(instance, CrushingRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, CrushingRecipe> STREAM_CODEC = StreamCodec.composite(
            Ingredient.CONTENTS_STREAM_CODEC, CrushingRecipe::ingredient,
            ItemStackTemplate.STREAM_CODEC, CrushingRecipe::result,
            CrushingRecipe::new);

    public static final RecipeSerializer<CrushingRecipe> SERIALIZER =
            new RecipeSerializer<>(MAP_CODEC, STREAM_CODEC);

    @Override
    public boolean matches(final SingleRecipeInput input, final Level level) {
        return this.ingredient.test(input.item());
    }

    @Override
    public ItemStack assemble(final SingleRecipeInput input) {
        return this.result.create();
    }

    @Override
    public boolean showNotification() {
        return false;
    }

    @Override
    public String group() {
        return "";
    }

    @Override
    public RecipeSerializer<? extends Recipe<SingleRecipeInput>> getSerializer() {
        return SERIALIZER;
    }

    @Override
    public RecipeType<? extends Recipe<SingleRecipeInput>> getType() {
        return LavaInfusedRedux.CRUSHING.get();
    }

    @Override
    public PlacementInfo placementInfo() {
        return PlacementInfo.create(this.ingredient);
    }

    @Override
    public List<RecipeDisplay> display() {
        // not surfaced in the vanilla recipe book; recipe views come from the crusher GUI
        return List.of();
    }

    @Override
    public RecipeBookCategory recipeBookCategory() {
        // never consulted while display() is empty (see RecipeManager#prepareDisplays)
        return null;
    }
}
