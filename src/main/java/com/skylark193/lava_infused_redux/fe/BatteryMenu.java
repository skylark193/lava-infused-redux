package com.skylark193.lava_infused_redux.fe;

import com.skylark193.lava_infused_redux.LavaInfusedRedux;
import com.skylark193.lava_infused_redux.machine.SyncedContainerData;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * Menu shared by every battery tier: the one charge slot (only items exposing an FE item
 * handler fit) plus the 36 player slots, with five synced data values (index-identical to
 * {@link BatteryBlockEntity}'s {@code DATA_*}) driving the GUI energy bar, the charging
 * indicator and the info fly-out.
 *
 * <p>Like the {@link GeneratorMenu}, six face buttons send {@code clickMenuButton} ids
 * {@link #FACE_BUTTON_BASE}..{@code +5} and cycle the open battery's faces In → Out →
 * In/Out → Off server-side.</p>
 */
public final class BatteryMenu extends AbstractContainerMenu {
    public static final int CHARGE_SLOT = 0;
    /**
     * GUI position of the charge slot: centred under the horizontal buffer gauge
     * (see {@code BatteryScreen} — the gauge spans the panel's upper area, the slot
     * sits directly beneath it).
     */
    public static final int CHARGE_SLOT_X = 79;
    public static final int CHARGE_SLOT_Y = 48;
    /** Face button ids: {@code FACE_BUTTON_BASE + Direction.ordinal()} (clickMenuButton). */
    public static final int FACE_BUTTON_BASE = 1;

    /** Index of the first player-inventory slot (machine slots are just the charge slot). */
    private static final int PLAYER_SLOT_START = 1;
    private static final int PLAYER_SLOT_END = PLAYER_SLOT_START + 36;

    private final BatteryTier tier;
    private final Container battery;
    @Nullable
    private final BatteryBlockEntity blockEntity;
    private final ContainerData data;

    /** Fallback constructor (no block entity available, e.g. broken world data). */
    public BatteryMenu(final int containerId, final Inventory inventory, final BatteryTier tier) {
        super(LavaInfusedRedux.batteryMenuTypeFor(tier), containerId);
        this.tier = tier;
        this.battery = new SimpleContainer(1);
        this.blockEntity = null;
        this.data = new SimpleContainerData(BatteryBlockEntity.DATA_COUNT);
        addBatteryContent(inventory);
    }

    public BatteryMenu(final int containerId, final Inventory inventory,
                       final BatteryBlockEntity blockEntity) {
        super(LavaInfusedRedux.batteryMenuTypeFor(blockEntity.getTier()), containerId);
        this.tier = blockEntity.getTier();
        this.battery = blockEntity;
        this.blockEntity = blockEntity;
        checkContainerDataCount(blockEntity.getData(), BatteryBlockEntity.DATA_COUNT);
        // FE/capacity/charge state are server-derived; the client caches the syncs
        this.data = new SyncedContainerData(blockEntity.getData(), 0,
                BatteryBlockEntity.DATA_COUNT, inventory.player.level().isClientSide());
        addBatteryContent(inventory);
    }

    private void addBatteryContent(final Inventory inventory) {
        this.addSlot(new Slot(this.battery, BatteryBlockEntity.SLOT_CHARGE,
                CHARGE_SLOT_X, CHARGE_SLOT_Y) {
            @Override
            public boolean mayPlace(final ItemStack stack) {
                return BatteryBlockEntity.isChargeable(stack);
            }
        });

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(inventory, col, 8 + col * 18, 142));
        }

        this.addDataSlots(this.data);
    }

    public BatteryTier getTier() {
        return tier;
    }

    /** Position of the open battery, or {@code null} on the fallback menu (no block entity). */
    public @Nullable BlockPos getBlockPos() {
        return blockEntity == null ? null : blockEntity.getBlockPos();
    }

    // ------------------------------------------------------------------ synced stats

    public int getEnergyStored() {
        return data.get(BatteryBlockEntity.DATA_ENERGY);
    }

    public int getCapacity() {
        return data.get(BatteryBlockEntity.DATA_CAPACITY);
    }

    public int getTransferFePerTick() {
        return data.get(BatteryBlockEntity.DATA_TRANSFER);
    }

    /** True while the charge slot holds a chargeable item and FE is flowing into it. */
    public boolean isCharging() {
        return data.get(BatteryBlockEntity.DATA_CHARGING) != 0;
    }

    /** Buffer fill 0..1 for the GUI energy bar. */
    public float getEnergyFill() {
        final int capacity = getCapacity();
        return capacity > 0
                ? Mth.clamp(getEnergyStored() / (float) capacity, 0.0F, 1.0F) : 0.0F;
    }

    /** Six 2-bit face modes (see {@link EnergyIoMode#pack}). */
    public int getIoPacked() {
        return data.get(BatteryBlockEntity.DATA_IO_PACKED);
    }

    public EnergyIoMode faceMode(final Direction face) {
        return EnergyIoMode.fromPacked(getIoPacked(), face.ordinal());
    }

    // ------------------------------------------------------------------ face buttons

    @Override
    public boolean clickMenuButton(final Player player, final int buttonId) {
        if (blockEntity == null || buttonId < FACE_BUTTON_BASE
                || buttonId >= FACE_BUTTON_BASE + Direction.values().length) {
            return false;
        }
        blockEntity.cycleIoMode(Direction.from3DDataValue(buttonId - FACE_BUTTON_BASE));
        return true;
    }

    @Override
    public boolean stillValid(final Player player) {
        return this.blockEntity == null || this.blockEntity.stillValid(player);
    }

    @Override
    public ItemStack quickMoveStack(final Player player, int index) {
        final ItemStack original = ItemStack.EMPTY;
        final Slot slot = this.slots.get(index);
        if (slot.hasItem()) {
            final ItemStack slotStack = slot.getItem();
            final ItemStack copy = slotStack.copy();
            if (index == CHARGE_SLOT) {
                // charge slot -> player inventory
                if (!this.moveItemStackTo(slotStack, PLAYER_SLOT_START, PLAYER_SLOT_END, true)) {
                    return original;
                }
            } else if (BatteryBlockEntity.isChargeable(slotStack)) {
                // shift-click a chargeable item straight into the battery
                if (!this.moveItemStackTo(slotStack, CHARGE_SLOT, CHARGE_SLOT + 1, false)) {
                    return original;
                }
            } else if (!this.moveItemStackTo(slotStack, PLAYER_SLOT_START, PLAYER_SLOT_END, false)) {
                return original;
            }
            if (slotStack.isEmpty()) {
                slot.set(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
            if (slotStack.getCount() == copy.getCount()) {
                return original;
            }
            slot.onTake(player, slotStack);
        }
        return original;
    }
}
