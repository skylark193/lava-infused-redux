package com.skylark193.lava_infused_redux.fe;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.energy.EnergyHandlerUtil;
import net.neoforged.neoforge.transfer.energy.SimpleEnergyHandler;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import org.jspecify.annotations.Nullable;

/**
 * A connected run of energy cables acting as one shared FE buffer: every cable in the
 * component contributes <b>2× its tier transfer rate</b> of buffer capacity, and the run
 * stores energy as a single pool that drains toward adjacent consumers — machines,
 * batteries, other mods' handlers — once per game tick while it holds anything.
 *
 * <p><b>Why this costs no per-tick scans:</b> the network exists only as a small object
 * shared by its cable block entities — no graph search runs per tick. A distribution pass
 * is scheduled (one vanilla block tick on the leader cable) only when the buffer actually
 * holds energy, and each pass does at most six cached neighbour lookups per cable —
 * strictly cheaper than the old synchronous wave every insert pushed through the whole
 * run. Topology work (merge/split on placement or removal, re-formation at chunk edges)
 * is a single BFS over the affected run, only on the placement/removal tick.</p>
 *
 * <p><b>Energy accounting.</b> The pool lives in one journaled {@link SimpleEnergyHandler}
 * so other mods' transaction rollbacks behave correctly. Across chunk unloads the pool is
 * carried by writing an equal share of it into every member cable's NBT on save
 * (see {@link EnergyCableBlockEntity#saveAdditional}); a rebuild pools the members' saved
 * shares back into one pool, and splits seed the new runs proportionally to their
 * capacity — the total is conserved.</p>
 */
public final class CableNetwork {
    /** Buffer FE a cable contributes to its network: 2× that cable's transfer rate. */
    public static final int BUFFER_MULTIPLE = 2;

    /** Ceiling for summed pool capacity, safely inside int range for absurd runs. */
    private static final int FE_CEILING = Integer.MAX_VALUE / 4;

    private final ServerLevel level;
    private final List<EnergyCableBlockEntity> members = new ArrayList<>();
    private final PoolHandler buffer;
    private boolean distributeScheduled;

    /** The cables in this run (package-visible; used for save-share math). */
    List<EnergyCableBlockEntity> members() {
        return members;
    }

    CableNetwork(final ServerLevel level) {
        this.level = level;
        this.buffer = new PoolHandler();
    }

    /**
     * Drop members whose block entity is gone; true if any were removed.
     *
     * <p>A member whose <i>chunk</i> merely unloaded (position no longer hosts it, but it
     * was never removed) also wrote its share of this pool to that chunk's NBT. The live
     * pool still holds that share, so pruning deducts exactly
     * {@link EnergyCableBlockEntity#lastSavedShareFe} — the reload hands the NBT copy back
     * once via {@code pendingShareFe}, conserving the total instead of escalating it one
     * share per unload/reload cycle. Members removed by block breaking never reload from
     * NBT, so their share simply stays in the run (energy conserved, capacity follows on
     * the next capacity call).</p>
     */
    private boolean pruneMembers() {
        boolean removed = false;
        for (final java.util.Iterator<EnergyCableBlockEntity> it = members.iterator(); it.hasNext();) {
            final EnergyCableBlockEntity cable = it.next();
            if (cable.isRemoved()) {
                it.remove();
                removed = true;
            } else if (level.getBlockEntity(cable.getBlockPos()) != cable) {
                buffer.setEnergyDirectly(Math.max(0, buffer.getAmountAsInt() - cable.lastSavedShareFe));
                cable.lastSavedShareFe = 0;
                it.remove();
                removed = true;
            }
        }
        return removed;
    }

    /** Sum of every member's tier transfer rate × {@link #BUFFER_MULTIPLE}. */
    public int capacity() {
        long sum = 0;
        for (final EnergyCableBlockEntity cable : members) {
            sum = Math.min(FE_CEILING, sum + (long) BUFFER_MULTIPLE * cable.transferFePerTick());
        }
        return (int) sum;
    }

    public int stored() {
        return buffer.getAmountAsInt();
    }

    // ------------------------------------------------------------------ energy movement

    int insertWith(final int amount, final TransactionContext transaction) {
        if (amount <= 0) {
            return 0;
        }
        buffer.reconfigure(capacity());
        final int accepted = buffer.insert(amount, transaction);
        if (accepted > 0) {
            scheduleDistribute();
        }
        return accepted;
    }

    int extractWith(final int amount, final TransactionContext transaction) {
        return buffer.extract(Math.min(amount, buffer.getAmountAsInt()), transaction);
    }

    /** Restore pooled energy after a rebuild (clamped to the pool ceiling, not capacity). */
    void injectShare(final int amount) {
        if (amount > 0) {
            buffer.setEnergyDirectly(Math.min(FE_CEILING, buffer.getAmountAsInt() + amount));
        }
    }

    // ------------------------------------------------------------------ per-tick distribution

    private void scheduleDistribute() {
        if (distributeScheduled || members.isEmpty() || buffer.getAmountAsInt() <= 0) {
            return;
        }
        distributeScheduled = true;
        final EnergyCableBlockEntity leader = members.get(0);
        level.scheduleTick(leader.getBlockPos(), leader.getBlockState().getBlock(), 1);
    }

    /**
     * Push the pool toward adjacent consumers. Each cable exports up to its own tier
     * transfer rate per pass, honouring the network's routing mode; the pass reschedules
     * itself while energy remains and idles out completely once the buffer is empty.
     */
    void distribute() {
        distributeScheduled = false;
        pruneMembers();
        if (members.isEmpty()) {
            return;
        }
        buffer.reconfigure(capacity());
        if (buffer.getAmountAsInt() <= 0) {
            return;
        }
        final NetworkSource source = new NetworkSource();
        // Fair share across the run: each cable may export up to its tier rate, but on a
        // supply-limited run (generation below what the attached consumers want) the pool
        // would otherwise drain on the FIRST cable in member order with a consumer —
        // every consumer beyond it saw exactly 0 FE, forever. Split each pass so every
        // cable gets its proportionate slice while the pool lasts; unused slices simply
        // stay in the pool for the cables after it.
        long rateRemaining = 0;
        for (final EnergyCableBlockEntity cable : members) {
            rateRemaining += cable.transferFePerTick();
        }
        for (final EnergyCableBlockEntity cable : members) {
            final int stored = buffer.getAmountAsInt();
            if (stored <= 0) {
                break;
            }
            final int rate = cable.transferFePerTick();
            int budget = (int) Math.min((long) rate,
                    Math.max(1L, (long) stored * rate / Math.max(1L, rateRemaining)));
            rateRemaining -= rate;
            final List<Direction> faces = new ArrayList<>();
            for (final Direction dir : Direction.values()) {
                // cables inside the same run are served from the pool, never face-to-face
                if (!(level.getBlockState(cable.getBlockPos().relative(dir)).getBlock()
                        instanceof EnergyCableBlock)) {
                    faces.add(dir);
                }
            }
            for (final Direction dir : cable.orderedTargets(faces)) {
                if (budget <= 0 || buffer.getAmountAsInt() <= 0) {
                    break;
                }
                final EnergyHandler target = cable.neighbourHandler(level, dir);
                if (target == null) {
                    continue;
                }
                try (Transaction tx = Transaction.open(null)) {
                    budget -= EnergyHandlerUtil.move(source, target, budget, tx);
                    tx.commit();
                }
            }
        }
        if (buffer.getAmountAsInt() > 0) {
            scheduleDistribute();
        }
    }

    /** Source view of the pool for {@link EnergyHandlerUtil#move} during {@link #distribute()}. */
    private final class NetworkSource implements EnergyHandler {
        @Override
        public long getAmountAsLong() {
            return buffer.getAmountAsLong();
        }

        @Override
        public long getCapacityAsLong() {
            return buffer.getCapacityAsLong();
        }

        @Override
        public int insert(final int amount, final TransactionContext transaction) {
            return 0;
        }

        @Override
        public int extract(final int amount, final TransactionContext transaction) {
            return extractWith(amount, transaction);
        }
    }

    // ------------------------------------------------------------------ topology: merge / split / reform

    /** Detach every member (the caller reads {@link #stored()} before this runs). */
    List<EnergyCableBlockEntity> detachAll() {
        final List<EnergyCableBlockEntity> detached = new ArrayList<>(members);
        members.clear();
        for (final EnergyCableBlockEntity cable : detached) {
            cable.network = null;
        }
        return detached;
    }

    /**
     * Re-form the cable component(s) around {@code seedPos} — placement and removal call
     * this. Every touched network is pooled (energy conserved), its members detached, and
     * one fresh network per resulting component is seeded proportionally to its capacity.
     */
    static void rebuildAround(final ServerLevel level, final BlockPos seedPos) {
        final Set<CableNetwork> affected = new LinkedHashSet<>();
        for (final Direction dir : Direction.values()) {
            if (level.getBlockEntity(seedPos.relative(dir)) instanceof EnergyCableBlockEntity cable
                    && cable.network != null) {
                affected.add(cable.network);
            }
        }
        long pooledEnergy = 0;
        final List<EnergyCableBlockEntity> seeds = new ArrayList<>();
        for (final CableNetwork network : affected) {
            // stale (chunk-unloaded) members are dropped <i>with</i> their saved share
            // deducted, so they can't ride into the pool as detachAll seeds while their
            // reloaded block entities re-add the same share below
            network.pruneMembers();
            pooledEnergy += network.stored();
            seeds.addAll(network.detachAll());
        }
        // a freshly placed cable at the seed, and freshly-loaded neighbours without a
        // network, join as seeds; their saved shares join the pool
        if (level.getBlockEntity(seedPos) instanceof EnergyCableBlockEntity atSeed
                && atSeed.network == null) {
            seeds.add(atSeed);
        }
        for (final EnergyCableBlockEntity seed : seeds) {
            pooledEnergy += seed.pendingShareFe;
            seed.pendingShareFe = 0;
        }
        if (seeds.isEmpty()) {
            return;
        }

        // BFS the cable graph from the seeds into fresh components (only null-network
        // cables are walkable — cables in untouched networks stay where they are). The
        // visited set starts empty so every seed stays enqueuable through its own or a
        // sibling component's walk; any null-network cable the walk adopts hands its
        // saved share into the pool like the seeds do.
        final List<List<EnergyCableBlockEntity>> components = new ArrayList<>();
        final Set<EnergyCableBlockEntity> visited = new HashSet<>();
        for (final EnergyCableBlockEntity seed : seeds) {
            if (!visited.add(seed)) {
                continue;
            }
            final List<EnergyCableBlockEntity> component = new ArrayList<>();
            final Deque<EnergyCableBlockEntity> queue = new ArrayDeque<>();
            queue.add(seed);
            while (!queue.isEmpty()) {
                final EnergyCableBlockEntity cable = queue.poll();
                component.add(cable);
                for (final Direction dir : Direction.values()) {
                    if (level.getBlockEntity(cable.getBlockPos().relative(dir))
                            instanceof EnergyCableBlockEntity neighbour
                            && neighbour.network == null && visited.add(neighbour)) {
                        pooledEnergy += neighbour.pendingShareFe;
                        neighbour.pendingShareFe = 0;
                        queue.add(neighbour);
                    }
                }
            }
            components.add(component);
        }

        // seed the pooled energy across the new runs proportionally to their capacity;
        // the rounding remainder rides on the last component so the total is conserved
        final List<CableNetwork> networks = new ArrayList<>();
        int totalCapacity = 0;
        for (final List<EnergyCableBlockEntity> component : components) {
            final CableNetwork network = new CableNetwork(level);
            for (final EnergyCableBlockEntity cable : component) {
                network.members.add(cable);
                cable.network = network;
            }
            totalCapacity += network.capacity();
            networks.add(network);
        }
        if (pooledEnergy > 0) {
            long given = 0;
            for (int i = 0; i < networks.size(); i++) {
                final CableNetwork network = networks.get(i);
                final long slice = i == networks.size() - 1
                        ? pooledEnergy - given
                        : pooledEnergy * network.capacity() / Math.max(1, totalCapacity);
                network.injectShare((int) Math.min(Integer.MAX_VALUE, Math.max(0, slice)));
                given += slice;
            }
        }
        for (final CableNetwork network : networks) {
            if (network.stored() > 0) {
                network.scheduleDistribute();
            }
        }
    }

    /**
     * Join the adjacent run when <b>exactly one</b> distinct neighbour network exists
     * (chunk-edge loads without a placement/removal event): the cable joins that run
     * and restores its saved share into the pool. Returns {@code null} to signal
     * "rebuild instead" — when no neighbour has a network (fresh component) or when
     * this cable bridges two separate runs (split aftermath) only {@link #rebuildAround}
     * merges them; joining one alone would leave the other side stranded off the pool.
     */
    static @Nullable CableNetwork adoptSingleNeighbour(final EnergyCableBlockEntity cable) {
        final ServerLevel level = cable.getLevel() instanceof ServerLevel serverLevel
                ? serverLevel : null;
        if (level == null) {
            return null;
        }
        CableNetwork found = null;
        for (final Direction dir : Direction.values()) {
            if (level.getBlockEntity(cable.getBlockPos().relative(dir))
                    instanceof EnergyCableBlockEntity neighbour && neighbour.network != null
                    && neighbour.network != found) {
                if (found != null) {
                    return null; // two distinct networks: only a rebuild merges them
                }
                found = neighbour.network;
            }
        }
        if (found == null) {
            return null;
        }
        // evict any stale same-position member (and its saved share) before this
        // cable re-adds that share through pendingShareFe
        found.pruneMembers();
        final int share = cable.pendingShareFe;
        cable.pendingShareFe = 0;
        found.members.add(cable);
        cable.network = found;
        found.injectShare(share);
        if (found.stored() > 0) {
            found.scheduleDistribute();
        }
        return found;
    }

    /** Live-resizable pool; fields are protected in {@link SimpleEnergyHandler}. */
    private static final class PoolHandler extends SimpleEnergyHandler {
        PoolHandler() {
            super(0, FE_CEILING, FE_CEILING, 0);
        }

        void reconfigure(final int capacity) {
            this.capacity = Math.max(capacity, this.energy);
            if (this.energy > this.capacity) {
                this.energy = this.capacity;
            }
        }

        void setEnergyDirectly(final int amount) {
            this.energy = amount;
        }
    }
}
