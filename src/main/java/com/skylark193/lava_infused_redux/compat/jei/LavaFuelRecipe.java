package com.skylark193.lava_infused_redux.compat.jei;

import net.minecraft.world.item.ItemStack;

/**
 * One fuel item as consumed by a specific Lava-Infused machine tier (furnace or crusher):
 * the burn time it gets in that machine's kind (Lava-Infused Coal burns longer here than
 * vanilla's standard value, see {@code bonusFuel}), the value after the tier's speed and
 * the fuel-adjustment config, and the resulting items-per-fuel. Computed at JEI
 * registration time from the config; refresh with {@code /jei reload} after changing
 * machine speeds or the fuel-adjustment toggles.
 */
public record LavaFuelRecipe(ItemStack fuel, int baseBurnTicks, int adjustedBurnTicks,
                             double itemsPerFuel, boolean bonusFuel, int bonusSpeedPercent) {
}
