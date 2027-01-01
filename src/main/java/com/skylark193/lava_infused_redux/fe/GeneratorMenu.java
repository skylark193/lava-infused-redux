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
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/**
 * Menu shared by every generator tier: the one fuel slot plus the 36 player slots, with
 * seven synced data values (index-identical to {@link GeneratorBlockEntity}'s
 * {@code DATA_*}) driving the GUI energy bar, the burn flame and the info fly-out.
 *
 * <p>Face configuration: six GUI buttons send {@link #clickMenuButton(Player, int)} ids
 * {@link #FACE_BUTTON_BASE}..{@code +5}; on the server each cycles that face of the open
 * generator through In → Out → In/Out → Off, exactly like the in-world sneak-click. The
 * new state rides back to the client in the per-tick data sync.</p>
 */
public final class GeneratorMenu extends AbstractContainerMenu {
    public static final int FUEL_SLOT = 0;
    /** GUI position of the fuel slot. */
    public static final int FUEL_SLOT_X = 56;
    public static final int FUEL_SLOT_Y = 36;
    /** Face button ids: {@code FACE_BUTTON_BASE + Direction.ordinal()} (clickMenuButton). */
    public static final int FACE_BUTTON_BASE = 1;

    /** Index of the first player-inventory slot (machine slots are just the fuel slot). */
    private static final int PLAYER_SLOT_START = 1;
    private static final int PLAYER_SLOT_END = PLAYER_SLOT_START + 36;

    private final GeneratorTier tier;
    private final Container generator;
    @Nullable
    private final GeneratorBlockEntity blockEntity;
    private final ContainerData data;
    private final Level level;

    /** Fallback constructor (no block entity available, e.g. broken world data). */
    public GeneratorMenu(final int containerId, final Inventory inventory, final GeneratorTier tier) {
        super(LavaInfusedRedux.generatorMenuTypeFor(tier), containerId);
        this.tier = tier;
        this.generator = new SimpleContainer(1);
        this.blockEntity = null;
        this.data = new SimpleContainerData(GeneratorBlockEntity.DATA_COUNT);
        this.level = inventory.player.level();
        addGeneratorContent(inventory);
    }

    public GeneratorMenu(final int containerId, final Inventory inventory,
                         final GeneratorBlockEntity blockEntity) {
        super(LavaInfusedRedux.generatorMenuTypeFor(blockEntity.getTier()), containerId);
        this.tier = blockEntity.getTier();
        this.generator = blockEntity;
        this.blockEntity = blockEntity;
        checkContainerDataCount(blockEntity.getData(), GeneratorBlockEntity.DATA_COUNT);
        // stored FE/capacity/rates are server-derived (live config + burn state): the
        // client-side SyncedContainerData caches what the server pushes each tick
        this.data = new SyncedContainerData(blockEntity.getData(), 0,
                GeneratorBlockEntity.DATA_COUNT, inventory.player.level().isClientSide());
        this.level = inventory.player.level();
        addGeneratorContent(inventory);
    }

    private void addGeneratorContent(final Inventory inventory) {
        this.addSlot(new Slot(this.generator, GeneratorBlockEntity.SLOT_FUEL,
                FUEL_SLOT_X, FUEL_SLOT_Y) {
            @Override
            public boolean mayPlace(final ItemStack stack) {
                return GeneratorBlockEntity.isFuel(level, stack);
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

    public GeneratorTier getTier() {
        return tier;
    }

    /** Position of the open generator, or {@code null} on the fallback menu (no block entity). */
    public @Nullable BlockPos getBlockPos() {
        return blockEntity == null ? null : blockEntity.getBlockPos();
    }

    // ------------------------------------------------------------------ synced stats

    public int getEnergyStored() {
        return data.get(GeneratorBlockEntity.DATA_ENERGY);
    }

    public int getBufferCapacity() {
        return data.get(GeneratorBlockEntity.DATA_CAPACITY);
    }

    /** Live generation FE/t (already includes the Lava-coal bonus while it burns). */
    public int getFePerTick() {
        return data.get(GeneratorBlockEntity.DATA_FE_PER_TICK);
    }

    public int getTransferFePerTick() {
        return data.get(GeneratorBlockEntity.DATA_TRANSFER);
    }

    /** Seconds of fuel left in the open generator. */
    public int getFuelSeconds() {
        return data.get(GeneratorBlockEntity.DATA_LIT_TIME) / 20;
    }

    public boolean isLit() {
        return data.get(GeneratorBlockEntity.DATA_LIT_TIME) > 0;
    }

    public boolean isBonusFuelActive() {
        return getBonusPercent() > 0;
    }

    /** Lava-coal output bonus percent for the active fuel cycle (0 when none). */
    public int getBonusPercent() {
        return data.get(GeneratorBlockEntity.DATA_BONUS_ACTIVE);
    }

    /** Buffer fill 0..1 for the GUI energy bar. */
    public float getEnergyFill() {
        final int capacity = getBufferCapacity();
        return capacity > 0
                ? Mth.clamp(getEnergyStored() / (float) capacity, 0.0F, 1.0F) : 0.0F;
    }

    /** Six 2-bit face modes (see {@link EnergyIoMode#pack}). */
    public int getIoPacked() {
        return data.get(GeneratorBlockEntity.DATA_IO_PACKED);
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
            if (index == FUEL_SLOT) {
                // fuel slot -> player inventory
                if (!this.moveItemStackTo(slotStack, PLAYER_SLOT_START, PLAYER_SLOT_END, true)) {
                    return original;
                }
            } else if (isFuel(slotStack)) {
                // shift-click fuel straight into the machine
                if (!this.moveItemStackTo(slotStack, FUEL_SLOT, FUEL_SLOT + 1, false)) {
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

    private boolean isFuel(final ItemStack stack) {
        return GeneratorBlockEntity.isFuel(this.level, stack);
    }
}
