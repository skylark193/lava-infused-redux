package com.skylark193.lava_infused_redux.machine;

import com.skylark193.lava_infused_redux.LavaInfusedRedux;
import com.skylark193.lava_infused_redux.material.LavaInfusedMaterial;

import net.minecraft.world.item.ItemStack;

/**
 * Shared Lava-Infused Coal fuel bonuses for this mod's machines (furnaces and crushers).
 *
 * <p>Vanilla-burn-time behaviour of Lava-Infused Coal (12 smelting items = 2400 ticks)
 * comes from the NeoForge {@code neoforge:furnace_fuels} data map. On top of that, our
 * machines recognise the fuel directly and grant: a longer burn ({@value #BONUS_BURN_TICKS}
 * ticks = 16 smelting items), a {@value #SPEED_BONUS_PERCENT}% speed bonus while the
 * current fuel cycle burns it, and a {@value #DOUBLE_OUTPUT_CHANCE} chance per finished
 * recipe to also fill the machine's bonus output slot.</p>
 */
public final class MachineBonus {
    /** Burn time of Lava-Infused Coal inside this mod's machines (16 smelting items). */
    public static final int BONUS_BURN_TICKS = 3200;
    /** Extra speed percent while the current fuel cycle burns Lava-Infused Coal. */
    public static final int SPEED_BONUS_PERCENT = 25;
    /** Chance a finished recipe also drops its output into the bonus slot. */
    public static final double DOUBLE_OUTPUT_CHANCE = 0.10;

    private MachineBonus() {
    }

    public static boolean isBonusFuel(final ItemStack stack) {
        return !stack.isEmpty() && stack.is(LavaInfusedRedux.itemFor(LavaInfusedMaterial.COAL).get());
    }
}
