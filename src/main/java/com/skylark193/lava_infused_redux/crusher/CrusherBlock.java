package com.skylark193.lava_infused_redux.crusher;

import com.mojang.serialization.MapCodec;

import com.skylark193.lava_infused_redux.LavaInfusedRedux;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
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
 * A tiered Lava-Infused Crusher block. Not directional (the blender is always on top);
 * right-clicking opens the crushing GUI, hoppers push raw ore in from above (fuel from the
 * sides, dust out below), and only the mod's crushing recipes are ever consumed.
 */
public class CrusherBlock extends Block implements EntityBlock {
    /** True while the crusher is actually processing; drives the spinning vs static top. */
    public static final BooleanProperty RUNNING = BooleanProperty.create("running");

    // Structure/loot re-instantiation reconstructs the base tier, mirroring the furnace codec.
    private static final MapCodec<CrusherBlock> CODEC =
            simpleCodec(props -> new CrusherBlock(CrusherTier.BASE, props));

    private final CrusherTier tier;

    public CrusherBlock(final CrusherTier tier, final BlockBehaviour.Properties properties) {
        super(properties);
        this.tier = tier;
    }

    public CrusherTier getTier() {
        return tier;
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(RUNNING);
    }

    @Override
    public BlockEntity newBlockEntity(final BlockPos pos, final BlockState state) {
        return new CrusherBlockEntity(LavaInfusedRedux.crusherBlockEntityTypeFor(tier), pos, state, tier);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(final Level level,
                                                                            final BlockState state,
                                                                            final BlockEntityType<T> type) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return null;
        }
        return (innerLevel, pos, blockState, entity) -> {
            if (entity instanceof CrusherBlockEntity crusher) {
                CrusherBlockEntity.serverTick(serverLevel, pos, blockState, crusher);
            }
        };
    }

    @Override
    protected InteractionResult useWithoutItem(final BlockState state, final Level level,
                                               final BlockPos pos, final Player player,
                                               final BlockHitResult hitResult) {
        if (level.getBlockEntity(pos) instanceof CrusherBlockEntity blockEntity) {
            if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
                // pass the position so the client menu factory can bind to the block entity
                serverPlayer.openMenu(blockEntity, buf -> buf.writeBlockPos(pos));
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.FAIL;
    }
}
