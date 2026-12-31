package com.skylark193.lava_infused_redux.compat.jei;

import net.minecraft.world.item.ItemStack;

/**
 * One fuel item as consumed by a specific Lava-Infused furnace tier: the vanilla burn
 * time plus the values that tier will actually get with the current config. Computed at
 * JEI registration time from the config; refresh with {@code /jei reload} after changing
 * furnace speeds or the fuel-adjustment toggle.
 */
public record LavaFuelRecipe(ItemStack fuel, int tierSpeedPercent, int baseBurnTicks,
                             int adjustedBurnTicks, double itemsPerFuel) {
}
