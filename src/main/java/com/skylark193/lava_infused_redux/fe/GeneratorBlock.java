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
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/**
 * A tiered Lava-Infused Generator block. Not directional: every face is symmetric, and
 * each face's energy role (Out / Off — generators never accept energy) is configured from the GUI's
 * face buttons or in-world with a wrench: right-click a face (or left-click it — one hit,
 * never mining) to cycle it, sneak right-click to break the block instantly; the new mode
 * shows in the action bar and in Jade. Plain right-click opens the
 * GUI, which holds the fuel slot, the buffer bar and the face buttons; hoppers can feed
 * fuel from any side too. While burning, the block's {@link #ACTIVE} property drives the
 * pulsing lightning-bolt top texture.
 */
public class GeneratorBlock extends Block implements EntityBlock, WrenchServiceable {
    /** True while fuel is burning; swaps the top to the animated, charged bolt. */
    public static final BooleanProperty ACTIVE = BooleanProperty.create("active");

    private static final MapCodec<GeneratorBlock> CODEC =
            simpleCodec(props -> new GeneratorBlock(GeneratorTier.BASE, props));

    private final GeneratorTier tier;

    public GeneratorBlock(final GeneratorTier tier, final BlockBehaviour.Properties properties) {
        super(properties);
        this.tier = tier;
        this.registerDefaultState(this.stateDefinition.any().setValue(ACTIVE, false));
    }

    public GeneratorTier getTier() {
        return tier;
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(ACTIVE);
    }

    @Override
    public BlockEntity newBlockEntity(final BlockPos pos, final BlockState state) {
        return new GeneratorBlockEntity(LavaInfusedRedux.generatorBlockEntityTypeFor(tier),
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
            if (entity instanceof GeneratorBlockEntity generator) {
                GeneratorBlockEntity.serverTick((ServerLevel) innerLevel, pos, blockState, generator);
            }
        };
    }

    /** Wrench right-click configures/breaks; other items open the GUI (no sneak cycling). */
    @Override
    protected InteractionResult useItemOn(final ItemStack itemStack, final BlockState state,
                                          final Level level, final BlockPos pos, final Player player,
                                          final InteractionHand hand, final BlockHitResult hitResult) {
        if (!(level.getBlockEntity(pos) instanceof GeneratorBlockEntity generator)) {
            return InteractionResult.PASS;
        }
        if (Wrenches.isWrench(itemStack)) {
            return WrenchInteractions.wrenchRightClick(this, level, pos, player, hitResult);
        }
        if (player.isSecondaryUseActive()) {
            return InteractionResult.PASS; // sneak + non-wrench: no config, vanilla placement rules apply
        }
        return openMenu(generator, level, pos, player);
    }

    /** Plain right-click opens the GUI; sneak right-click no longer configures faces. */
    @Override
    protected InteractionResult useWithoutItem(final BlockState state, final Level level,
                                               final BlockPos pos, final Player player,
                                               final BlockHitResult hitResult) {
        if (!(level.getBlockEntity(pos) instanceof GeneratorBlockEntity generator)) {
            return InteractionResult.PASS;
        }
        if (player.isSecondaryUseActive()) {
            return InteractionResult.PASS;
        }
        return openMenu(generator, level, pos, player);
    }

    /** Opens the generator GUI (server side); the menu reads the block entity by position. */
    private static InteractionResult openMenu(final GeneratorBlockEntity generator,
                                              final Level level, final BlockPos pos,
                                              final Player player) {
        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
            serverPlayer.openMenu(generator, buf -> buf.writeBlockPos(pos));
        }
        return level.isClientSide() ? InteractionResult.SUCCESS : InteractionResult.CONSUME;
    }

    /** Wrench configure action (right-click, or left-click via {@link WrenchInteractions}). */
    @Override
    public void wrenchConfigure(final Level level, final BlockPos pos, final Direction face,
                                final Player player) {
        if (level.isClientSide()
                || !(level.getBlockEntity(pos) instanceof GeneratorBlockEntity generator)) {
            return;
        }
        final EnergyIoMode mode = generator.cycleIoMode(face);
        player.sendOverlayMessage(
                Component.translatable("lava_infused_redux.fe.io_set", mode.displayName()));
    }
}
