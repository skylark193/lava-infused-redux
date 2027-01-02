package com.skylark193.lava_infused_redux.fe;

import com.mojang.serialization.Codec;

import com.skylark193.lava_infused_redux.LavaInfusedRedux;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Data components that let the FE machines travel with their state: a broken generator or
 * battery drops a block carrying its stored FE and its six-face {@link EnergyIoMode}
 * config, and placing that drop restores both — the vanilla carry-implicit-components
 * path used by shulker boxes and decorated pots (block entity
 * {@code collectImplicitComponents} → loot {@code copy_components} →
 * {@code BlockItem#place} → {@code applyImplicitComponents}).
 *
 * <p>Deliberately only these two: fuel stacks and charge-slot items never ride on the
 * drop (they spill on break), so no dupe is possible. Machine timers and container
 * contents stay out of the components.</p>
 */
public final class FeDataComponents {
    public static final DeferredRegister.DataComponents DATA_COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE,
                    LavaInfusedRedux.MODID);

    /** Forge Energy stored when the machine is carried as an item (FE, ≥ 0). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> FE_ENERGY =
            DATA_COMPONENTS.registerComponentType("fe_energy", builder -> builder
                    .persistent(Codec.intRange(0, Integer.MAX_VALUE))
                    .networkSynchronized(ByteBufCodecs.VAR_INT));

    /** Six 2-bit {@link EnergyIoMode} ordinals packed into one int (see packIo). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> FE_IO =
            DATA_COMPONENTS.registerComponentType("fe_io", builder -> builder
                    .persistent(Codec.intRange(0, 0x0FFF))
                    .networkSynchronized(ByteBufCodecs.VAR_INT));

    /**
     * The Lava-Infused Drill's FE tank: energy carried by the item itself, in FE
     * (0..DrillItem.CAPACITY_FE). The drill's own {@code mineBlock} drains it and the
     * standard item energy capability (see FeCapabilities) refills it — the battery GUI's
     * charge slot included — so the value rides drops, the player inventory, the crafting
     * grid and the GUI for free.
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> DRILL_ENERGY =
            DATA_COMPONENTS.registerComponentType("drill_energy", builder -> builder
                    .persistent(Codec.intRange(0,
                            com.skylark193.lava_infused_redux.drill.DrillItem.CAPACITY_FE))
                    .networkSynchronized(ByteBufCodecs.VAR_INT));

    private FeDataComponents() {
    }
}
