package com.skylark193.lava_infused_redux.compat.jade;

import java.util.Optional;

import com.skylark193.lava_infused_redux.LavaInfusedRedux;
import com.skylark193.lava_infused_redux.fe.CableTransferMode;
import com.skylark193.lava_infused_redux.fe.EnergyCableBlock;
import com.skylark193.lava_infused_redux.fe.EnergyCableBlockEntity;
import com.skylark193.lava_infused_redux.fe.EnergyCableBlockEntity.CableStats;

import net.minecraft.network.chat.Component;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.ITooltip;
import snownee.jade.api.StreamServerDataProvider;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;

/**
 * Jade integration for the Forge Energy cables: looking at any tier shows its live
 * per-tick transfer budget (config-aware) and the current transfer mode (First Found,
 * Round-Robin or Random Fill). Mirrors {@link LavaInfuserJadePlugin}.
 */
@WailaPlugin(LavaInfusedRedux.MODID)
public final class EnergyCableJadePlugin implements IWailaPlugin {
    static final Identifier UID = Identifier.fromNamespaceAndPath(LavaInfusedRedux.MODID, "fe_cable");

    @Override
    public void register(final IWailaCommonRegistration registration) {
        registration.registerBlockDataProvider(CableStatsProvider.INSTANCE, EnergyCableBlockEntity.class);
    }

    @Override
    public void registerClient(final IWailaClientRegistration registration) {
        registration.registerBlockComponent(CableComponentProvider.INSTANCE, EnergyCableBlock.class);
    }

    static final class CableStatsProvider implements StreamServerDataProvider<BlockAccessor, CableStats> {
        static final CableStatsProvider INSTANCE = new CableStatsProvider();

        @Override
        public CableStats streamData(final BlockAccessor accessor) {
            final EnergyCableBlockEntity cable = (EnergyCableBlockEntity) accessor.getBlockEntity();
            return cable.jadeStats();
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, CableStats> streamCodec() {
            return StreamCodec.composite(
                    ByteBufCodecs.VAR_INT, CableStats::transferFePerTick,
                    ByteBufCodecs.VAR_INT, CableStats::transferModeOrdinal,
                    ByteBufCodecs.VAR_INT, CableStats::networkStored,
                    ByteBufCodecs.VAR_INT, CableStats::networkCapacity,
                    CableStats::new);
        }

        @Override
        public Identifier getUid() {
            return UID;
        }
    }

    static final class CableComponentProvider implements IBlockComponentProvider {
        static final CableComponentProvider INSTANCE = new CableComponentProvider();

        @Override
        public void appendTooltip(final ITooltip tooltip, final BlockAccessor accessor,
                                  final IPluginConfig config) {
            final Optional<CableStats> stats = CableStatsProvider.INSTANCE.decodeFromData(accessor);
            if (stats.isEmpty()) {
                return;
            }
            final CableStats cable = stats.get();
            final CableTransferMode[] modes = CableTransferMode.values();
            final int ordinal = cable.transferModeOrdinal();
            final CableTransferMode mode = ordinal >= 0 && ordinal < modes.length
                    ? modes[ordinal] : modes[0];
            tooltip.add(Component.translatable("lava_infused_redux.jade.fe.transfer",
                    cable.transferFePerTick()));
            tooltip.add(Component.translatable("lava_infused_redux.jade.fe.cable.mode",
                    mode.displayName()));
            tooltip.add(Component.translatable("lava_infused_redux.jade.fe.cable.network",
                    cable.networkStored(), cable.networkCapacity()));
        }

        @Override
        public Identifier getUid() {
            return UID;
        }
    }
}
