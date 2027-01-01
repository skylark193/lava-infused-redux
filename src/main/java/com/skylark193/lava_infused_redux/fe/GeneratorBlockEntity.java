package com.skylark193.lava_infused_redux.fe;

import java.util.EnumMap;
import java.util.Map;

import com.skylark193.lava_infused_redux.Config;
import com.skylark193.lava_infused_redux.machine.MachineBonus;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.FuelValues;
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
 * A tiered Lava-Infused Generator: burns any vanilla furnace fuel (into the GUI's fuel
 * slot, or hoppered in from any side) and converts the burn into Forge Energy at the
 * tier's configured FE/t. Energy collects in an internal buffer (ten ticks of the
 * tier's transfer) and is pushed each tick out of every {@link EnergyIoMode#OUTPUT}
 * face — into cable networks, batteries or any other mod's machine — up to the tier's
 * transfer rate in total. Faces are Out/Off only: a generator is a source and refuses
 * every incoming insert, so it can never be back-fed.
 *
 * <p>Generation pauses while the buffer is full (the burn timer freezes rather than
 * wasting fuel, mirroring how the furnaces never light onto a full output). Lava-Infused
 * Coal burns {@code +bonus%} longer here and multiplies FE output by the same bonus —
 * the generator's take on the mod's bonus fuel; the percent is a per-tier config option.</p>
 *
 * <p>26.1 note: "Forge Energy" is NeoForge's {@link EnergyHandler} capability
 * ({@link Capabilities.Energy#BLOCK}) — the legacy {@code IEnergyStorage} interface is
 * deprecated for removal in 21.9+; FE units and interop are unchanged.</p>
 */
public final class GeneratorBlockEntity extends BlockEntity implements WorldlyContainer, MenuProvider {
    /** The one fuel slot; hopper-facing and GUI-facing alike. */
    public static final int SLOT_FUEL = 0;

    // Synced data for the GUI bar / info fly-out, index-identical to GeneratorMenu.
    public static final int DATA_ENERGY = 0;
    public static final int DATA_CAPACITY = 1;
    public static final int DATA_FE_PER_TICK = 2;
    public static final int DATA_TRANSFER = 3;
    public static final int DATA_LIT_TIME = 4;
    public static final int DATA_IO_PACKED = 5;
    public static final int DATA_BONUS_ACTIVE = 6;
    public static final int DATA_COUNT = 7;

    private final GeneratorTier tier;
    private final NonNullList<ItemStack> items = NonNullList.withSize(1, ItemStack.EMPTY);

    private int litTimeRemaining;
    /** True while the current fuel cycle burns Lava-Infused Coal (output + burn bonus). */
    private boolean bonusFuelActive;

    private final ContainerData dataAccess = new ContainerData() {
        @Override
        public int get(final int dataId) {
            return switch (dataId) {
                case DATA_ENERGY -> GeneratorBlockEntity.this.buffer.getAmountAsInt();
                case DATA_CAPACITY -> GeneratorBlockEntity.this.bufferCapacity();
                case DATA_FE_PER_TICK -> GeneratorBlockEntity.this.effectiveGenerationFePerTick();
                case DATA_TRANSFER -> GeneratorBlockEntity.this.transferFePerTick();
                case DATA_LIT_TIME -> GeneratorBlockEntity.this.litTimeRemaining;
                case DATA_IO_PACKED -> EnergyIoMode.pack(GeneratorBlockEntity.this.io);
                // percent while the bonus cycle runs, 0 when it doesn't: one value covers
                // both "is the bonus on" and "by how much" for the GUI fly-out
                case DATA_BONUS_ACTIVE -> GeneratorBlockEntity.this.bonusFuelActive
                        ? Config.generatorCoalBonus(GeneratorBlockEntity.this.tier) : 0;
                default -> 0;
            };
        }

        @Override
        public void set(final int dataId, final int value) {
            // ContainerData contract: all indices are server-derived and menus read
            // through SyncedContainerData's client cache, so these writes are unused.
        }

        @Override
        public int getCount() {
            return DATA_COUNT;
        }
    };

    /** Live-resizable output buffer; its energy field IS this machine's stored FE. */
    private final BufferHandler buffer;

    /** Per-face IO config, indexed by {@link Direction#ordinal()}. */
    private final EnergyIoMode[] io = new EnergyIoMode[6];

    // Caches of the adjacent handler per face; created lazily (server side only) and
    // self-invalidating: BlockCapabilityCache tracks capability and block changes itself.
    private final Map<Direction, BlockCapabilityCache<EnergyHandler, Direction>> neighbourCaches =
            new EnumMap<>(Direction.class);

    public GeneratorBlockEntity(final BlockEntityType<?> type, final BlockPos pos,
                                final BlockState state, final GeneratorTier tier) {
        super(type, pos, state);
        this.tier = tier;
        // sized for the tier immediately: placement restores FE components before the
        // first tick, so a base-sized buffer here would silently shrink carried energy
        this.buffer = new BufferHandler(bufferCapacity(), transferFePerTick());
        java.util.Arrays.fill(this.io, EnergyIoMode.OUTPUT);
    }

    public GeneratorTier getTier() {
        return tier;
    }

    // ------------------------------------------------------------------ energy

    /** Configured generation FE/t, including the Lava-coal bonus while it burns. */
    public int effectiveGenerationFePerTick() {
        final int base = Config.generatorGeneration(tier);
        return bonusFuelActive ? base * (100 + Config.generatorCoalBonus(tier)) / 100 : base;
    }

    /** Configured total FE/t this generator can push out across its faces. */
    public int transferFePerTick() {
        return Config.generatorTransfer(tier);
    }

    /** Output buffer ceiling: ten ticks of the busier of generation and transfer. */
    public int bufferCapacity() {
        return 10 * Math.max(Config.generatorGeneration(tier), Config.generatorTransfer(tier));
    }

    public int getEnergyStored() {
        return buffer.getAmountAsInt();
    }

    /**
     * The face this generator exposes as an energy handler. A generator is a source
     * only: every live face is OUTPUT (give-only) or OFF (no handler), so incoming
     * inserts are always refused — a generator can never accept power.
     */
    public @Nullable EnergyHandler getEnergyHandler(final @Nullable Direction face) {
        if (face == null) {
            return null;
        }
        return io[face.ordinal()] == EnergyIoMode.OFF ? null : new FaceHandler();
    }

    public EnergyIoMode ioMode(final Direction face) {
        return io[face.ordinal()];
    }

    /** Cycle one face OUTPUT → OFF → OUTPUT; generators only ever offer those two modes. */
    public EnergyIoMode cycleIoMode(final Direction face) {
        io[face.ordinal()] = io[face.ordinal()].outputOnlyNext();
        setChanged();
        return io[face.ordinal()];
    }

    /** Normalise a loaded/carried face config: legacy INPUT/IN_OUT faces become OUTPUT. */
    private void normalizeSourceFaces() {
        for (int i = 0; i < io.length; i++) {
            if (io[i] != EnergyIoMode.OFF) {
                io[i] = EnergyIoMode.OUTPUT;
            }
        }
    }

    private BlockCapabilityCache<EnergyHandler, Direction> cacheFor(final ServerLevel level,
                                                                    final Direction dir) {
        return neighbourCaches.computeIfAbsent(dir, d -> BlockCapabilityCache.create(
                Capabilities.Energy.BLOCK, level, worldPosition.relative(d), d.getOpposite()));
    }

    // ------------------------------------------------------------------ menu

    public ContainerData getData() {
        return dataAccess;
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("lava_infused_redux.container." + tier.containerKey());
    }

    @Override
    public AbstractContainerMenu createMenu(final int containerId, final Inventory inventory,
                                            final Player player) {
        return new GeneratorMenu(containerId, inventory, this);
    }

    // --------------------------------------------------- carry FE + faces through drops

    /**
     * Break persistence: the drop carries the stored FE and the six-face config as data
     * components (loot copies exactly these two — never the fuel slot, whose contents
     * spill on break). Placement re-applies them via
     * {@link #applyImplicitComponents(net.minecraft.core.component.DataComponentGetter)}.
     */
    @Override
    protected void collectImplicitComponents(final DataComponentMap.Builder builder) {
        builder.set(FeDataComponents.FE_ENERGY, this.buffer.getAmountAsInt());
        builder.set(FeDataComponents.FE_IO, EnergyIoMode.pack(this.io));
    }

    @Override
    protected void applyImplicitComponents(final DataComponentGetter components) {
        final Integer energy = components.get(FeDataComponents.FE_ENERGY);
        if (energy != null && energy > 0) {
            this.buffer.set(Math.min(energy, bufferCapacity()));
        }
        final Integer ioPacked = components.get(FeDataComponents.FE_IO);
        if (ioPacked != null) {
            EnergyIoMode.unpack(ioPacked, this.io);
            normalizeSourceFaces();
        }
    }

    // ------------------------------------------------------------------ fuel

    /** True when the stack can burn in a generator (any vanilla-furnace fuel works). */
    public static boolean isFuel(final Level level, final ItemStack stack) {
        return !stack.isEmpty() && stack.getBurnTime(RecipeType.SMELTING, level.fuelValues()) > 0;
    }

    /** Burn time for one fuel stack: vanilla furnace fuel values; Lava-coal burns
     * {@code +bonus%} longer in generators (their bonus-fuel perk here). */
    private int getBurnDuration(final FuelValues fuelValues, final ItemStack stack) {
        final int base = stack.getBurnTime(RecipeType.SMELTING, fuelValues);
        if (base <= 0) {
            return 0;
        }
        return MachineBonus.isBonusFuel(stack)
                ? base * (100 + Config.generatorCoalBonus(tier)) / 100
                : base;
    }

    // ------------------------------------------------------------------ ticking

    public static void serverTick(final ServerLevel level, final BlockPos pos, final BlockState state,
                                  final GeneratorBlockEntity entity) {
        entity.buffer.reconfigure(entity.bufferCapacity(), entity.transferFePerTick());

        final ItemStack fuel = entity.items.get(SLOT_FUEL);
        final boolean bufferHasRoom = entity.buffer.getAmountAsInt() < entity.bufferCapacity();

        if (entity.litTimeRemaining > 0) {
            if (bufferHasRoom) {
                entity.litTimeRemaining--;
                // the transaction context is mandatory: SimpleEnergyHandler journals every
                // change through it (null would NPE in SnapshotJournal)
                try (Transaction tx = Transaction.open(null)) {
                    entity.buffer.insert(entity.effectiveGenerationFePerTick(), tx);
                    tx.commit();
                }
            }
            // buffer full: generation pauses and the burn timer freezes — no wasted fuel
        } else if (!fuel.isEmpty() && bufferHasRoom) {
            final int newLit = entity.getBurnDuration(level.fuelValues(), fuel);
            if (newLit > 0) {
                entity.litTimeRemaining = newLit;
                entity.bonusFuelActive = MachineBonus.isBonusFuel(fuel);
                fuel.shrink(1);
                entity.setChanged();
            }
        }

        // Push out of every OUTPUT face, sharing the tier's total per-tick budget.
        final int budget = entity.transferFePerTick();
        int pushed = 0;
        for (final Direction dir : Direction.values()) {
            if (pushed >= budget || entity.buffer.getAmountAsInt() <= 0) {
                break;
            }
            if (!entity.io[dir.ordinal()].isPushFace()) {
                continue;
            }
            final EnergyHandler target = entity.cacheFor(level, dir).getCapability();
            if (target == null) {
                continue;
            }
            try (Transaction tx = Transaction.open(null)) {
                pushed += EnergyHandlerUtil.move(entity.buffer, target, budget - pushed, tx);
                tx.commit();
            }
        }

        final boolean lit = entity.litTimeRemaining > 0;
        if (state.getValue(GeneratorBlock.ACTIVE) != lit) {
            level.setBlock(pos, state.setValue(GeneratorBlock.ACTIVE, lit), 3);
        }
        if (lit || pushed > 0) {
            entity.setChanged();
        }
    }

    // ------------------------------------------------------------------ persistence

    @Override
    protected void saveAdditional(final ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("lava_lit_time_remaining", this.litTimeRemaining);
        output.putBoolean("lava_bonus_fuel", this.bonusFuelActive);
        this.buffer.serialize(output);
        output.putInt("lava_io", EnergyIoMode.pack(this.io));
        ContainerHelper.saveAllItems(output, this.items);
    }

    @Override
    protected void loadAdditional(final ValueInput input) {
        super.loadAdditional(input);
        this.litTimeRemaining = input.getIntOr("lava_lit_time_remaining", 0);
        this.bonusFuelActive = this.litTimeRemaining > 0 && input.getBooleanOr("lava_bonus_fuel", false);
        this.buffer.deserialize(input);
        EnergyIoMode.unpack(input.getIntOr("lava_io", EnergyIoMode.packAll(EnergyIoMode.OUTPUT)),
                this.io);
        normalizeSourceFaces();
        ContainerHelper.loadAllItems(input, this.items);
    }


    // ------------------------------------------------------------------ container (hopper-facing)

    @Override
    public int getContainerSize() {
        return this.items.size();
    }

    @Override
    public ItemStack getItem(final int slot) {
        return this.items.get(slot);
    }

    @Override
    public void setItem(final int slot, final ItemStack stack) {
        this.items.set(slot, stack);
        this.setChanged();
    }

    @Override
    public ItemStack removeItem(final int slot, final int amount) {
        return this.items.get(slot).split(amount);
    }

    @Override
    public ItemStack removeItemNoUpdate(final int slot) {
        final ItemStack existing = this.items.get(slot);
        this.items.set(slot, ItemStack.EMPTY);
        return existing;
    }

    @Override
    public void clearContent() {
        this.items.clear();
    }

    @Override
    public boolean isEmpty() {
        return this.items.stream().allMatch(ItemStack::isEmpty);
    }

    @Override
    public int getMaxStackSize() {
        return 64;
    }

    @Override
    public boolean stillValid(final Player player) {
        return this.level != null
                && this.level.getBlockEntity(this.worldPosition) == this
                && player.distanceToSqr(this.worldPosition.getX() + 0.5,
                        this.worldPosition.getY() + 0.5, this.worldPosition.getZ() + 0.5) <= 64.0;
    }

    @Override
    public int[] getSlotsForFace(final Direction side) {
        return new int[]{SLOT_FUEL};
    }

    @Override
    public boolean canPlaceItemThroughFace(final int slot, final ItemStack stack, final @Nullable Direction side) {
        return slot == SLOT_FUEL && this.level != null && isFuel(this.level, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(final int slot, final ItemStack stack, final Direction side) {
        return false;
    }

    // ------------------------------------------------------------------ Jade tooltip support

    /**
     * Snapshot of the live stats Jade shows when looking at one of the generators.
     * {@code ioPacked} is the six-face Out/Off config (see {@link EnergyIoMode#pack}) —
     * the client reads the looked-at face's mode out of it.
     */
    public record GeneratorStats(int energyStored, int bufferCapacity, int fePerTick,
                                 int litTimeRemaining, int transferFePerTick, int ioPacked) {
    }

    public GeneratorStats jadeStats() {
        return new GeneratorStats(getEnergyStored(), bufferCapacity(),
                effectiveGenerationFePerTick(), litTimeRemaining, transferFePerTick(),
                EnergyIoMode.pack(this.io));
    }

    /** Test/inspection helper: seed the fuel slot directly. */
    public void setFuelForTesting(final ItemStack stack) {
        items.set(SLOT_FUEL, stack.copy());
        setChanged();
    }

    /** Test/inspection helper: set one face's mode directly. */
    public void setIoModeForTesting(final Direction face, final EnergyIoMode mode) {
        io[face.ordinal()] = mode;
        setChanged();
    }

    // ------------------------------------------------------------------ handler pieces

    /**
     * The generator's internal FE buffer. Capacity and the per-operation transfer limit
     * follow the config live (cheap field writes; the journal machinery comes from
     * {@link SimpleEnergyHandler} so external transactions roll back correctly).
     *
     * <p>Both clamp fields must be re-set with the capacity: {@code SimpleEnergyHandler}
     * clamps every insert to {@code maxInsert} and every extract to {@code maxExtract},
     * so leaving them at the constructor's base-tier 256 would silently run every tier at
     * base-tier rates. The only inserts are the generator's own per-tick production (the
     * faces refuse external ones), so {@code maxInsert} just needs headroom; extraction
     * is capped at the live bus rate.</p>
     */
    private static final class BufferHandler extends SimpleEnergyHandler {
        BufferHandler(final int capacity, final int transferFePerTick) {
            super(capacity, capacity, transferFePerTick, 0);
        }

        void reconfigure(final int capacity, final int transferFePerTick) {
            this.capacity = Math.max(capacity, this.energy);
            this.maxInsert = this.capacity;
            this.maxExtract = Math.max(1, transferFePerTick);
        }
    }

    /**
     * A face's view of the buffer: give-only. Inserts are always refused — a generator is
     * a source and never a sink, so no neighbour, cable network or mod can push energy
     * into it through any face. Extraction through an OUTPUT face still works, which is
     * how pull-style consumers drain generators directly.
     */
    private final class FaceHandler implements EnergyHandler {
        @Override
        public long getAmountAsLong() {
            return buffer.getAmountAsLong();
        }

        @Override
        public long getCapacityAsLong() {
            return buffer.getCapacityAsLong();
        }

        @Override
        public int insert(final int amount, final net.neoforged.neoforge.transfer.transaction.TransactionContext transaction) {
            return 0;
        }

        @Override
        public int extract(final int amount, final net.neoforged.neoforge.transfer.transaction.TransactionContext transaction) {
            return buffer.extract(amount, transaction);
        }
    }
}
