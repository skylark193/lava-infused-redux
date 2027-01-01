package com.skylark193.lava_infused_redux.fe;

import java.util.EnumMap;
import java.util.Map;

import com.skylark193.lava_infused_redux.Config;
import com.skylark193.lava_infused_redux.LavaInfusedRedux;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.capabilities.BlockCapabilityCache;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.energy.EnergyHandlerUtil;
import net.neoforged.neoforge.transfer.energy.SimpleEnergyHandler;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import org.jspecify.annotations.Nullable;

/**
 * A tiered Lava-Infused Battery: a persistent FE buffer that charges from generators
 * (directly or through cables) and feeds whatever is adjacent to its OUTPUT faces.
 * Capacity and transfer rate are per-tier config options, read live.
 *
 * <p><b>Anti-looping.</b> The push side of a battery refuses cable and battery
 * neighbours ({@link #isLoopFreePushTarget}): cables only ever deliver energy
 * <em>into</em> a battery's INPUT faces, and batteries never put energy back on a cable
 * network, so two batteries on one network cannot charge each other — no matter how
 * faces are configured, battery energy can only ever leave toward a real consumer.
 * The per-face {@link EnergyIoMode} keeps the accepting side unambiguous too: an OUTPUT
 * face refuses incoming energy and an INPUT face refuses extraction.</p>
 *
 * <p>The {@link BatteryBlock#CHARGE} blockstate property carries the fill stage (0-15) so
 * the bolt on the sides fills up on every client; Jade reads the exact stored FE.</p>
 */
public final class BatteryBlockEntity extends BlockEntity {
    private final BatteryTier tier;
    private final StorageHandler storage;

    /** Per-face IO config, indexed by {@link Direction#ordinal()}. */
    private final EnergyIoMode[] io = new EnergyIoMode[6];

    private final Map<Direction, BlockCapabilityCache<EnergyHandler, Direction>> neighbourCaches =
            new EnumMap<>(Direction.class);

    /** Last fill stage pushed into the blockstate; re-synced on load/reload. */
    private int lastChargeStage = -1;

    public BatteryBlockEntity(final BlockEntityType<?> type, final BlockPos pos,
                              final BlockState state, final BatteryTier tier) {
        super(type, pos, state);
        this.tier = tier;
        this.storage = new StorageHandler(tier.defaultCapacityFe(), tier.defaultTransferFePerTick());
        java.util.Arrays.fill(this.io, EnergyIoMode.INPUT);
    }

    public BatteryTier getTier() {
        return tier;
    }

    // ------------------------------------------------------------------ energy

    public int capacity() {
        return Config.batteryCapacity(tier);
    }

    public int transferFePerTick() {
        return Config.batteryTransfer(tier);
    }

    public int getEnergyStored() {
        return storage.getAmountAsInt();
    }

    /** The face this battery exposes, honouring its IO config. */
    public @Nullable EnergyHandler getEnergyHandler(final @Nullable Direction face) {
        if (face == null) {
            return null;
        }
        return switch (io[face.ordinal()]) {
            case INPUT -> new FaceHandler(true, false);
            case OUTPUT -> new FaceHandler(false, true);
            case OFF -> null;
        };
    }

    public EnergyIoMode ioMode(final Direction face) {
        return io[face.ordinal()];
    }

    /** Cycle one face INPUT → OUTPUT → OFF; returns the new mode. */
    public EnergyIoMode cycleIoMode(final Direction face) {
        io[face.ordinal()] = io[face.ordinal()].next();
        setChanged();
        return io[face.ordinal()];
    }

    private BlockCapabilityCache<EnergyHandler, Direction> cacheFor(final ServerLevel level,
                                                                    final Direction dir) {
        return neighbourCaches.computeIfAbsent(dir, d -> BlockCapabilityCache.create(
                Capabilities.Energy.BLOCK, level, worldPosition.relative(d), d.getOpposite()));
    }

    // ------------------------------------------------------------------ ticking

    public static void serverTick(final ServerLevel level, final BlockPos pos, final BlockState state,
                                  final BatteryBlockEntity entity) {
        entity.storage.reconfigure(entity.capacity(), entity.transferFePerTick());

        // Push out of every OUTPUT face. Loop-free by construction: cables never receive
        // from batteries here, so a battery can never feed another battery's buffer.
        final int budget = entity.transferFePerTick();
        int pushed = 0;
        for (final Direction dir : Direction.values()) {
            if (pushed >= budget || entity.storage.getAmountAsInt() <= 0) {
                break;
            }
            if (entity.io[dir.ordinal()] != EnergyIoMode.OUTPUT) {
                continue;
            }
            if (!entity.isLoopFreePushTarget(level, pos, dir)) {
                continue;
            }
            final EnergyHandler target = entity.cacheFor(level, dir).getCapability();
            if (target == null) {
                continue;
            }
            try (Transaction tx = Transaction.open(null)) {
                pushed += EnergyHandlerUtil.move(entity.storage, target, budget - pushed, tx);
                tx.commit();
            }
        }

        // Fill stage in the blockstate (visual bolt fill); only written on change.
        final int stage = chargeStage(entity.storage.getAmountAsInt(), entity.capacity());
        if (stage != entity.lastChargeStage && state.getValue(BatteryBlock.CHARGE) != stage) {
            entity.lastChargeStage = stage;
            level.setBlock(pos, state.setValue(BatteryBlock.CHARGE, stage), 2);
        }
    }

    /**
     * Anti-looping rule: never push into an energy cable or another battery. Cables
     * deliver <em>to</em> us (their insert path), and battery→battery transfer is exactly
     * the loop the spec calls out — disallowing it here makes battery cycles impossible
     * while leaving generators (which do feed batteries) as the only energy sources on a
     * cable network.
     */
    private boolean isLoopFreePushTarget(final ServerLevel level, final BlockPos pos, final Direction dir) {
        final BlockState neighbour = level.getBlockState(pos.relative(dir));
        return !(neighbour.getBlock() instanceof EnergyCableBlock)
                && !(neighbour.getBlock() instanceof BatteryBlock);
    }

    /** Fill stage 0..15 for the bolt texture: proportional, non-zero whenever stored. */
    static int chargeStage(final int stored, final int capacity) {
        if (stored <= 0 || capacity <= 0) {
            return 0;
        }
        return (int) Math.min(15L, (long) stored * 16 / capacity);
    }

    // ------------------------------------------------------------------ persistence

    @Override
    protected void saveAdditional(final ValueOutput output) {
        super.saveAdditional(output);
        this.storage.serialize(output);
        output.putInt("lava_io", GeneratorBlockEntity.packIo(this.io));
    }

    @Override
    protected void loadAdditional(final ValueInput input) {
        super.loadAdditional(input);
        this.storage.deserialize(input);
        GeneratorBlockEntity.unpackIo(input.getIntOr("lava_io", 0), this.io);
        // force a blockstate re-sync of the fill stage after load (the stage lives in
        // the state, which the chunk load already restored, but config capacity may
        // have shifted the stored-amount-to-stage mapping since save)
        this.lastChargeStage = -1;
    }

    // ------------------------------------------------------------------ Jade tooltip support

    /**
     * Snapshot of the live stats Jade shows when looking at one of the batteries.
     * {@code ioPacked} is six 2-bit {@link EnergyIoMode} ordinals (see
     * {@link GeneratorBlockEntity#packIo}) — the client unpacks it to summarise sides.
     */
    public record BatteryStats(int energyStored, int capacity, int transferFePerTick, int ioPacked) {
    }

    public BatteryStats jadeStats() {
        return new BatteryStats(getEnergyStored(), capacity(), transferFePerTick(),
                GeneratorBlockEntity.packIo(this.io));
    }

    /** Test/inspection helper: set the stored FE directly (clamped to capacity). */
    public void setEnergyForTesting(final int amount) {
        storage.setEnergyDirectly(Math.max(0, Math.min(capacity(), amount)));
        setChanged();
    }

    // ------------------------------------------------------------------ handler pieces

    /** Live-resizable FE store; its energy field is the battery's whole state. */
    private static final class StorageHandler extends SimpleEnergyHandler {
        StorageHandler(final int capacity, final int rate) {
            super(capacity, rate, rate, 0);
        }

        void reconfigure(final int capacity, final int rate) {
            this.capacity = capacity;
            this.maxInsert = rate;
            this.maxExtract = rate;
            if (this.energy > this.capacity) {
                this.energy = this.capacity;
            }
        }

        void setEnergyDirectly(final int amount) {
            this.energy = amount;
        }
    }

    /** INPUT faces accept only; OUTPUT faces give only; extraction from INPUT is refused. */
    private final class FaceHandler implements EnergyHandler {
        private final boolean canInsert;
        private final boolean canExtract;

        FaceHandler(final boolean canInsert, final boolean canExtract) {
            this.canInsert = canInsert;
            this.canExtract = canExtract;
        }

        @Override
        public long getAmountAsLong() {
            return storage.getAmountAsLong();
        }

        @Override
        public long getCapacityAsLong() {
            return storage.getCapacityAsLong();
        }

        @Override
        public int insert(final int amount,
                          final net.neoforged.neoforge.transfer.transaction.TransactionContext transaction) {
            return canInsert ? storage.insert(amount, transaction) : 0;
        }

        @Override
        public int extract(final int amount,
                           final net.neoforged.neoforge.transfer.transaction.TransactionContext transaction) {
            return canExtract ? storage.extract(amount, transaction) : 0;
        }
    }
}
