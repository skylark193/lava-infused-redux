package com.skylark193.lava_infused_redux.compat.jade;

import java.util.Optional;

import com.skylark193.lava_infused_redux.LavaInfusedRedux;
import com.skylark193.lava_infused_redux.crusher.CrusherBlock;
import com.skylark193.lava_infused_redux.crusher.CrusherBlockEntity;
import com.skylark193.lava_infused_redux.crusher.CrusherBlockEntity.CrusherStats;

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
 * Jade integration for the crushers: looking at any Lava-Infused Crusher shows its live
 * crushing speed and, while it has fuel burning, the number of items the current fuel can
 * still crush plus the remaining burn time. Mirrors {@link LavaFurnaceJadePlugin}.
 */
@WailaPlugin(LavaInfusedRedux.MODID)
public final class LavaCrusherJadePlugin implements IWailaPlugin {
    static final Identifier UID = Identifier.fromNamespaceAndPath(LavaInfusedRedux.MODID, "crusher");

    @Override
    public void register(final IWailaCommonRegistration registration) {
        registration.registerBlockDataProvider(LavaCrusherStatsProvider.INSTANCE, CrusherBlockEntity.class);
    }

    @Override
    public void registerClient(final IWailaClientRegistration registration) {
        registration.registerBlockComponent(LavaCrusherComponentProvider.INSTANCE, CrusherBlock.class);
    }

    static final class LavaCrusherStatsProvider implements StreamServerDataProvider<BlockAccessor, CrusherStats> {
        static final LavaCrusherStatsProvider INSTANCE = new LavaCrusherStatsProvider();

        @Override
        public CrusherStats streamData(final BlockAccessor accessor) {
            final CrusherBlockEntity crusher = (CrusherBlockEntity) accessor.getBlockEntity();
            return crusher.jadeStats();
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, CrusherStats> streamCodec() {
            return StreamCodec.composite(
                    ByteBufCodecs.VAR_INT, CrusherStats::speedPercent,
                    ByteBufCodecs.VAR_INT, CrusherStats::litTimeRemaining,
                    ByteBufCodecs.VAR_INT, CrusherStats::itemsLeft,
                    ByteBufCodecs.BOOL, CrusherStats::bonusFuelActive,
                    CrusherStats::new);
        }

        @Override
        public Identifier getUid() {
            return UID;
        }
    }

    static final class LavaCrusherComponentProvider implements IBlockComponentProvider {
        static final LavaCrusherComponentProvider INSTANCE = new LavaCrusherComponentProvider();

        @Override
        public void appendTooltip(final ITooltip tooltip, final BlockAccessor accessor,
                                  final IPluginConfig config) {
            final Optional<CrusherStats> stats = LavaCrusherStatsProvider.INSTANCE.decodeFromData(accessor);
            if (stats.isEmpty()) {
                return;
            }
            final CrusherStats crusher = stats.get();
            tooltip.add(Component.translatable("lava_infused_redux.jade.crusher.speed", crusher.speedPercent()));
            if (crusher.litTimeRemaining() > 0) {
                tooltip.add(Component.translatable("lava_infused_redux.jade.crusher.items_left", crusher.itemsLeft()));
                tooltip.add(Component.translatable("lava_infused_redux.jade.crusher.fuel_time",
                        crusher.litTimeRemaining() / 20));
            }
            if (crusher.bonusFuelActive()) {
                tooltip.add(Component.translatable("lava_infused_redux.jade.fuel_bonus"));
            }
        }

        @Override
        public Identifier getUid() {
            return UID;
        }
    }
}
