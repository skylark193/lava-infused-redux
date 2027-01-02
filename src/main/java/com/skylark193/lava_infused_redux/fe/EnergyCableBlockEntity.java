package com.skylark193.lava_infused_redux.fe;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import com.skylark193.lava_infused_redux.Config;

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
 * A tiered Lava-Infused Energy Cable: one member of a {@link CableNetwork}. A face's
 * {@code insert} deposits energy into the network's shared buffer (2× this cable's
 * transfer rate of capacity per cable in the run) and a self-scheduled pass pushes it
 * toward adjacent consumers each tick while anything is stored — replacing the old
 * zero-buffer synchronous wave. Cables still never route face-to-face inside their own
 * run, so energy arriving from any direction reaches every attached device eventually
 * and never loops.
 *
 * <p><b>Termination.</b> Energy entering the pool leaves only through the once-per-tick
 * distribution pass, capped per cable by its tier rate; consumers (machines, batteries,
 * other batteries now included) either accept bounded amounts or refuse. A cable network
 * can therefore drain forever only if a real consumer keeps accepting — there is no path
 * that re-inserts energy faster than it moves.</p>
 */
public final class EnergyCableBlockEntity extends BlockEntity {
    private final CableTier tier;
    private CableTransferMode mode;

    /** Round-robin cursor, advanced once per distribution pass through this cable. */
    private int roundRobinCursor;

    private final Map<Direction, BlockCapabilityCache<EnergyHandler, Direction>> neighbourCaches =
            new EnumMap<>(Direction.class);

    /** The network run this cable belongs to; {@code null} until formed (see {@link #ensureNetwork()}). */
    @Nullable
    CableNetwork network;

    /** Share of a network's buffer this cable saved before its network formed (chunk reloads). */
    int pendingShareFe;

    /**
     * Share of the network pool this block entity most recently wrote to NBT (see
     * {@link #saveAdditional}). When only a member's <i>chunk</i> unloads, the live pool
     * still contains that member's share while the NBT copy is on disk; {@link
     * CableNetwork#pruneMembers} deducts exactly this amount when the stale member is
     * dropped, so the reload handing {@code pendingShareFe} back into the pool neither
     * double-counts it nor escalates the run's total per unload/reload cycle. Members
     * removed by block breaking never re-load, so they are pruned without deducting.
     */
    int lastSavedShareFe;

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

    /**
     * The face view of this cable: every face of a run shares the network buffer, so any
     * face accepts inserts (the pool drains them to consumers) and lets neighbours
     * extract what the run holds. {@code null} on the client or before a level is set.
     */
    public @Nullable EnergyHandler getEnergyHandler(final @Nullable Direction face) {
        if (face == null || level == null) {
            return null;
        }
        return ensureNetwork() == null ? null : new NetworkFaceHandler(this);
    }

    /**
     * Form or adopt this cable's network on first use: join the adjacent run when
     * exactly one exists (chunk-edge loads), otherwise re-form the component around us
     * (fresh runs, post-removal splits, or a cable bridging two separate runs — those
     * merge through the rebuild). Cheap: only touches the cables actually adjacent/connected.
     */
    private @Nullable CableNetwork ensureNetwork() {
        if (network != null) {
            return network;
        }
        if (!(level instanceof ServerLevel serverLevel)) {
            return null;
        }
        final CableNetwork adopted = CableNetwork.adoptSingleNeighbour(this);
        if (adopted != null) {
            return adopted;
        }
        CableNetwork.rebuildAround(serverLevel, worldPosition);
        return network;
    }

    /**
     * Block entities join their run on block ticks placed in {@link #onLoad()} — the
     * capability itself is never consulted by cable neighbours inside the same run, so
     * a cable that arrives without a placement event (chunk-edge load, split aftermath)
     * would otherwise never adopt the adjacent network, and everything beyond it would
     * starve on a pool that never reaches it.
     */
    @Override
    public void onLoad() {
        super.onLoad();
        if (level != null && !level.isClientSide()) {
            level.scheduleTick(worldPosition, getBlockState().getBlock(), 1);
        }
    }

    /**
     * Scheduled block tick from {@link CableNetwork#scheduleDistribute}: re-forms the
     * network if a chunk reload left this cable fresh ({@link #ensureNetwork()} is a cheap
     * no-op while the run is live) and runs one distribution pass — so saved block ticks
     * survive chunk reloads instead of silently dying at a {@code null} network field.
     */
    void onScheduledDistributeTick() {
        final CableNetwork net = ensureNetwork();
        if (net != null) {
            net.distribute();
        }
    }

    /** Routing order for one distribution pass through this cable (mode + round-robin cursor). */
    List<Direction> orderedTargets(final List<Direction> faces) {
        return mode.orderedTargets(faces, roundRobinCursor++,
                ((ServerLevel) level).getRandom());
    }

    /** Cached adjacent energy handler for one face (created lazily, self-invalidating). */
    @Nullable EnergyHandler neighbourHandler(final ServerLevel serverLevel, final Direction dir) {
        return neighbourCaches.computeIfAbsent(dir, d -> BlockCapabilityCache.create(
                Capabilities.Energy.BLOCK, serverLevel, worldPosition.relative(d),
                d.getOpposite())).getCapability();
    }

    // ------------------------------------------------------------------ persistence

    @Override
    protected void saveAdditional(final ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("lava_cable_mode", mode.ordinal());
        // carry an equal share of the network pool per cable (index 0 absorbs the
        // rounding remainder); loadAdditional hands it back via pendingShareFe
        if (network != null) {
            final int size = network.members().size();
            final int stored = network.stored();
            final int base = stored / Math.max(1, size);
            final int remainder = stored - base * (size - 1);
            final int index = network.members().indexOf(this);
            final int written = index == 0 ? remainder : base;
            output.putInt("lava_cable_network_fe", written);
            this.lastSavedShareFe = written;
        } else {
            output.putInt("lava_cable_network_fe", pendingShareFe);
        }
    }

    @Override
    protected void loadAdditional(final ValueInput input) {
        super.loadAdditional(input);
        final int ordinal = input.getIntOr("lava_cable_mode", 0);
        this.mode = ordinal < CableTransferMode.values().length
                ? CableTransferMode.values()[ordinal] : CableTransferMode.FIRST_FOUND;
        this.pendingShareFe = input.getIntOr("lava_cable_network_fe", 0);
    }

    // ------------------------------------------------------------------ Jade tooltip support

    /**
     * Snapshot of the live stats Jade shows when looking at one of the cables: this
     * cable's rate and mode plus its network's shared buffer fill.
     */
    public record CableStats(int transferFePerTick, int transferModeOrdinal,
                             int networkStored, int networkCapacity) {
    }

    public CableStats jadeStats() {
        final CableNetwork net = ensureNetwork();
        return new CableStats(transferFePerTick(), mode.ordinal(),
                net == null ? 0 : net.stored(), net == null ? 0 : net.capacity());
    }

    /** Test/inspection helper: FE currently pooled by this cable's network. */
    public int networkStoredFe() {
        final CableNetwork net = network != null ? network : ensureNetwork();
        return net == null ? 0 : net.stored();
    }

    /**
     * Test/inspection helper: capacity of the run this cable has <i>already</i>
     * joined; {@code -1} while it has none. Unlike {@link #networkStoredFe()} it never
     * triggers network formation, so diagnostics can't mask a membership bug.
     */
    public int networkCapacityOfOwnRun() {
        return network == null ? -1 : network.capacity();
    }

    /**
     * A cable face: reads/writes the run's shared buffer (never this cable alone).
     *
     * <p>The network is resolved <b>live, per call</b>, never captured. Neighbouring
     * machines look cables up through a {@link BlockCapabilityCache}, which pins the
     * returned handler object until the cable's <i>block</i> changes — but a topology
     * rebuild (extending/splitting/merging the run) swaps the {@link CableNetwork}
     * under every member without touching any block. A handler bound to the old
     * network silently fed a dead pool: extending an energised line killed supply
     * across the whole run (found by the 2027-01 performance audit).</p>
     */
    private static final class NetworkFaceHandler implements EnergyHandler {
        private final EnergyCableBlockEntity cable;

        NetworkFaceHandler(final EnergyCableBlockEntity cable) {
            this.cable = cable;
        }

        private @Nullable CableNetwork liveNetwork() {
            return cable.network != null ? cable.network : cable.ensureNetwork();
        }

        @Override
        public long getAmountAsLong() {
            final CableNetwork network = liveNetwork();
            return network == null ? 0 : network.stored();
        }

        @Override
        public long getCapacityAsLong() {
            final CableNetwork network = liveNetwork();
            return network == null ? 0 : network.capacity();
        }

        @Override
        public int insert(final int amount, final TransactionContext transaction) {
            final CableNetwork network = liveNetwork();
            return network == null ? 0 : network.insertWith(amount, transaction);
        }

        @Override
        public int extract(final int amount, final TransactionContext transaction) {
            final CableNetwork network = liveNetwork();
            return network == null ? 0 : network.extractWith(amount, transaction);
        }
    }
}
