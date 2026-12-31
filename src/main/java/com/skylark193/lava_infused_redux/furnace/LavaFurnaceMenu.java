package com.skylark193.lava_infused_redux.furnace;

import com.skylark193.lava_infused_redux.LavaInfusedRedux;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractFurnaceMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.RecipeBookType;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.crafting.RecipePropertySet;
import net.minecraft.world.item.crafting.RecipeType;

/**
 * Menu for every Lava-Infused furnace tier. Identical layout/quick-move/recipe-book
 * behaviour to the vanilla furnace menu, plus two extra synced data slots (indices 4 and
 * 5: speed percent and items-left-to-burn) that drive the info fly-out. Vanilla's
 * constructor validates exactly four data slots, so the block entity's six-value
 * {@link ContainerData} is presented as a four-value core view plus a two-value tail view
 * registered through {@code addDataSlots}.
 */
public final class LavaFurnaceMenu extends AbstractFurnaceMenu {
    private final LavaFurnaceTier tier;
    private final ContainerData coreData;
    private final ContainerData extendedData;

    /** Fallback constructor (no block entity available, e.g. broken world data). */
    public LavaFurnaceMenu(final int containerId, final Inventory inventory, final LavaFurnaceTier tier) {
        super(LavaInfusedRedux.menuTypeFor(tier), RecipeType.SMELTING, RecipePropertySet.FURNACE_INPUT,
                RecipeBookType.FURNACE, containerId, inventory);
        this.tier = tier;
        this.coreData = new SimpleContainerData(4);
        this.extendedData = new SimpleContainerData(2);
        this.addDataSlots(this.extendedData);
    }

    public LavaFurnaceMenu(final int containerId, final Inventory inventory,
                           final LavaFurnaceBlockEntity blockEntity) {
        this(containerId, inventory, blockEntity.getTier(), blockEntity);
    }

    private LavaFurnaceMenu(final int containerId, final Inventory inventory, final LavaFurnaceTier tier,
                            final LavaFurnaceBlockEntity blockEntity) {
        super(LavaInfusedRedux.menuTypeFor(tier), RecipeType.SMELTING,
                RecipePropertySet.FURNACE_INPUT, RecipeBookType.FURNACE,
                containerId, inventory, blockEntity, coreView(blockEntity.getFurnaceData()));
        this.tier = tier;
        this.coreData = coreView(blockEntity.getFurnaceData());
        this.extendedData = tailView(blockEntity.getFurnaceData());
        this.addDataSlots(this.extendedData);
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
                return 2;
            }
        };
    }
}
