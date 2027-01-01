package com.skylark193.lava_infused_redux.compat.jei;

import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;

import com.skylark193.lava_infused_redux.LavaInfusedRedux;
import com.skylark193.lava_infused_redux.crusher.CrusherTier;
import com.skylark193.lava_infused_redux.crusher.CrushingRecipe;
import com.skylark193.lava_infused_redux.furnace.LavaFurnaceTier;
import com.skylark193.lava_infused_redux.infuser.InfusingRecipe;
import com.skylark193.lava_infused_redux.infuser.LavaInfuserTier;

import mezz.jei.api.recipe.types.IRecipeType;

/** Per-tier JEI recipe types for the speed-adjusted fuel listings. */
public final class LavaJeiRecipeTypes {
    /** JEI mirror of the custom {@code lava_infused_redux:crushing} recipe type. */
    public static final IRecipeType<CrushingRecipe> CRUSHING =
            IRecipeType.create(LavaInfusedRedux.MODID, "crushing", CrushingRecipe.class);
    /** JEI mirror of the custom {@code lava_infused_redux:infusing} recipe type. */
    public static final IRecipeType<InfusingRecipe> INFUSING =
            IRecipeType.create(LavaInfusedRedux.MODID, "infusing", InfusingRecipe.class);

    private static final Map<LavaFurnaceTier, IRecipeType<LavaFuelRecipe>> FURNACE_TYPES =
            new EnumMap<>(LavaFurnaceTier.class);
    private static final Map<CrusherTier, IRecipeType<LavaFuelRecipe>> CRUSHER_TYPES =
            new EnumMap<>(CrusherTier.class);
    private static final Map<LavaInfuserTier, IRecipeType<LavaFuelRecipe>> INFUSER_TYPES =
            new EnumMap<>(LavaInfuserTier.class);

    static {
        for (final LavaFurnaceTier tier : LavaFurnaceTier.values()) {
            FURNACE_TYPES.put(tier, IRecipeType.create(LavaInfusedRedux.MODID,
                    "lava_furnace_fuels_" + tier.name().toLowerCase(Locale.ROOT), LavaFuelRecipe.class));
        }
        for (final CrusherTier tier : CrusherTier.values()) {
            CRUSHER_TYPES.put(tier, IRecipeType.create(LavaInfusedRedux.MODID,
                    "lava_crusher_fuels_" + tier.name().toLowerCase(Locale.ROOT), LavaFuelRecipe.class));
        }
        for (final LavaInfuserTier tier : LavaInfuserTier.values()) {
            INFUSER_TYPES.put(tier, IRecipeType.create(LavaInfusedRedux.MODID,
                    "lava_infuser_fuels_" + tier.name().toLowerCase(Locale.ROOT), LavaFuelRecipe.class));
        }
    }

    private LavaJeiRecipeTypes() {}

    public static IRecipeType<LavaFuelRecipe> of(final LavaFurnaceTier tier) {
        return FURNACE_TYPES.get(tier);
    }

    public static IRecipeType<LavaFuelRecipe> crusherFuelOf(final CrusherTier tier) {
        return CRUSHER_TYPES.get(tier);
    }

    public static IRecipeType<LavaFuelRecipe> infuserFuelOf(final LavaInfuserTier tier) {
        return INFUSER_TYPES.get(tier);
    }
}
