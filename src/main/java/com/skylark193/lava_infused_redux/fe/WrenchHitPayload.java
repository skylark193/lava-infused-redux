package com.skylark193.lava_infused_redux.fe;

import com.skylark193.lava_infused_redux.LavaInfusedRedux;

import io.netty.buffer.ByteBuf;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * Serverbound "I left-clicked this FE block face with a wrench" notice. The client-side
 * {@link WrenchInteractions} handler cancels the click (so no mining starts in either
 * game mode and no destroy packet is sent), which also means the server never sees the
 * click — this payload is how the server learns about it.
 */
public record WrenchHitPayload(BlockPos pos, Direction face) implements CustomPacketPayload {
    public static final Type<WrenchHitPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(LavaInfusedRedux.MODID, "wrench_hit"));

    public static final StreamCodec<ByteBuf, WrenchHitPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, WrenchHitPayload::pos,
            ByteBufCodecs.VAR_INT, p -> p.face().ordinal(),
            (pos, faceOrdinal) -> new WrenchHitPayload(pos, Direction.values()[faceOrdinal]));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
