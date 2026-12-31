package com.skylark193.lava_infused_redux.crusher;

import com.skylark193.lava_infused_redux.LavaInfusedRedux;
import com.skylark193.lava_infused_redux.machine.SyncedContainerData;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/**
 * Menu shared by every crusher tier, laid out exactly like the vanilla furnace (and the
 * Lava-Infused furnaces): raw-ore input above, fuel below, dust output right, plus a bonus
 * output slot beside it that only Lava-Infused Coal fuel fills. Fuel slots accept any furnace
 * fuel (plus the empty-bucket quirk). Seven synced data values drive the GUI burn/progress
 * bars and the info fly-out, index-identical to {@link CrusherBlockEntity}'s data.
 */
public final class CrusherMenu extends AbstractContainerMenu {
    public static final int INPUT_SLOT = 0;
    public static final int FUEL_SLOT = 1;
    public static final int OUTPUT_SLOT = 2;
    public static final int BONUS_SLOT = 3;
    /** GUI position of the bonus output slot, beside the result slot (116, 35). */
    public static final int BONUS_SLOT_X = 138;
    public static final int BONUS_SLOT_Y = 35;
    /** Index of the first player-inventory slot (machine slots are 0..3). */
    private static final int PLAYER_SLOT_START = 4;
    /** Exclusive end of the player-inventory slot range (36 slots). */
    private static final int PLAYER_SLOT_END = PLAYER_SLOT_START + 36;

    private final CrusherTier tier;
    private final Container crusher;
    @Nullable
    private final CrusherBlockEntity blockEntity;
    private final ContainerData data;
    private final Level level;

    /** Fallback constructor (no block entity available, e.g. broken world data). */
    public CrusherMenu(final int containerId, final Inventory inventory, final CrusherTier tier) {
        super(LavaInfusedRedux.crusherMenuTypeFor(tier), containerId);
        this.tier = tier;
        this.crusher = new SimpleContainer(4);
        this.blockEntity = null;
        this.data = new SimpleContainerData(CrusherBlockEntity.DATA_COUNT);
        this.level = inventory.player.level();
        addCrusherContent(inventory);
    }

    public CrusherMenu(final int containerId, final Inventory inventory,
                       final CrusherBlockEntity blockEntity) {
        super(LavaInfusedRedux.crusherMenuTypeFor(blockEntity.getTier()), containerId);
        this.tier = blockEntity.getTier();
        this.crusher = blockEntity;
        this.blockEntity = blockEntity;
        checkContainerDataCount(blockEntity.getData(), CrusherBlockEntity.DATA_COUNT);
        // the view caches the server's synced values on the client: speed/items-left/bonus
        // are server-derived and can't be recomputed from client block-entity state
        this.data = new SyncedContainerData(blockEntity.getData(), 0, CrusherBlockEntity.DATA_COUNT,
                inventory.player.level().isClientSide());
        this.level = inventory.player.level();
        addCrusherContent(inventory);
    }

    private void addCrusherContent(final Inventory inventory) {
        this.addSlot(new Slot(this.crusher, CrusherBlockEntity.SLOT_INPUT, 56, 17));
        this.addSlot(new Slot(this.crusher, CrusherBlockEntity.SLOT_FUEL, 56, 53) {
            @Override
            public boolean mayPlace(final ItemStack stack) {
                return isFuel(stack) || stack.is(Items.BUCKET); // empty bucket like vanilla
            }

            @Override
            public int getMaxStackSize(final ItemStack stack) {
                return stack.is(Items.BUCKET) ? 1 : super.getMaxStackSize(stack);
            }
        });
        this.addSlot(new Slot(this.crusher, CrusherBlockEntity.SLOT_OUTPUT, 116, 35) {
            @Override
            public boolean mayPlace(final ItemStack stack) {
                return false;
            }
        });
        // bonus output: filled only by the Lava-Infused Coal double-output roll
        this.addSlot(new Slot(this.crusher, CrusherBlockEntity.SLOT_BONUS, BONUS_SLOT_X, BONUS_SLOT_Y) {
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

    /** Seconds of fuel left in the open crusher. */
    public int getFuelSeconds() {
        return data.get(CrusherBlockEntity.DATA_LIT_TIME) / 20;
    }

    /** Whole items the current fuel can still finish at the current speed. */
    public int getItemsLeft() {
        return data.get(CrusherBlockEntity.DATA_ITEMS_LEFT);
    }

    /** True when the burn flame should show in the GUI. */
    public boolean isLit() {
        return data.get(CrusherBlockEntity.DATA_LIT_TIME) > 0;
    }

    /** True while the current fuel is Lava-Infused Coal (speed + bonus-output cycle). */
    public boolean isBonusFuelActive() {
        return data.get(CrusherBlockEntity.DATA_FUEL_BONUS) != 0;
    }

    /** Fuel burn progress 0..1 for the GUI's burn arrow (lit time / last total). */
    public float getLitProgress() {
        int litDuration = data.get(CrusherBlockEntity.DATA_LIT_TOTAL);
        if (litDuration == 0) {
            litDuration = 200;
        }
        return net.minecraft.util.Mth.clamp(data.get(CrusherBlockEntity.DATA_LIT_TIME) / (float) litDuration, 0.0F, 1.0F);
    }

    /** Crush progress 0..1 for the GUI's process arrow. */
    public float getBurnProgress() {
        final int current = data.get(CrusherBlockEntity.DATA_PROGRESS);
        final int total = data.get(CrusherBlockEntity.DATA_TOTAL);
        return total != 0 && current != 0
                ? net.minecraft.util.Mth.clamp(current / (float) total, 0.0F, 1.0F) : 0.0F;
    }

    private boolean isFuel(final ItemStack stack) {
        return CrusherBlockEntity.isFuel(this.level, stack);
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
            if (index == OUTPUT_SLOT || index == BONUS_SLOT) {
                // output slots -> player inventory
                if (!this.moveItemStackTo(slotStack, PLAYER_SLOT_START, PLAYER_SLOT_END, true)) {
                    return original;
                }
            } else if (index != INPUT_SLOT && index != FUEL_SLOT) {
                // player inventory: crushables to the input, fuel to the fuel slot,
                // otherwise just shuttle between the two inventory halves (vanilla pattern)
                if (isFuel(slotStack)) {
                    if (!this.moveItemStackTo(slotStack, FUEL_SLOT, FUEL_SLOT + 1, false)) {
                        return original;
                    }
                } else if (!this.moveItemStackTo(slotStack, INPUT_SLOT, INPUT_SLOT + 1, false)) {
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
