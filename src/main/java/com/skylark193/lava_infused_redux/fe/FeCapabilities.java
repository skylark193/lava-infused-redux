package com.skylark193.lava_infused_redux.fe;

import com.skylark193.lava_infused_redux.LavaInfusedRedux;
import com.skylark193.lava_infused_redux.drill.DrillItem;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.energy.ItemAccessEnergyHandler;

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

        // The Lava-Infused Drill: FE lives on the item itself (the drill_energy data
        // component), exposed through NeoForge's standard item energy handler — so any
        // FE source, ours or another mod's, can refill it, and the battery GUI's charge
        // slot picks it up through isChargeable with no drill-specific wiring.
        // The handler must bind the QUERY CONTEXT (the caller's live ItemAccess), not a
        // forStack of the passed stack: providers receive a stack COPY (ItemResource
        // .toStack), and binding the copy sends every transactional write into it and
        // drops it — containers (the battery charge slot) and the player's held drill
        // would never see the change. Binding the context routes commits through the
        // caller's own access, which patches the live stack on the root commit.
        event.registerItem(Capabilities.Energy.ITEM,
                (stack, context) -> new ItemAccessEnergyHandler(
                        context != null ? context : ItemAccess.forStack(stack),
                        FeDataComponents.DRILL_ENERGY.get(), DrillItem.CAPACITY_FE),
                LavaInfusedRedux.LAVA_DRILL.get());
    }
}
