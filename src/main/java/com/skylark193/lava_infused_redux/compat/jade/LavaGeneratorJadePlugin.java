package com.skylark193.lava_infused_redux.compat.jade;

import java.util.Optional;

import com.skylark193.lava_infused_redux.LavaInfusedRedux;
import com.skylark193.lava_infused_redux.fe.EnergyIoMode;
import com.skylark193.lava_infused_redux.fe.GeneratorBlock;
import com.skylark193.lava_infused_redux.fe.GeneratorBlockEntity;
import com.skylark193.lava_infused_redux.fe.GeneratorBlockEntity.GeneratorStats;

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
 * Jade integration for the Forge Energy generators: looking at any tier shows the energy
 * in its internal buffer, the live generation and transfer rates (config-aware), and the
 * remaining burn time while fuel is lit. Mirrors {@link LavaInfuserJadePlugin}.
 */
@WailaPlugin(LavaInfusedRedux.MODID)
public final class LavaGeneratorJadePlugin implements IWailaPlugin {
    static final Identifier UID = Identifier.fromNamespaceAndPath(LavaInfusedRedux.MODID, "fe_generator");

    @Override
    public void register(final IWailaCommonRegistration registration) {
        registration.registerBlockDataProvider(GeneratorStatsProvider.INSTANCE, GeneratorBlockEntity.class);
    }

    @Override
    public void registerClient(final IWailaClientRegistration registration) {
        registration.registerBlockComponent(GeneratorComponentProvider.INSTANCE, GeneratorBlock.class);
    }

    static final class GeneratorStatsProvider implements StreamServerDataProvider<BlockAccessor, GeneratorStats> {
        static final GeneratorStatsProvider INSTANCE = new GeneratorStatsProvider();

        @Override
        public GeneratorStats streamData(final BlockAccessor accessor) {
            final GeneratorBlockEntity generator = (GeneratorBlockEntity) accessor.getBlockEntity();
            return generator.jadeStats();
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, GeneratorStats> streamCodec() {
            return StreamCodec.composite(
                    ByteBufCodecs.VAR_INT, GeneratorStats::energyStored,
                    ByteBufCodecs.VAR_INT, GeneratorStats::bufferCapacity,
                    ByteBufCodecs.VAR_INT, GeneratorStats::fePerTick,
                    ByteBufCodecs.VAR_INT, GeneratorStats::litTimeRemaining,
                    ByteBufCodecs.VAR_INT, GeneratorStats::transferFePerTick,
                    ByteBufCodecs.VAR_INT, GeneratorStats::ioPacked,
                    GeneratorStats::new);
        }

        @Override
        public Identifier getUid() {
            return UID;
        }
    }

    static final class GeneratorComponentProvider implements IBlockComponentProvider {
        static final GeneratorComponentProvider INSTANCE = new GeneratorComponentProvider();

        @Override
        public void appendTooltip(final ITooltip tooltip, final BlockAccessor accessor,
                                  final IPluginConfig config) {
            final Optional<GeneratorStats> stats = GeneratorStatsProvider.INSTANCE.decodeFromData(accessor);
            if (stats.isEmpty()) {
                return;
            }
            final GeneratorStats generator = stats.get();
            tooltip.add(Component.translatable("lava_infused_redux.jade.fe.stored",
                    generator.energyStored(), generator.bufferCapacity()));
            tooltip.add(Component.translatable("lava_infused_redux.jade.fe.generator.rate",
                    generator.fePerTick()));
            if (generator.litTimeRemaining() > 0) {
                tooltip.add(Component.translatable("lava_infused_redux.jade.fe.generator.burning",
                        generator.litTimeRemaining() / 20));
            }
            tooltip.add(Component.translatable("lava_infused_redux.jade.fe.transfer",
                    generator.transferFePerTick()));
            final var side = accessor.getSide();
            tooltip.add(Component.translatable("lava_infused_redux.jade.fe.face_mode",
                    Component.translatable("lava_infused_redux.fe.face." + side.getName()),
                    EnergyIoMode.fromPacked(generator.ioPacked(), side.ordinal()).displayName()));
        }

        @Override
        public Identifier getUid() {
            return UID;
        }
    }
}
