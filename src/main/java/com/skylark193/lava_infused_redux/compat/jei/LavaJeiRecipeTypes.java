package com.skylark193.lava_infused_redux.compat.jei;

import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;

import com.skylark193.lava_infused_redux.LavaInfusedRedux;
import com.skylark193.lava_infused_redux.crusher.CrusherTier;
import com.skylark193.lava_infused_redux.crusher.CrushingRecipe;
import com.skylark193.lava_infused_redux.furnace.LavaFurnaceTier;

import mezz.jei.api.recipe.types.IRecipeType;

/** Per-tier JEI recipe types for the speed-adjusted fuel listings. */
public final class LavaJeiRecipeTypes {
    /** JEI mirror of the custom {@code lava_infused_redux:crushing} recipe type. */
    public static final IRecipeType<CrushingRecipe> CRUSHING =
            IRecipeType.create(LavaInfusedRedux.MODID, "crushing", CrushingRecipe.class);

    private static final Map<LavaFurnaceTier, IRecipeType<LavaFuelRecipe>> FURNACE_TYPES =
            new EnumMap<>(LavaFurnaceTier.class);
    private static final Map<CrusherTier, IRecipeType<LavaFuelRecipe>> CRUSHER_TYPES =
            new EnumMap<>(CrusherTier.class);

    static {
        for (final LavaFurnaceTier tier : LavaFurnaceTier.values()) {
            FURNACE_TYPES.put(tier, IRecipeType.create(LavaInfusedRedux.MODID,
                    "lava_furnace_fuels_" + tier.name().toLowerCase(Locale.ROOT), LavaFuelRecipe.class));
        }
        for (final CrusherTier tier : CrusherTier.values()) {
            CRUSHER_TYPES.put(tier, IRecipeType.create(LavaInfusedRedux.MODID,
                    "lava_crusher_fuels_" + tier.name().toLowerCase(Locale.ROOT), LavaFuelRecipe.class));
        }
    }

    private LavaJeiRecipeTypes() {}

    public static IRecipeType<LavaFuelRecipe> of(final LavaFurnaceTier tier) {
        return FURNACE_TYPES.get(tier);
    }

    public static IRecipeType<LavaFuelRecipe> crusherFuelOf(final CrusherTier tier) {
        return CRUSHER_TYPES.get(tier);
    }
}
