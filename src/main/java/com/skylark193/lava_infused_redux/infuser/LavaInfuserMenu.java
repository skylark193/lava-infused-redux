package com.skylark193.lava_infused_redux.infuser;

import java.util.Arrays;

import com.skylark193.lava_infused_redux.LavaInfusedRedux;
import com.skylark193.lava_infused_redux.machine.SyncedContainerData;
import com.skylark193.lava_infused_redux.material.LavaInfusedMaterial;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractFurnaceMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.RecipeBookType;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipePropertySet;

/**
 * Menu for every Lava-Infuser tier. Mirrors {@code LavaFurnaceMenu}: vanilla furnace
 * layout/quick-move behaviour plus a bonus output slot (menu index 39, behind the hotbar
 * slots so vanilla's quick-move ranges keep working) and three extra synced data slots
 * (indices 4-6: speed percent, items-left-to-burn, bonus-fuel flag) driving the info
 * fly-out; the block entity's seven-value {@link ContainerData} is presented to vanilla's
 * four-slot assertion as a core view plus a three-value tail view via {@code addDataSlots},
 * both {@link SyncedContainerData}s so client-derived stats read the server truth.
 *
 * <p>Two infuser-specific differences: the recipe type is
 * {@code lava_infused_redux:infusing} (so vanilla's server-side machinery references the
 * infusing type), and {@link #canSmelt(ItemStack)} is overridden to test the six infusable
 * vanilla inputs directly — the vanilla furnace's {@link RecipePropertySet} keys are a
 * hardcoded vanilla-only set mods cannot extend, and 26.1 clients hold no recipe objects to
 * look up; the block entity's server-side infusing check is what actually gates processing,
 * this override only steers shift-click routing.</p>
 */
public final class LavaInfuserMenu extends AbstractFurnaceMenu {
    /** The six vanilla inputs our generated infusing recipes accept (see {@link #canSmelt}). */
    private static final Ingredient INFUSABLE_INPUTS = Ingredient.of(
            Arrays.stream(LavaInfusedMaterial.values()).map(LavaInfusedMaterial::vanillaItem));

    /** Menu slot index of the bonus output: after super's 3 machine + 36 player slots. */
    public static final int BONUS_MENU_SLOT = 39;
    /** GUI position of the bonus output slot, beside the vanilla result slot (116, 35). */
    public static final int BONUS_SLOT_X = 138;
    public static final int BONUS_SLOT_Y = 35;

    private final LavaInfuserTier tier;
    private final ContainerData coreData;
    private final ContainerData extendedData;

    /** Fallback constructor (no block entity available, e.g. broken world data). */
    public LavaInfuserMenu(final int containerId, final Inventory inventory, final LavaInfuserTier tier) {
        super(LavaInfusedRedux.infuserMenuTypeFor(tier), LavaInfusedRedux.INFUSING.get(),
                RecipePropertySet.FURNACE_INPUT, RecipeBookType.FURNACE, containerId, inventory);
        this.tier = tier;
        this.coreData = new SimpleContainerData(4);
        this.extendedData = new SimpleContainerData(3);
        addBonusSlot(new SimpleContainer(1));
        this.addDataSlots(this.extendedData);
    }

    public LavaInfuserMenu(final int containerId, final Inventory inventory,
                           final LavaInfuserBlockEntity blockEntity) {
        // the core data view must be the SAME object super registers and our getters read,
        // so build it before delegating (chained-constructor trick)
        this(containerId, inventory, blockEntity.getTier(), blockEntity,
                new SyncedContainerData(blockEntity.getInfuserData(), 0, 4,
                        inventory.player.level().isClientSide()));
    }

    private LavaInfuserMenu(final int containerId, final Inventory inventory, final LavaInfuserTier tier,
                            final LavaInfuserBlockEntity blockEntity, final SyncedContainerData coreData) {
        // vanilla's constructor asserts a 3-slot container, but our block entity carries the
        // fourth (bonus) slot — hand it a three-slot proxy over slots 0-2 instead; the bonus
        // slot below is attached to the real block entity.
        super(LavaInfusedRedux.infuserMenuTypeFor(tier), LavaInfusedRedux.INFUSING.get(),
                RecipePropertySet.FURNACE_INPUT, RecipeBookType.FURNACE,
                containerId, inventory, coreContainer(blockEntity), coreData);
        this.tier = tier;
        this.coreData = coreData;
        this.extendedData = new SyncedContainerData(blockEntity.getInfuserData(), 4, 3,
                inventory.player.level().isClientSide());
        addBonusSlot(blockEntity);
        this.addDataSlots(this.extendedData);
    }

    /**
     * Bonus output slot, added after {@code super} so it lands behind the player slots and
     * vanilla's furnace quick-move ranges (machine 0-2, player 3-38) stay untouched. Takes
     * its backing container from the caller: the block entity in the real menu, a lone
     * {@link SimpleContainer} in the fallback so the slot count still matches packets.
     */
    private void addBonusSlot(final Container container) {
        this.addSlot(new Slot(container, container instanceof LavaInfuserBlockEntity
                ? LavaInfuserBlockEntity.SLOT_BONUS : 0, BONUS_SLOT_X, BONUS_SLOT_Y) {
            @Override
            public boolean mayPlace(final ItemStack stack) {
                return false;
            }
        });
    }

    /** Three-slot view of the infuser's vanilla slots (input/fuel/result), all else delegated. */
    private static Container coreContainer(final LavaInfuserBlockEntity infuser) {
        return new Container() {
            @Override
            public int getContainerSize() {
                return 3;
            }

            @Override
            public boolean isEmpty() {
                return infuser.isEmpty();
            }

            @Override
            public ItemStack getItem(final int slot) {
                return infuser.getItem(slot);
            }

            @Override
            public ItemStack removeItem(final int slot, final int count) {
                return infuser.removeItem(slot, count);
            }

            @Override
            public ItemStack removeItemNoUpdate(final int slot) {
                return infuser.removeItemNoUpdate(slot);
            }

            @Override
            public void setItem(final int slot, final ItemStack stack) {
                infuser.setItem(slot, stack, false);
            }

            @Override
            public void setChanged() {
                infuser.setChanged();
            }

            @Override
            public boolean stillValid(final Player player) {
                return infuser.stillValid(player);
            }

            @Override
            public void clearContent() {
                infuser.clearContent();
            }
        };
    }

    public LavaInfuserTier getTier() {
        return tier;
    }

    /** Current infusing speed of the open infuser, as a percentage of its base. */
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

    /** Seconds of fuel left in the open infuser. */
    public int getFuelSeconds() {
        return coreData.get(0) / 20;
    }

    /** Seconds a single item takes to infuse at the current speed (0 when idle). */
    public double getCookSeconds() {
        final int total = coreData.get(3);
        // totals are tracked ×100 (see LavaInfuserBlockEntity.TICK_SCALE); dividing by the
        // synced speed percent turns them into real ticks, then /20 into seconds
        return total <= 0 ? 0.0 : total / (double) Math.max(1, getSpeedPercent()) / 20.0;
    }

    /**
     * Infusable-input test for shift-click routing (vanilla's input {@link Slot} itself has
     * no placement gate, and the block entity's recipe check is independent, so this only
     * decides where pressed items land). {@link RecipePropertySet}s are a hardcoded vanilla
     * set mods cannot extend, and 26.1 clients hold no recipe objects at all (only display
     * data), so the menu cannot look up infusing recipes the way the server-side block
     * entity does. The static set matches exactly what the six generated infusing recipes
     * accept; a datapack that adds its own infusing input still works via manual placement,
     * it just does not auto-route on shift-click.
     */
    @Override
    protected boolean canSmelt(final ItemStack stack) {
        return INFUSABLE_INPUTS.test(stack);
    }

    @Override
    public ItemStack quickMoveStack(final Player player, final int slotIndex) {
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
}
