package com.skylark193.lava_infused_redux.crusher;

import com.skylark193.lava_infused_redux.LavaInfusedRedux;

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
 * Menu shared by every crusher tier: a raw-ore input slot, a dust output slot (furnace-style
 * left-to-right layout), and the usual player inventory. Three synced data values drive the
 * progress bar: progress ticks, total ticks (constant), and the configured speed percent.
 */
public final class CrusherMenu extends AbstractContainerMenu {
    public static final int INPUT_SLOT = 0;
    public static final int OUTPUT_SLOT = 1;

    private final CrusherTier tier;
    private final Container crusher;
    @Nullable
    private final CrusherBlockEntity blockEntity;
    private final ContainerData data;

    /** Fallback constructor (no block entity available, e.g. broken world data). */
    public CrusherMenu(final int containerId, final Inventory inventory, final CrusherTier tier) {
        super(LavaInfusedRedux.crusherMenuTypeFor(tier), containerId);
        this.tier = tier;
        this.crusher = new SimpleContainer(2);
        this.blockEntity = null;
        this.data = new SimpleContainerData(3);
        addCrusherContent(inventory);
    }

    public CrusherMenu(final int containerId, final Inventory inventory,
                       final CrusherBlockEntity blockEntity) {
        super(LavaInfusedRedux.crusherMenuTypeFor(blockEntity.getTier()), containerId);
        this.tier = blockEntity.getTier();
        this.crusher = blockEntity;
        this.blockEntity = blockEntity;
        this.data = blockEntity.getData();
        checkContainerDataCount(this.data, 3);
        addCrusherContent(inventory);
    }

    private void addCrusherContent(final Inventory inventory) {
        this.addSlot(new Slot(this.crusher, CrusherBlockEntity.SLOT_INPUT, 56, 35));
        this.addSlot(new Slot(this.crusher, CrusherBlockEntity.SLOT_OUTPUT, 116, 35) {
            @Override
            public boolean mayPlace(final ItemStack stack) {
                return false;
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

    public CrusherTier getTier() {
        return tier;
    }

    /** Current configured crushing speed of the open crusher, as a percentage. */
    public int getSpeedPercent() {
        return data.get(CrusherBlockEntity.DATA_SPEED);
    }

    /** Progress ticks of the item currently being crushed (0 when idle). */
    public int getProgress() {
        return data.get(CrusherBlockEntity.DATA_PROGRESS);
    }

    /** Total ticks one crush takes at 100% speed (constant, scaled by {@code TICK_SCALE}). */
    public int getTotal() {
        return data.get(CrusherBlockEntity.DATA_TOTAL);
    }

    /** Seconds a single item takes to crush at the current speed. */
    public double getCrushSeconds() {
        return getTotal() / (double) Math.max(1, getSpeedPercent()) / 20.0;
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
            if (index <= OUTPUT_SLOT) {
                // crusher slots -> player inventory
                if (!this.moveItemStackTo(slotStack, 2, 38, true)) {
                    return original;
                }
            } else if (index <= 37) {
                // player inventory -> input slot
                if (!this.moveItemStackTo(slotStack, INPUT_SLOT, INPUT_SLOT + 1, false)) {
                    return original;
                }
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
