package com.skylark193.lava_infused_redux.furnace;

import com.skylark193.lava_infused_redux.LavaInfusedRedux;

import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractFurnaceMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.RecipeBookType;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipePropertySet;
import net.minecraft.world.item.crafting.RecipeType;

/**
 * Menu for every Lava-Infused furnace tier. Identical layout/quick-move/recipe-book
 * behaviour to the vanilla furnace menu, plus a bonus output slot (menu index 39, behind
 * the hotbar slots so vanilla's quick-move ranges keep working) and three extra synced data
 * slots (indices 4-6: speed percent, items-left-to-burn, bonus-fuel flag) that drive the
 * info fly-out. Vanilla's constructor validates exactly four data slots, so the block
 * entity's seven-value {@link ContainerData} is presented as a four-value core view plus a
 * three-value tail view registered through {@code addDataSlots}.
 */
public final class LavaFurnaceMenu extends AbstractFurnaceMenu {
    /** Menu slot index of the bonus output: after super's 3 machine + 36 player slots. */
    public static final int BONUS_MENU_SLOT = 39;
    /** GUI position of the bonus output slot, beside the vanilla result slot (116, 35). */
    private static final int BONUS_SLOT_X = 138;
    private static final int BONUS_SLOT_Y = 35;

    private final LavaFurnaceTier tier;
    private final ContainerData coreData;
    private final ContainerData extendedData;

    /** Fallback constructor (no block entity available, e.g. broken world data). */
    public LavaFurnaceMenu(final int containerId, final Inventory inventory, final LavaFurnaceTier tier) {
        super(LavaInfusedRedux.menuTypeFor(tier), RecipeType.SMELTING, RecipePropertySet.FURNACE_INPUT,
                RecipeBookType.FURNACE, containerId, inventory);
        this.tier = tier;
        this.coreData = new SimpleContainerData(4);
        this.extendedData = new SimpleContainerData(3);
        addBonusSlot(new SimpleContainer(1));
        this.addDataSlots(this.extendedData);
    }

    public LavaFurnaceMenu(final int containerId, final Inventory inventory,
                           final LavaFurnaceBlockEntity blockEntity) {
        this(containerId, inventory, blockEntity.getTier(), blockEntity);
    }

    private LavaFurnaceMenu(final int containerId, final Inventory inventory, final LavaFurnaceTier tier,
                            final LavaFurnaceBlockEntity blockEntity) {
        // vanilla's constructor asserts a 3-slot container, but our block entity carries the
        // fourth (bonus) slot — hand it a three-slot proxy over slots 0-2 instead; the bonus
        // slot below is attached to the real block entity
        super(LavaInfusedRedux.menuTypeFor(tier), RecipeType.SMELTING,
                RecipePropertySet.FURNACE_INPUT, RecipeBookType.FURNACE,
                containerId, inventory, coreContainer(blockEntity), coreView(blockEntity.getFurnaceData()));
        this.tier = tier;
        this.coreData = coreView(blockEntity.getFurnaceData());
        this.extendedData = tailView(blockEntity.getFurnaceData());
        addBonusSlot(blockEntity);
        this.addDataSlots(this.extendedData);
    }

    /**
     * Bonus output slot, added after {@code super} so it lands behind the player slots and
     * vanilla's furnace quick-move ranges (machine 0-2, player 3-38) stay untouched. Takes
     * its backing container from the caller: the block entity in the real menu, a lone
     * {@link SimpleContainer} in the fallback so the slot count still matches packets.
     */
    private void addBonusSlot(final net.minecraft.world.Container container) {
        this.addSlot(new Slot(container, container instanceof LavaFurnaceBlockEntity
                ? LavaFurnaceBlockEntity.SLOT_BONUS : 0, BONUS_SLOT_X, BONUS_SLOT_Y) {
            @Override
            public boolean mayPlace(final ItemStack stack) {
                return false;
            }
        });
    }

    /** Three-slot view of the furnace's vanilla slots (input/fuel/result), all else delegated. */
    private static net.minecraft.world.Container coreContainer(final LavaFurnaceBlockEntity furnace) {
        return new net.minecraft.world.Container() {
            @Override
            public int getContainerSize() {
                return 3;
            }

            @Override
            public boolean isEmpty() {
                return furnace.isEmpty();
            }

            @Override
            public ItemStack getItem(final int slot) {
                return furnace.getItem(slot);
            }

            @Override
            public ItemStack removeItem(final int slot, final int count) {
                return furnace.removeItem(slot, count);
            }

            @Override
            public ItemStack removeItemNoUpdate(final int slot) {
                return furnace.removeItemNoUpdate(slot);
            }

            @Override
            public void setItem(final int slot, final ItemStack stack) {
                furnace.setItem(slot, stack, false);
            }

            @Override
            public void setChanged() {
                furnace.setChanged();
            }

            @Override
            public boolean stillValid(final net.minecraft.world.entity.player.Player player) {
                return furnace.stillValid(player);
            }

            @Override
            public void clearContent() {
                furnace.clearContent();
            }
        };
    }

    public LavaFurnaceTier getTier() {
        return tier;
    }

    /** Current smelting speed of the open furnace, as a percentage of vanilla. */
    public int getSpeedPercent() {
        return extendedData.get(0);
    }

    /** Whole items the current fuel can still finish at the current speed. */
    public int getItemsLeft() {
        return extendedData.get(1);
    }

    /** True while the current fuel is Lava-Infused Coal (speed + bonus-output cycle). */
    public boolean isBonusFuelActive() {
        return extendedData.get(2) != 0;
    }

    /** Seconds of fuel left in the open furnace. */
    public int getFuelSeconds() {
        return coreData.get(0) / 20;
    }

    /** Seconds a single item takes to smelt at the current speed (0 when idle). */
    public double getCookSeconds() {
        final int total = coreData.get(3);
        // totals are tracked ×100 (see LavaFurnaceBlockEntity.TICK_SCALE); dividing by the
        // synced speed percent turns them into real ticks, then /20 into seconds
        return total <= 0 ? 0.0 : total / (double) Math.max(1, getSpeedPercent()) / 20.0;
    }

    @Override
    public ItemStack quickMoveStack(final net.minecraft.world.entity.player.Player player, final int slotIndex) {
        if (slotIndex == BONUS_MENU_SLOT) {
            // vanilla's ranges stop at 38, so teach shift-click to empty the bonus slot
            // into the player inventory exactly like the result slot
            final Slot slot = this.slots.get(slotIndex);
            if (slot.hasItem()) {
                final ItemStack stack = slot.getItem();
                final ItemStack copy = stack.copy();
                if (!this.moveItemStackTo(stack, 3, 39, true)) {
                    return ItemStack.EMPTY;
                }
                if (stack.isEmpty()) {
                    slot.setByPlayer(ItemStack.EMPTY);
                } else {
                    slot.setChanged();
                }
                if (stack.getCount() == copy.getCount()) {
                    return ItemStack.EMPTY;
                }
                slot.onTake(player, stack);
                return copy;
            }
            return ItemStack.EMPTY;
        }
        return super.quickMoveStack(player, slotIndex);
    }

    private static ContainerData coreView(final ContainerData full) {
        return new ContainerData() {
            @Override
            public int get(final int index) {
                return full.get(index);
            }

            @Override
            public void set(final int index, final int value) {
                full.set(index, value);
            }

            @Override
            public int getCount() {
                return 4;
            }
        };
    }

    private static ContainerData tailView(final ContainerData full) {
        return new ContainerData() {
            @Override
            public int get(final int index) {
                return full.get(index + 4);
            }

            @Override
            public void set(final int index, final int value) {
                full.set(index + 4, value);
            }

            @Override
            public int getCount() {
                return 3;
            }
        };
    }
}
