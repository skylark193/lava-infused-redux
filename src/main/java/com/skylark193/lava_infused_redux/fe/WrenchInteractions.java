package com.skylark193.lava_infused_redux.fe;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.ServerPayloadContext;

/**
 * The wrench's three interactions with FE machines and cables (see {@link Wrenches} for
 * which items count as a wrench):
 *
 * <ul>
 * <li><b>Right-click</b> a machine/cable face: cycle that face's mode — an
 * {@link EnergyIoMode} on generators/batteries, the whole run's {@link CableTransferMode}
 * on cables. This replaces the old sneak right-click, which could be tripped by accident
 * while walking around a build crouched.</li>
 * <li><b>Sneak right-click</b>: instantly break the block, drops and all (the machine's
 * stored FE and face config ride the drop as usual, and a broken cable re-forms its
 * run).</li>
 * <li><b>Left-click</b> a machine face (single hit, never mining): cycle that face's mode
 * too. The click is cancelled client- and server-side so a wrench never mines its own
 * machinery — in either game mode — and a small serverbound {@link WrenchHitPayload}
 * carries the hit to the server (a cancelled left click sends no destroy packet, so the
 * server would otherwise never learn about it).</li>
 * </ul>
 */
public final class WrenchInteractions {
    private WrenchInteractions() {
    }

    /**
     * The wrench right-click flow, shared by every {@link WrenchServiceable} block:
     * sneak → instant break, otherwise → configure the hit face.
     */
    public static InteractionResult wrenchRightClick(final WrenchServiceable block,
                                                     final Level level, final BlockPos pos,
                                                     final Player player,
                                                     final BlockHitResult hitResult) {
        if (player.isSecondaryUseActive()) {
            if (!level.isClientSide()) {
                level.destroyBlock(pos, true, player);
            }
            return level.isClientSide() ? InteractionResult.SUCCESS : InteractionResult.CONSUME;
        }
        if (!level.isClientSide()) {
            block.wrenchConfigure(level, pos, hitResult.getDirection(), player);
        }
        return level.isClientSide() ? InteractionResult.SUCCESS : InteractionResult.CONSUME;
    }

    /** Hook up from the mod constructor (game bus listener). */
    public static void registerEventHooks(final net.neoforged.bus.api.IEventBus gameBus) {
        gameBus.addListener(WrenchInteractions::onLeftClickBlock);
    }

    /** Hook up the serverbound payload (mod bus listener). */
    public static void registerPayloads(final RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(
                WrenchHitPayload.TYPE, WrenchHitPayload.STREAM_CODEC,
                WrenchInteractions::handleWrenchHit);
    }

    /**
     * Left-click guard + reader: any wrench click on an FE machine/cable is swallowed (no
     * mining starts, survival or creative, and the held-mine repeat never fires), and a
     * machine's face cycles from the click. The client sends {@link WrenchHitPayload}
     * because cancelling also suppresses the destroy packet the server would ride.
     */
    private static void onLeftClickBlock(final PlayerInteractEvent.LeftClickBlock event) {
        final Level level = event.getLevel();
        final BlockState state = level.getBlockState(event.getPos());
        if (!(state.getBlock() instanceof WrenchServiceable)) {
            return;
        }
        if (!Wrenches.isWrench(event.getItemStack())) {
            return;
        }
        final var action = event.getAction();
        if (action != PlayerInteractEvent.LeftClickBlock.Action.START
                && action != PlayerInteractEvent.LeftClickBlock.Action.CLIENT_HOLD) {
            return;
        }
        event.setCanceled(true);
        if (level.isClientSide() && action == PlayerInteractEvent.LeftClickBlock.Action.START) {
            final var connection = Minecraft.getInstance().getConnection();
            if (connection != null) {
                connection.send(new WrenchHitPayload(event.getPos(), event.getFace()));
            }
        }
    }

    /** Server side of {@link WrenchHitPayload}: range-check, then cycle the hit face. */
    private static void handleWrenchHit(final WrenchHitPayload payload,
                                        final net.neoforged.neoforge.network.handling.IPayloadContext context) {
        ((ServerPayloadContext) context).enqueueWork(() -> {
            final ServerPlayer player = ((ServerPayloadContext) context).player();
            final ServerLevel level = player.level();
            // the client is untrusted: re-check reach and that the target is still ours
            if (!player.isWithinBlockInteractionRange(payload.pos(), 1.0)) {
                return;
            }
            if (level.getBlockState(payload.pos()).getBlock() instanceof WrenchServiceable block) {
                block.wrenchConfigure(level, payload.pos(), payload.face(), player);
            }
        });
    }
}
