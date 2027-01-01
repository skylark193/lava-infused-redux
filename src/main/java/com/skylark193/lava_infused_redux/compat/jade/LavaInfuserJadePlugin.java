package com.skylark193.lava_infused_redux.compat.jade;

import java.util.Optional;

import com.skylark193.lava_infused_redux.LavaInfusedRedux;
import com.skylark193.lava_infused_redux.infuser.LavaInfuserBlock;
import com.skylark193.lava_infused_redux.infuser.LavaInfuserBlockEntity;
import com.skylark193.lava_infused_redux.infuser.LavaInfuserBlockEntity.InfuserStats;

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
 * Jade integration for the Lava-Infusers: looking at any tier shows its live infusing
 * speed and, while it has fuel burning, the number of items the current fuel can still
 * infuse plus the remaining burn time. Mirrors {@link LavaFurnaceJadePlugin} and
 * {@link LavaCrusherJadePlugin}.
 */
@WailaPlugin(LavaInfusedRedux.MODID)
public final class LavaInfuserJadePlugin implements IWailaPlugin {
    static final Identifier UID = Identifier.fromNamespaceAndPath(LavaInfusedRedux.MODID, "infuser");

    @Override
    public void register(final IWailaCommonRegistration registration) {
        registration.registerBlockDataProvider(LavaInfuserStatsProvider.INSTANCE, LavaInfuserBlockEntity.class);
    }

    @Override
    public void registerClient(final IWailaClientRegistration registration) {
        registration.registerBlockComponent(LavaInfuserComponentProvider.INSTANCE, LavaInfuserBlock.class);
    }

    static final class LavaInfuserStatsProvider implements StreamServerDataProvider<BlockAccessor, InfuserStats> {
        static final LavaInfuserStatsProvider INSTANCE = new LavaInfuserStatsProvider();

        @Override
        public InfuserStats streamData(final BlockAccessor accessor) {
            final LavaInfuserBlockEntity infuser = (LavaInfuserBlockEntity) accessor.getBlockEntity();
            return infuser.jadeStats();
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, InfuserStats> streamCodec() {
            return StreamCodec.composite(
                    ByteBufCodecs.VAR_INT, InfuserStats::speedPercent,
                    ByteBufCodecs.VAR_INT, InfuserStats::litTimeRemaining,
                    ByteBufCodecs.VAR_INT, InfuserStats::itemsLeft,
                    ByteBufCodecs.BOOL, InfuserStats::bonusFuelActive,
                    InfuserStats::new);
        }

        @Override
        public Identifier getUid() {
            return UID;
        }
    }

    static final class LavaInfuserComponentProvider implements IBlockComponentProvider {
        static final LavaInfuserComponentProvider INSTANCE = new LavaInfuserComponentProvider();

        @Override
        public void appendTooltip(final ITooltip tooltip, final BlockAccessor accessor,
                                  final IPluginConfig config) {
            final Optional<InfuserStats> stats = LavaInfuserStatsProvider.INSTANCE.decodeFromData(accessor);
            if (stats.isEmpty()) {
                return;
            }
            final InfuserStats infuser = stats.get();
            tooltip.add(Component.translatable("lava_infused_redux.jade.infuser.speed", infuser.speedPercent()));
            if (infuser.litTimeRemaining() > 0) {
                tooltip.add(Component.translatable("lava_infused_redux.jade.infuser.items_left",
                        infuser.itemsLeft()));
                tooltip.add(Component.translatable("lava_infused_redux.jade.infuser.fuel_time",
                        infuser.litTimeRemaining() / 20));
            }
            if (infuser.bonusFuelActive()) {
                tooltip.add(Component.translatable("lava_infused_redux.jade.fuel_bonus"));
            }
        }

        @Override
        public Identifier getUid() {
            return UID;
        }
    }
}
