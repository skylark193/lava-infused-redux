package com.skylark193.lava_infused_redux.fe;

import com.skylark193.lava_infused_redux.LavaInfusedRedux;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

/**
 * Registers the Forge Energy capability for every FE block entity in the mod —
 * generators, batteries and cables — sided (per {@link net.minecraft.core.Direction}),
 * so each block entity's per-face configuration decides what a neighbour sees
 * (generators/batteries: {@link EnergyIoMode}; cables: every face of a run shares that
 * run's {@link CableNetwork} buffer).
 *
 * <p>26.1 note: this is NeoForge's {@link Capabilities.Energy#BLOCK} — the live FE
 * capability, measured in FE and fully interoperable with other mods on 21.9+; the old
 * {@code IEnergyStorage}-based capability was deprecated for removal in 21.9.</p>
 */
public final class FeCapabilities {
    private FeCapabilities() {
    }

    /** Hook up from the mod constructor (mod bus, alongside the DeferredRegisters). */
    public static void registerOn(final IEventBus modEventBus) {
        modEventBus.addListener(FeCapabilities::register);
    }

    private static void register(final RegisterCapabilitiesEvent event) {
        for (final GeneratorTier tier : GeneratorTier.values()) {
            event.registerBlockEntity(Capabilities.Energy.BLOCK,
                    LavaInfusedRedux.generatorBlockEntityTypeFor(tier),
                    (entity, context) -> entity.getEnergyHandler(context));
        }
        for (final BatteryTier tier : BatteryTier.values()) {
            event.registerBlockEntity(Capabilities.Energy.BLOCK,
                    LavaInfusedRedux.batteryBlockEntityTypeFor(tier),
                    (entity, context) -> entity.getEnergyHandler(context));
        }
        for (final CableTier tier : CableTier.values()) {
            event.registerBlockEntity(Capabilities.Energy.BLOCK,
                    LavaInfusedRedux.cableBlockEntityTypeFor(tier),
                    (entity, context) -> entity.getEnergyHandler(context));
        }
    }
}
