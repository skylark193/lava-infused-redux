package com.skylark193.lava_infused_redux.fe;

import com.mojang.serialization.MapCodec;

import com.skylark193.lava_infused_redux.LavaInfusedRedux;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/**
 * A tiered Lava-Infused Battery block. Plain right-click opens the GUI (charge slot,
 * buffer bar, face buttons); a wrench in hand configures faces instead: right-click a
 * face (or left-click it — one hit, never mining) to cycle its energy role
 * (In / Out / In-Out / Off) like the generators, sneak right-click to break it instantly.
 * The 16-step {@link #CHARGE} property
 * carries the buffer fill so the lightning bolt on every side fills up bottom-to-top as
 * stored FE grows — a purely visual mirror of the block entity's buffer.
 */
public class BatteryBlock extends Block implements EntityBlock, WrenchServiceable {
    /** Fill stage of the internal FE buffer, 0 (empty) .. 15 (full). */
    public static final IntegerProperty CHARGE = IntegerProperty.create("charge", 0, 15);

    private static final MapCodec<BatteryBlock> CODEC =
            simpleCodec(props -> new BatteryBlock(BatteryTier.BASE, props));

    private final BatteryTier tier;

    public BatteryBlock(final BatteryTier tier, final BlockBehaviour.Properties properties) {
        super(properties);
        this.tier = tier;
        this.registerDefaultState(this.stateDefinition.any().setValue(CHARGE, 0));
    }

    public BatteryTier getTier() {
        return tier;
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(CHARGE);
    }

    @Override
    public BlockEntity newBlockEntity(final BlockPos pos, final BlockState state) {
        return new BatteryBlockEntity(LavaInfusedRedux.batteryBlockEntityTypeFor(tier),
                pos, state, tier);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(final Level level,
                                                                            final BlockState state,
                                                                            final BlockEntityType<T> type) {
        if (!(level instanceof ServerLevel)) {
            return null;
        }
        return (innerLevel, pos, blockState, entity) -> {
            if (entity instanceof BatteryBlockEntity battery) {
                BatteryBlockEntity.serverTick((ServerLevel) innerLevel, pos, blockState, battery);
            }
        };
    }

    @Override
    protected InteractionResult useItemOn(final ItemStack itemStack, final BlockState state,
                                          final Level level, final BlockPos pos, final Player player,
                                          final InteractionHand hand, final BlockHitResult hitResult) {
        if (!(level.getBlockEntity(pos) instanceof BatteryBlockEntity battery)) {
            return InteractionResult.PASS;
        }
        if (Wrenches.isWrench(itemStack)) {
            return WrenchInteractions.wrenchRightClick(this, level, pos, player, hitResult);
        }
        if (player.isSecondaryUseActive()) {
            return InteractionResult.PASS; // sneak + non-wrench: no config, vanilla placement rules apply
        }
        return openMenu(battery, level, pos, player);
    }

    @Override
    protected InteractionResult useWithoutItem(final BlockState state, final Level level,
                                               final BlockPos pos, final Player player,
                                               final BlockHitResult hitResult) {
        if (!(level.getBlockEntity(pos) instanceof BatteryBlockEntity battery)) {
            return InteractionResult.PASS;
        }
        if (player.isSecondaryUseActive()) {
            return InteractionResult.PASS;
        }
        return openMenu(battery, level, pos, player);
    }

    /** Opens the battery GUI (server side); the menu reads the block entity by position. */
    private static InteractionResult openMenu(final BatteryBlockEntity battery,
                                              final Level level, final BlockPos pos,
                                              final Player player) {
        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
            serverPlayer.openMenu(battery, buf -> buf.writeBlockPos(pos));
        }
        return level.isClientSide() ? InteractionResult.SUCCESS : InteractionResult.CONSUME;
    }

    /** Wrench configure action (right-click, or left-click via {@link WrenchInteractions}). */
    @Override
    public void wrenchConfigure(final Level level, final BlockPos pos, final Direction face,
                                final Player player) {
        if (level.isClientSide()
                || !(level.getBlockEntity(pos) instanceof BatteryBlockEntity battery)) {
            return;
        }
        final EnergyIoMode mode = battery.cycleIoMode(face);
        player.sendOverlayMessage(
                Component.translatable("lava_infused_redux.fe.io_set", mode.displayName()));
    }
}
