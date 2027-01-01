package com.skylark193.lava_infused_redux.infuser;

import java.util.List;

import com.mojang.serialization.MapCodec;
import com.skylark193.lava_infused_redux.LavaInfusedRedux;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.display.RecipeDisplay;

/**
 * An infusing recipe: one vanilla material in, its Lava-Infused copy out
 * (Coal → Lava-Infused Coal, Iron Ingot → Lava-Infused Iron Ingot, and so on for all six
 * materials). Only Lava-Infusers accept them — machine block entities query
 * {@code lava_infused_redux:infusing} exclusively, so standard smelting recipes never
 * run in an infuser and infusing ingredients never smelt in a furnace.
 *
 * <p>Extends {@link AbstractCookingRecipe} so it slots straight into the furnace-shaped
 * machine machinery (the {@code AbstractFurnaceBlockEntity} recipe-type constructor, the
 * furnace-style menu, vanilla's cooking JSON schema — {@code ingredient}/{@code result}/
 * {@code experience}/{@code cookingtime}). The datagen writes them through
 * {@code SimpleCookingRecipeBuilder.generic(..., InfusingRecipe::new)}.</p>
 *
 * <p>Deliberately invisible to the vanilla recipe book and recipe displays:
 * {@link #display()} returns empty, so these never appear next to furnace smelts — the
 * JEI <em>Infusing</em> category is their viewer instead.</p>
 */
public class InfusingRecipe extends AbstractCookingRecipe {
    /**
     * Cooking time written into the generated recipes at base speed: 800 ticks, a
     * quarter of a furnace cycle per item-scale — one coal (1600 ticks) powers exactly
     * two infusions at the base tier's 100% speed, vs eight smelts in a vanilla furnace.
     * Also the codec default when a datapack recipe omits {@code cookingtime}.
     */
    public static final int DEFAULT_COOKING_TIME = 800;

    public static final MapCodec<InfusingRecipe> MAP_CODEC =
            cookingMapCodec(InfusingRecipe::new, DEFAULT_COOKING_TIME);
    public static final StreamCodec<RegistryFriendlyByteBuf, InfusingRecipe> STREAM_CODEC =
            cookingStreamCodec(InfusingRecipe::new);
    public static final RecipeSerializer<InfusingRecipe> SERIALIZER =
            new RecipeSerializer<>(MAP_CODEC, STREAM_CODEC);

    public InfusingRecipe(final Recipe.CommonInfo commonInfo,
                          final AbstractCookingRecipe.CookingBookInfo bookInfo,
                          final Ingredient ingredient, final ItemStackTemplate result,
                          final float experience, final int cookingTime) {
        super(commonInfo, bookInfo, ingredient, result, experience, cookingTime);
    }

    /**
     * Widen the inherited protected accessor: the JEI category (another package) shows the
     * result stack directly, mirroring how the record-style {@code CrushingRecipe} exposes
     * its result.
     */
    @Override
    public ItemStackTemplate result() {
        return super.result();
    }

    @Override
    protected Item furnaceIcon() {
        // only consulted by display(), which stays empty — but the shape of an infuser
        // is the honest icon if a display is ever added
        return LavaInfusedRedux.infuserItemFor(LavaInfuserTier.BASE).get();
    }

    @Override
    public RecipeSerializer<InfusingRecipe> getSerializer() {
        return SERIALIZER;
    }

    @Override
    public RecipeType<InfusingRecipe> getType() {
        return LavaInfusedRedux.INFUSING.get();
    }

    @Override
    public List<RecipeDisplay> display() {
        // not surfaced in the vanilla recipe book or recipe views; the JEI Infusing
        // category shows these instead
        return List.of();
    }

    @Override
    public RecipeBookCategory recipeBookCategory() {
        // never consulted while display() is empty (see RecipeManager#prepareDisplays)
        return null;
    }
}
