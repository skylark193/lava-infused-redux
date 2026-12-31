package com.skylark193.lava_infused_redux.compat.jade;

import java.util.Optional;

import com.skylark193.lava_infused_redux.LavaInfusedRedux;
import com.skylark193.lava_infused_redux.furnace.LavaFurnaceBlock;
import com.skylark193.lava_infused_redux.furnace.LavaFurnaceBlockEntity;
import com.skylark193.lava_infused_redux.furnace.LavaFurnaceBlockEntity.FurnaceStats;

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
 * Jade integration: looking at any Lava-Infused furnace shows its live smelting speed
 * and, while lit, the number of items its current fuel can still finish plus the
 * remaining burn time. Stats are pulled from the server block entity on demand.
 */
@WailaPlugin(LavaInfusedRedux.MODID)
public final class LavaFurnaceJadePlugin implements IWailaPlugin {
    static final Identifier UID = Identifier.fromNamespaceAndPath(LavaInfusedRedux.MODID, "furnace");

    @Override
    public void register(final IWailaCommonRegistration registration) {
        registration.registerBlockDataProvider(LavaFurnaceStatsProvider.INSTANCE, LavaFurnaceBlockEntity.class);
    }

    @Override
    public void registerClient(final IWailaClientRegistration registration) {
        registration.registerBlockComponent(LavaFurnaceComponentProvider.INSTANCE, LavaFurnaceBlock.class);
    }

    static final class LavaFurnaceStatsProvider implements StreamServerDataProvider<BlockAccessor, FurnaceStats> {
        static final LavaFurnaceStatsProvider INSTANCE = new LavaFurnaceStatsProvider();

        @Override
        public FurnaceStats streamData(final BlockAccessor accessor) {
            final LavaFurnaceBlockEntity furnace = (LavaFurnaceBlockEntity) accessor.getBlockEntity();
            return furnace.jadeStats();
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, FurnaceStats> streamCodec() {
            return StreamCodec.composite(
                    ByteBufCodecs.VAR_INT, FurnaceStats::speedPercent,
                    ByteBufCodecs.VAR_INT, FurnaceStats::litTimeRemaining,
                    ByteBufCodecs.VAR_INT, FurnaceStats::itemsLeft,
                    ByteBufCodecs.BOOL, FurnaceStats::bonusFuelActive,
                    FurnaceStats::new);
        }

        @Override
        public Identifier getUid() {
            return UID;
        }
    }

    static final class LavaFurnaceComponentProvider implements IBlockComponentProvider {
        static final LavaFurnaceComponentProvider INSTANCE = new LavaFurnaceComponentProvider();

        @Override
        public void appendTooltip(final ITooltip tooltip, final BlockAccessor accessor,
                                  final IPluginConfig config) {
            final Optional<FurnaceStats> stats = LavaFurnaceStatsProvider.INSTANCE.decodeFromData(accessor);
            if (stats.isEmpty()) {
                return;
            }
            final FurnaceStats furnace = stats.get();
            tooltip.add(net.minecraft.network.chat.Component
                    .translatable("lava_infused_redux.jade.speed", furnace.speedPercent()));
            if (furnace.litTimeRemaining() > 0) {
                tooltip.add(net.minecraft.network.chat.Component
                        .translatable("lava_infused_redux.jade.items_left", furnace.itemsLeft()));
                tooltip.add(net.minecraft.network.chat.Component
                        .translatable("lava_infused_redux.jade.fuel_time", furnace.litTimeRemaining() / 20));
            }
            if (furnace.bonusFuelActive()) {
                tooltip.add(net.minecraft.network.chat.Component
                        .translatable("lava_infused_redux.jade.fuel_bonus"));
            }
        }

        @Override
        public Identifier getUid() {
            return UID;
        }
    }
}
