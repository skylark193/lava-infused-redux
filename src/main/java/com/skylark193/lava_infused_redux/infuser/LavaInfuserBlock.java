package com.skylark193.lava_infused_redux.infuser;

import com.mojang.serialization.MapCodec;

import com.skylark193.lava_infused_redux.LavaInfusedRedux;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.util.RandomSource;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * A tiered Lava-Infuser block. Vanilla-furnace-compatible shell (facing, comparator
 * support, light-when-lit via the copied furnace properties, hopper interactions through
 * the block entity); the infusing-only logic lives in {@link LavaInfuserBlockEntity}.
 */
public final class LavaInfuserBlock extends AbstractFurnaceBlock {
    // Structure/loot re-instantiation reconstructs the base tier; nothing in this mod's
    // generated content places infusers into structures, mirroring vanilla's simpleCodec.
    private static final MapCodec<LavaInfuserBlock> CODEC =
            simpleCodec(props -> new LavaInfuserBlock(LavaInfuserTier.BASE, props));

    private final LavaInfuserTier tier;

    public LavaInfuserBlock(final LavaInfuserTier tier, final BlockBehaviour.Properties properties) {
        super(properties);
        this.tier = tier;
    }

    public LavaInfuserTier getTier() {
        return tier;
    }

    @Override
    protected MapCodec<? extends AbstractFurnaceBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(final BlockPos pos, final BlockState state) {
        return new LavaInfuserBlockEntity(LavaInfusedRedux.infuserBlockEntityTypeFor(tier), pos, state, tier);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(final Level level,
                                                                            final BlockState state,
                                                                            final BlockEntityType<T> type) {
        // mirrors vanilla's createFurnaceTicker: capture the ServerLevel outside the ticker
        return level instanceof ServerLevel serverLevel
                ? createTickerHelper(type, LavaInfusedRedux.infuserBlockEntityTypeFor(tier),
                        (innerLevel, pos, blockState, entity) ->
                                LavaInfuserBlockEntity.serverTick(serverLevel, pos, blockState, entity))
                : null;
    }

    @Override
    protected void openContainer(final Level level, final BlockPos pos, final Player player) {
        if (level.getBlockEntity(pos) instanceof LavaInfuserBlockEntity blockEntity) {
            if (player instanceof ServerPlayer serverPlayer) {
                // pass the position so the client menu factory can bind to the block entity
                serverPlayer.openMenu((MenuProvider) blockEntity, buf -> buf.writeBlockPos(pos));
            }
            player.awardStat(Stats.INTERACT_WITH_FURNACE);
        }
    }

    @Override
    public void animateTick(final BlockState state, final Level level, final BlockPos pos,
                            final RandomSource random) {
        if (state.getValue(LIT)) {
            final double x = pos.getX() + 0.5;
            final double y = pos.getY();
            final double z = pos.getZ() + 0.5;
            if (random.nextDouble() < 0.1) {
                level.playLocalSound(x, y, z, SoundEvents.FURNACE_FIRE_CRACKLE,
                        SoundSource.BLOCKS, 1.0F, 1.0F, false);
            }
            final Direction direction = state.getValue(FACING);
            final Direction.Axis axis = direction.getAxis();
            final double offset = random.nextDouble() * 0.6 - 0.3;
            final double xOffset = axis == Direction.Axis.X ? direction.getStepX() * 0.52 : offset;
            final double yOffset = random.nextDouble() * 6.0 / 16.0;
            final double zOffset = axis == Direction.Axis.Z ? direction.getStepZ() * 0.52 : offset;
            level.addParticle(ParticleTypes.SMOKE, x + xOffset, y + yOffset, z + zOffset, 0.0, 0.0, 0.0);
            level.addParticle(ParticleTypes.FLAME, x + xOffset, y + yOffset, z + zOffset, 0.0, 0.0, 0.0);
        }
    }
}
