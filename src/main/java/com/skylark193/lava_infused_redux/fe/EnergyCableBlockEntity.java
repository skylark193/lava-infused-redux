package com.skylark193.lava_infused_redux.fe;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import com.skylark193.lava_infused_redux.Config;
import com.skylark193.lava_infused_redux.LavaInfusedRedux;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.capabilities.BlockCapabilityCache;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import org.jspecify.annotations.Nullable;

/**
 * A tiered Lava-Infused Energy Cable: a zero-buffer conductor. Energy is never stored —
 * a face's {@code insert} immediately forwards onward to the handlers on the cable's
 * other faces, splitting up to the tier's transfer rate per insert, per the cable's
 * {@link CableTransferMode}. If nothing downstream accepts, the insert returns 0 and the
 * sender keeps its energy (generators park it in their buffer).
 *
 * <p><b>Anti-looping, part two.</b> Each cable face refuses to send back out the face the
 * energy came in on, and each cable refuses to re-enter itself while a wave is still in
 * progress (the {@code redistributing} guard). Together with the rule that batteries
 * never push onto cables and generators refuse incoming energy on OUTPUT faces, a
 * cable-only cycle can never absorb energy: every insert terminates, either at a
 * consumer that accepts or by returning 0. Cables also cannot drain each other — they
 * refuse every {@code extract}.</p>
 */
public final class EnergyCableBlockEntity extends BlockEntity {
    private final CableTier tier;
    private CableTransferMode mode;

    /** Cycle guard: one wave through this cable at a time (breaks cable loops). */
    private boolean redistributing;

    /** Round-robin cursor, advanced once per insert. */
    private int roundRobinCursor;

    private final Map<Direction, BlockCapabilityCache<EnergyHandler, Direction>> neighbourCaches =
            new EnumMap<>(Direction.class);

    public EnergyCableBlockEntity(final BlockEntityType<?> type, final BlockPos pos,
                                  final BlockState state, final CableTier tier) {
        super(type, pos, state);
        this.tier = tier;
        this.mode = CableTransferMode.FIRST_FOUND;
    }

    public CableTier getTier() {
        return tier;
    }

    public CableTransferMode getTransferMode() {
        return mode;
    }

    /**
     * Apply a transfer mode to this cable and every cable connected to it (any tier), so
     * a network always runs one routing mode — see {@code EnergyCableBlock#cycleMode}.
     */
    public static void applyModeToNetwork(final Level level, final BlockPos from,
                                          final CableTransferMode newMode) {
        if (level.isClientSide()) {
            return;
        }
        final java.util.Deque<BlockPos> queue = new java.util.ArrayDeque<>();
        final java.util.Set<BlockPos> seen = new java.util.HashSet<>();
        queue.add(from);
        seen.add(from);
        while (!queue.isEmpty()) {
            final BlockPos pos = queue.poll();
            if (level.getBlockEntity(pos) instanceof EnergyCableBlockEntity cable) {
                cable.mode = newMode;
                cable.setChanged();
            }
            for (final Direction dir : Direction.values()) {
                final BlockPos next = pos.relative(dir);
                if (!seen.add(next)) {
                    continue;
                }
                if (level.getBlockState(next).getBlock() instanceof EnergyCableBlock) {
                    queue.add(next);
                }
            }
        }
    }

    /**
     * The transfer mode of the first cable touching {@code pos}, or {@code null} when
     * none does — used to seed a freshly placed cable with its run's mode.
     */
    public static @Nullable CableTransferMode inheritedMode(final Level level, final BlockPos pos) {
        for (final Direction dir : Direction.values()) {
            if (level.getBlockEntity(pos.relative(dir)) instanceof EnergyCableBlockEntity cable) {
                return cable.mode;
            }
        }
        return null;
    }

    public int transferFePerTick() {
        return Config.cableTransfer(tier);
    }

    /** The face view of this cable; {@code null} never happens for cables. */
    public @Nullable EnergyHandler getEnergyHandler(final @Nullable Direction face) {
        if (face == null) {
            return null;
        }
        return new CableFaceHandler(face);
    }

    private BlockCapabilityCache<EnergyHandler, Direction> cacheFor(final ServerLevel level,
                                                                    final Direction dir) {
        return neighbourCaches.computeIfAbsent(dir, d -> BlockCapabilityCache.create(
                Capabilities.Energy.BLOCK, level, worldPosition.relative(d), d.getOpposite()));
    }

    /**
     * Forward energy arriving on {@code incoming} to the handlers on the other faces,
     * honouring the transfer mode and the tier budget. Returns what was actually placed
     * (cables keep nothing: 0 means the sender must hold onto its energy).
     */
    private int redistribute(final Direction incoming, final int amount,
                             final @Nullable TransactionContext transaction) {
        if (level == null || level.isClientSide() || amount <= 0 || redistributing) {
            return 0;
        }
        redistributing = true;
        try {
            final int budget = transferFePerTick();
            final List<Direction> base = new ArrayList<>();
            for (final Direction dir : Direction.values()) {
                if (dir != incoming) {
                    base.add(dir);
                }
            }
            if (!(level instanceof ServerLevel serverLevel)) {
                return 0;
            }
            final List<Direction> order = mode.orderedTargets(base, roundRobinCursor++, serverLevel.getRandom());
            int pushed = 0;
            for (final Direction dir : order) {
                if (pushed >= budget || pushed >= amount) {
                    break;
                }
                final EnergyHandler target = cacheFor(serverLevel, dir).getCapability();
                if (target == null) {
                    continue;
                }
                pushed += target.insert(Math.min(budget - pushed, amount - pushed), transaction);
            }
            return pushed;
        } finally {
            redistributing = false;
        }
    }

    // ------------------------------------------------------------------ persistence

    @Override
    protected void saveAdditional(final ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("lava_cable_mode", mode.ordinal());
    }

    @Override
    protected void loadAdditional(final ValueInput input) {
        super.loadAdditional(input);
        final int ordinal = input.getIntOr("lava_cable_mode", 0);
        this.mode = ordinal < CableTransferMode.values().length
                ? CableTransferMode.values()[ordinal] : CableTransferMode.FIRST_FOUND;
    }

    // ------------------------------------------------------------------ Jade tooltip support

    /** Snapshot of the live stats Jade shows when looking at one of the cables. */
    public record CableStats(int transferFePerTick, int transferModeOrdinal) {
    }

    public CableStats jadeStats() {
        return new CableStats(transferFePerTick(), mode.ordinal());
    }

    /** A cable face: inserts are forwarded, extracts are refused (zero-buffer wire). */
    private final class CableFaceHandler implements EnergyHandler {
        private final Direction face;

        CableFaceHandler(final Direction face) {
            this.face = face;
        }

        @Override
        public long getAmountAsLong() {
            return 0;
        }

        @Override
        public long getCapacityAsLong() {
            return 0;
        }

        @Override
        public int insert(final int amount, final @Nullable TransactionContext transaction) {
            return redistribute(face, amount, transaction);
        }

        @Override
        public int extract(final int amount, final @Nullable TransactionContext transaction) {
            return 0;
        }
    }
}
