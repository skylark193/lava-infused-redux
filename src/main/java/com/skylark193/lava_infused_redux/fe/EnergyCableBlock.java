package com.skylark193.lava_infused_redux.fe;

import java.util.Map;

import com.mojang.serialization.MapCodec;

import com.skylark193.lava_infused_redux.LavaInfusedRedux;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.capabilities.Capabilities;
import org.jspecify.annotations.Nullable;

/**
 * A tiered Lava-Infused Energy Cable block. A small central core with an arm toward every
 * side that carries energy — other cables (any tier), generators, batteries, or any other
 * mod's machine exposing the FE capability. Connection states are visual + shape only;
 * energy flow itself is decided by the handlers.
 *
 * <p>Sneak right-click cycles the {@link CableTransferMode} (First Found / Round-Robin /
 * Random Fill) of the whole connected cable run at once — every cable touching this one
 * (any tier) gets the same mode, and a newly placed cable inherits its run's mode, so one
 * network always routes the same way. The mode shows in the action bar and in Jade.</p>
 */
public class EnergyCableBlock extends Block implements EntityBlock {
    public static final BooleanProperty NORTH = BooleanProperty.create("north");
    public static final BooleanProperty EAST = BooleanProperty.create("east");
    public static final BooleanProperty SOUTH = BooleanProperty.create("south");
    public static final BooleanProperty WEST = BooleanProperty.create("west");
    public static final BooleanProperty UP = BooleanProperty.create("up");
    public static final BooleanProperty DOWN = BooleanProperty.create("down");

    private static final Map<Direction, BooleanProperty> PROPERTY_BY_DIRECTION = Map.of(
            Direction.NORTH, NORTH, Direction.EAST, EAST, Direction.SOUTH, SOUTH,
            Direction.WEST, WEST, Direction.UP, UP, Direction.DOWN, DOWN);

    /** The connection property for a direction (also used by the datagen multipart). */
    public static BooleanProperty propertyFor(final Direction dir) {
        return PROPERTY_BY_DIRECTION.get(dir);
    }

    /** Core box + one arm per connected face (6×6 px sleeves, vanilla-pane style). */
    private static final VoxelShape CORE = box(5, 5, 5, 11, 11, 11);
    private static final Map<Direction, VoxelShape> ARMS = Map.of(
            Direction.DOWN, box(5, 0, 5, 11, 5, 11),
            Direction.UP, box(5, 11, 5, 11, 16, 11),
            Direction.NORTH, box(5, 5, 0, 11, 11, 5),
            Direction.SOUTH, box(5, 5, 11, 11, 11, 16),
            Direction.WEST, box(0, 5, 5, 5, 11, 11),
            Direction.EAST, box(11, 5, 5, 16, 11, 11));

    private static final MapCodec<EnergyCableBlock> CODEC =
            simpleCodec(props -> new EnergyCableBlock(CableTier.BASE, props));

    private final CableTier tier;

    public EnergyCableBlock(final CableTier tier, final BlockBehaviour.Properties properties) {
        super(properties);
        this.tier = tier;
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(NORTH, false).setValue(EAST, false).setValue(SOUTH, false)
                .setValue(WEST, false).setValue(UP, false).setValue(DOWN, false));
    }

    public CableTier getTier() {
        return tier;
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(NORTH, EAST, SOUTH, WEST, UP, DOWN);
    }

    @Override
    protected VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos,
                                  final CollisionContext context) {
        VoxelShape shape = CORE;
        for (final Map.Entry<Direction, BooleanProperty> entry : PROPERTY_BY_DIRECTION.entrySet()) {
            if (state.getValue(entry.getValue())) {
                shape = Shapes.or(shape, ARMS.get(entry.getKey()));
            }
        }
        return shape;
    }

    @Override
    public BlockEntity newBlockEntity(final BlockPos pos, final BlockState state) {
        return new EnergyCableBlockEntity(LavaInfusedRedux.cableBlockEntityTypeFor(tier),
                pos, state, tier);
    }

    @Override
    protected void onPlace(final BlockState state, final Level level, final BlockPos pos,
                           final BlockState oldState, final boolean movedByPiston) {
        if (!level.isClientSide()) {
            updateConnections(level, pos, state);
            // join the run's routing mode: a cable placed onto an existing network
            // starts with that network's transfer mode instead of the default
            if (level.getBlockEntity(pos) instanceof EnergyCableBlockEntity cable) {
                final CableTransferMode inherited = EnergyCableBlockEntity.inheritedMode(level, pos);
                if (inherited != null && cable.getTransferMode() != inherited) {
                    EnergyCableBlockEntity.applyModeToNetwork(level, pos, inherited);
                }
            }
        }
    }

    @Override
    protected void neighborChanged(final BlockState state, final Level level, final BlockPos pos,
                                   final Block neighborBlock, final @Nullable Orientation orientation,
                                   final boolean movedByPiston) {
        if (!level.isClientSide()) {
            updateConnections(level, pos, state);
        }
    }

    /** Re-evaluate the six connection properties against the current neighbours. */
    private static void updateConnections(final Level level, final BlockPos pos, final BlockState state) {
        BlockState next = state;
        for (final Map.Entry<Direction, BooleanProperty> entry : PROPERTY_BY_DIRECTION.entrySet()) {
            final boolean connected = isConnectable(level, pos.relative(entry.getKey()),
                    entry.getKey().getOpposite());
            next = next.setValue(entry.getValue(), connected);
        }
        if (!next.equals(state)) {
            // flag 2: sync + relight, but no neighbour re-update (avoids connect ping-pong)
            level.setBlock(pos, next, 2);
        }
    }

    private static boolean isConnectable(final Level level, final BlockPos neighbourPos,
                                         final Direction faceFromNeighbour) {
        final BlockState neighbour = level.getBlockState(neighbourPos);
        if (neighbour.getBlock() instanceof EnergyCableBlock) {
            return true;
        }
        return level.getCapability(Capabilities.Energy.BLOCK, neighbourPos, faceFromNeighbour) != null;
    }

    @Override
    protected InteractionResult useItemOn(final ItemStack itemStack, final BlockState state,
                                          final Level level, final BlockPos pos, final Player player,
                                          final InteractionHand hand, final BlockHitResult hitResult) {
        return cycleMode(state, level, pos, player);
    }

    @Override
    protected InteractionResult useWithoutItem(final BlockState state, final Level level,
                                               final BlockPos pos, final Player player,
                                               final BlockHitResult hitResult) {
        return cycleMode(state, level, pos, player);
    }

    private static InteractionResult cycleMode(final BlockState state, final Level level,
                                               final BlockPos pos, final Player player) {
        if (!(level.getBlockEntity(pos) instanceof EnergyCableBlockEntity cable)) {
            return InteractionResult.PASS;
        }
        if (!player.isSecondaryUseActive()) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            // the whole connected run switches together: one network, one routing mode
            final CableTransferMode mode = cable.getTransferMode().next();
            EnergyCableBlockEntity.applyModeToNetwork(level, pos, mode);
            player.sendOverlayMessage(
                    Component.translatable("lava_infused_redux.fe.cable_mode_set", mode.displayName()));
        }
        return level.isClientSide() ? InteractionResult.SUCCESS : InteractionResult.CONSUME;
    }
}
