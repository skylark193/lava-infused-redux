package com.skylark193.lava_infused_redux.machine;

import com.skylark193.lava_infused_redux.LavaInfusedRedux;
import com.skylark193.lava_infused_redux.material.LavaInfusedMaterial;

import net.minecraft.world.item.ItemStack;

/**
 * Lava-Infused Coal bonus defaults for this mod's machines (furnaces, crushers and
 * infusers). These constants are only the defaults: every bonus value is a live per
 * family config option — {@code *CoalBonusBurnTicks}, {@code *CoalBonusSpeedPercent}
 * and {@code *CoalBonusOutputChancePercent} in {@code Config} — read by the block
 * entities, the machine GUIs and JEI, and editable in chat with
 * {@code /lavaconfig furnaces.furnaceCoalBonusSpeedPercent 40} (and friends).
 *
 * <p>Vanilla-burn-time behaviour of Lava-Infused Coal (12 smelting items = 2400 ticks)
 * comes from the NeoForge {@code neoforge:furnace_fuels} data map. On top of that, our
 * machines recognise the fuel directly and grant: a longer burn (default
 * {@value #DEFAULT_BONUS_BURN_TICKS} ticks = 16 smelting items), an extra speed bonus
 * (default {@value #DEFAULT_SPEED_BONUS_PERCENT}%) while the current fuel cycle burns
 * it, and a chance (default {@value #DEFAULT_DOUBLE_OUTPUT_CHANCE}) per finished
 * recipe to also fill the machine's bonus output slot.</p>
 */
public final class MachineBonus {
    /** Default burn time of Lava-Infused Coal inside this mod's machines (16 smelting items). */
    public static final int DEFAULT_BONUS_BURN_TICKS = 3200;
    /** Default extra speed percent while the current fuel cycle burns Lava-Infused Coal. */
    public static final int DEFAULT_SPEED_BONUS_PERCENT = 25;
    /** Default chance a finished recipe also drops its output into the bonus slot. */
    public static final double DEFAULT_DOUBLE_OUTPUT_CHANCE = 0.10;

    private MachineBonus() {
    }

    public static boolean isBonusFuel(final ItemStack stack) {
        return !stack.isEmpty() && stack.is(LavaInfusedRedux.itemFor(LavaInfusedMaterial.COAL).get());
    }
}
