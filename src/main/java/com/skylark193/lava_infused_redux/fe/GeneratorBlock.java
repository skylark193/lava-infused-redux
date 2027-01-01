package com.skylark193.lava_infused_redux.fe;

import com.mojang.serialization.MapCodec;

import com.skylark193.lava_infused_redux.LavaInfusedRedux;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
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
 * each face's energy role (INPUT/OUTPUT/OFF) is configured in-world — sneak right-click a
 * face (any item, or empty-handed) to cycle it; the new mode shows in the action bar and
 * in Jade. Plain right-click with any furnace fuel feeds the generator directly (hoppers
 * work too). While burning, the block's {@link #ACTIVE} property drives the pulsing
 * lightning-bolt top texture.
 */
public class GeneratorBlock extends Block implements EntityBlock {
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

    /** Sneak right-click (with an item) cycles the clicked face's energy mode. */
    @Override
    protected InteractionResult useItemOn(final ItemStack itemStack, final BlockState state,
                                          final Level level, final BlockPos pos, final Player player,
                                          final InteractionHand hand, final BlockHitResult hitResult) {
        if (!(level.getBlockEntity(pos) instanceof GeneratorBlockEntity generator)) {
            return InteractionResult.PASS;
        }
        if (player.isSecondaryUseActive()) {
            cycleFace(generator, level, pos, player, hitResult);
            return level.isClientSide() ? InteractionResult.SUCCESS : InteractionResult.CONSUME;
        }
        if (GeneratorBlockEntity.isFuel(level, itemStack)) {
            if (!level.isClientSide() && generator.insertFuel(itemStack)) {
                level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.7F,
                        0.6F + level.getRandom().nextFloat() * 0.2F);
            }
            return level.isClientSide() ? InteractionResult.SUCCESS : InteractionResult.CONSUME;
        }
        return InteractionResult.PASS;
    }

    /** Empty-handed sneak right-click cycles the clicked face too. */
    @Override
    protected InteractionResult useWithoutItem(final BlockState state, final Level level,
                                               final BlockPos pos, final Player player,
                                               final BlockHitResult hitResult) {
        if (player.isSecondaryUseActive()
                && level.getBlockEntity(pos) instanceof GeneratorBlockEntity generator) {
            cycleFace(generator, level, pos, player, hitResult);
            return level.isClientSide() ? InteractionResult.SUCCESS : InteractionResult.CONSUME;
        }
        return InteractionResult.PASS;
    }

    private static void cycleFace(final GeneratorBlockEntity generator, final Level level,
                                  final BlockPos pos, final Player player,
                                  final BlockHitResult hitResult) {
        if (level.isClientSide()) {
            return;
        }
        final EnergyIoMode mode = generator.cycleIoMode(hitResult.getDirection());
        player.sendOverlayMessage(
                Component.translatable("lava_infused_redux.fe.io_set", mode.displayName()));
    }
}
