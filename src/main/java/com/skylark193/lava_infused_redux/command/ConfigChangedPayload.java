package com.skylark193.lava_infused_redux.command;

import java.util.ArrayList;
import java.util.List;

import com.skylark193.lava_infused_redux.Config;
import com.skylark193.lava_infused_redux.LavaInfusedRedux;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Pushes changed config values from the server to every client, so a
 * {@code /lavaconfig set}/{@code reset} lands on client-side reads (GUIs, Jade
 * tooltips) immediately — NeoForge only re-syncs whole config files at login.
 * Values travel as their {@code String.valueOf} form and are re-parsed against the
 * same typed {@link Config.CommandOption} registry the command itself drives; the
 * client updates its in-memory spec and never writes its config file.
 */
public record ConfigChangedPayload(List<String> paths, List<String> values) implements CustomPacketPayload {
    public static final Type<ConfigChangedPayload> TYPE =
            new Type<>(LavaInfusedRedux.id("config_changed"));

    public static final StreamCodec<ByteBuf, ConfigChangedPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.collection(ArrayList::new, ByteBufCodecs.stringUtf8(128)), ConfigChangedPayload::paths,
            ByteBufCodecs.collection(ArrayList::new, ByteBufCodecs.stringUtf8(32)), ConfigChangedPayload::values,
            ConfigChangedPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    /** Client handler: apply each pushed value to the local spec (no file save). */
    static void handle(final ConfigChangedPayload payload, final IPayloadContext context) {
        context.enqueueWork(() -> {
            for (int i = 0; i < payload.paths().size() && i < payload.values().size(); i++) {
                final Config.CommandOption<?> option = Config.findOption(payload.paths().get(i));
                if (option != null) {
                    ModCommands.applyParsedValue(option.value(), payload.values().get(i));
                }
            }
        });
    }
}
