package com.skylark193.lava_infused_redux.fe;

import java.util.Map;

import com.mojang.serialization.MapCodec;

import com.skylark193.lava_infused_redux.LavaInfusedRedux;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.capabilities.Capabilities;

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

    /**
     * The placed state is computed from the current neighbours, so a cable is born
     * already connected (vanilla pane style — see {@link #updateShape}).
     */
    @Override
    public BlockState getStateForPlacement(final BlockPlaceContext context) {
        BlockState state = this.defaultBlockState();
        final LevelReader level = context.getLevel();
        final BlockPos pos = context.getClickedPos();
        for (final Map.Entry<Direction, BooleanProperty> entry : PROPERTY_BY_DIRECTION.entrySet()) {
            final Direction dir = entry.getKey();
            final BlockPos neighbourPos = pos.relative(dir);
            state = state.setValue(entry.getValue(),
                    isConnectable(level, neighbourPos, level.getBlockState(neighbourPos),
                            dir.getOpposite()));
        }
        return state;
    }

    /**
     * A neighbour was placed/removed beside this cable: re-evaluate just that face.
     * Vanilla invokes this automatically during every {@code setBlock} (the neighbour
     * shape-update pass glass panes use), so connection state stays in sync through
     * placement, removal and replacement without any manual {@code setBlock} here —
     * a manual one inside {@code onPlace} would actually *suppress* the placement's
     * neighbour notifications (Level#setBlock skips them once the state changed).
     */
    @Override
    protected BlockState updateShape(final BlockState state, final LevelReader level,
                                     final ScheduledTickAccess ticks, final BlockPos pos,
                                     final Direction directionToNeighbour, final BlockPos neighbourPos,
                                     final BlockState neighbourState, final RandomSource random) {
        return state.setValue(PROPERTY_BY_DIRECTION.get(directionToNeighbour),
                isConnectable(level, neighbourPos, neighbourState, directionToNeighbour.getOpposite()));
    }

    @Override
    protected void onPlace(final BlockState state, final Level level, final BlockPos pos,
                           final BlockState oldState, final boolean movedByPiston) {
        if (!level.isClientSide()
                && level.getBlockEntity(pos) instanceof EnergyCableBlockEntity cable) {
            // join the run's routing mode: a cable placed onto an existing network
            // starts with that network's transfer mode instead of the default
            final CableTransferMode inherited = EnergyCableBlockEntity.inheritedMode(level, pos);
            if (inherited != null && cable.getTransferMode() != inherited) {
                EnergyCableBlockEntity.applyModeToNetwork(level, pos, inherited);
            }
            // form/merge the cable network (shared buffer) around the new cable
            if (level instanceof ServerLevel serverLevel) {
                CableNetwork.rebuildAround(serverLevel, pos);
            }
        }
    }

    /**
     * The cable at {@code pos} was removed: re-form whatever runs the break split (pool
     * energy conserved across the split, distribution rescheduled if anything remains).
     */
    @Override
    protected void affectNeighborsAfterRemoval(final BlockState state, final ServerLevel level,
                                               final BlockPos pos, final boolean movedByPiston) {
        CableNetwork.rebuildAround(level, pos);
    }

    /**
     * Scheduled-tick hook: the network's once-per-tick distribution pass, driven from
     * its leader cable; the network reschedules itself while it holds energy and idles
     * out when empty (this block never ticks for any other reason). The hook re-forms a
     * network left fresh by a chunk reload, so scheduled ticks saved into a chunk keep
     * distributing after that chunk comes back (see
     * {@link EnergyCableBlockEntity#onScheduledDistributeTick()}).
     */
    @Override
    protected void tick(final BlockState state, final ServerLevel level, final BlockPos pos,
                        final RandomSource random) {
        if (level.getBlockEntity(pos) instanceof EnergyCableBlockEntity cable) {
            cable.onScheduledDistributeTick();
        }
    }

    private static boolean isConnectable(final BlockGetter level, final BlockPos neighbourPos,
                                         final BlockState neighbour, final Direction faceFromNeighbour) {
        if (neighbour.getBlock() instanceof EnergyCableBlock) {
            return true;
        }
        // the capability lookup helper is only declared on Level (both client and server
        // levels qualify); world-gen regions have no energy neighbours anyway
        return level instanceof Level capableLevel
                && capableLevel.getCapability(Capabilities.Energy.BLOCK, neighbourPos, faceFromNeighbour) != null;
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
