package com.skylark193.lava_infused_redux.compat.jade;

import java.util.Optional;

import com.skylark193.lava_infused_redux.LavaInfusedRedux;
import com.skylark193.lava_infused_redux.fe.BatteryBlock;
import com.skylark193.lava_infused_redux.fe.BatteryBlockEntity;
import com.skylark193.lava_infused_redux.fe.BatteryBlockEntity.BatteryStats;
import com.skylark193.lava_infused_redux.fe.EnergyIoMode;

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
 * Jade integration for the Forge Energy batteries: looking at any tier shows the stored
 * energy and capacity, the live transfer rate (config-aware), and how many of the six
 * faces are set to input/output/off. Mirrors {@link LavaInfuserJadePlugin}.
 */
@WailaPlugin(LavaInfusedRedux.MODID)
public final class LavaBatteryJadePlugin implements IWailaPlugin {
    static final Identifier UID = Identifier.fromNamespaceAndPath(LavaInfusedRedux.MODID, "fe_battery");

    @Override
    public void register(final IWailaCommonRegistration registration) {
        registration.registerBlockDataProvider(BatteryStatsProvider.INSTANCE, BatteryBlockEntity.class);
    }

    @Override
    public void registerClient(final IWailaClientRegistration registration) {
        registration.registerBlockComponent(BatteryComponentProvider.INSTANCE, BatteryBlock.class);
    }

    static final class BatteryStatsProvider implements StreamServerDataProvider<BlockAccessor, BatteryStats> {
        static final BatteryStatsProvider INSTANCE = new BatteryStatsProvider();

        @Override
        public BatteryStats streamData(final BlockAccessor accessor) {
            final BatteryBlockEntity battery = (BatteryBlockEntity) accessor.getBlockEntity();
            return battery.jadeStats();
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, BatteryStats> streamCodec() {
            return StreamCodec.composite(
                    ByteBufCodecs.VAR_INT, BatteryStats::energyStored,
                    ByteBufCodecs.VAR_INT, BatteryStats::capacity,
                    ByteBufCodecs.VAR_INT, BatteryStats::transferFePerTick,
                    ByteBufCodecs.VAR_INT, BatteryStats::ioPacked,
                    BatteryStats::new);
        }

        @Override
        public Identifier getUid() {
            return UID;
        }
    }

    static final class BatteryComponentProvider implements IBlockComponentProvider {
        static final BatteryComponentProvider INSTANCE = new BatteryComponentProvider();

        @Override
        public void appendTooltip(final ITooltip tooltip, final BlockAccessor accessor,
                                  final IPluginConfig config) {
            final Optional<BatteryStats> stats = BatteryStatsProvider.INSTANCE.decodeFromData(accessor);
            if (stats.isEmpty()) {
                return;
            }
            final BatteryStats battery = stats.get();
            tooltip.add(Component.translatable("lava_infused_redux.jade.fe.stored",
                    battery.energyStored(), battery.capacity()));
            tooltip.add(Component.translatable("lava_infused_redux.jade.fe.transfer",
                    battery.transferFePerTick()));
            final var side = accessor.getSide();
            tooltip.add(Component.translatable("lava_infused_redux.jade.fe.face_mode",
                    Component.translatable("lava_infused_redux.fe.face." + side.getName()),
                    EnergyIoMode.fromPacked(battery.ioPacked(), side.ordinal()).displayName()));
            int inputs = 0;
            int outputs = 0;
            int inOut = 0;
            int off = 0;
            for (int face = 0; face < 6; face++) {
                switch (EnergyIoMode.fromPacked(battery.ioPacked(), face)) {
                    case INPUT -> inputs++;
                    case OUTPUT -> outputs++;
                    case IN_OUT -> inOut++;
                    case OFF -> off++;
                }
            }
            tooltip.add(Component.translatable("lava_infused_redux.jade.fe.battery.sides",
                    inputs, outputs, inOut, off));
        }

        @Override
        public Identifier getUid() {
            return UID;
        }
    }
}
