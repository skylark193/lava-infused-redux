package com.skylark193.lava_infused_redux.furnace;

import com.skylark193.lava_infused_redux.Config;
import com.skylark193.lava_infused_redux.machine.MachineBonus;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.FuelValues;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * A tiered Lava-Infused furnace. Behaves like the vanilla furnace (same slots, hopper
 * faces, recipe type, experience and recipe-award bookkeeping) but smelts at its tier's
 * configured speed. Vanilla's furnace tick cannot be reused because its timer fields are
 * private and its {@code serverTick} advances progress by exactly one tick, so the tick
 * logic is replicated here with a speed multiplier:
 *
 * <ul>
 *   <li>Cooking progress advances by {@code speedPercent} per tick against a
 *       {@code cookingTotalTime} of {@code recipe.cookingTime() * 100}, so a 200% furnace
 *       smelts twice as fast.</li>
 *   <li>{@link #getBurnDuration} divides fuel burn time by the speed factor while
 *       {@code adjustFurnaceFuelToSpeed} is enabled, keeping items-per-fuel constant
 *       across tiers. With the toggle off, fuel burns at its normal rate and faster tiers
 *       smelt proportionally more.</li>
 *   <li>Like vanilla, fuel is only consumed when there is a valid recipe whose result fits
 *       in the output slot — an idle furnace wastes no fuel.</li>
 *   <li>A fourth slot ({@link #SLOT_BONUS}) beside the vanilla three holds bonus results.
 *       While Lava-Infused Coal is the active fuel the furnace runs faster and each
 *       smelt rolls a chance of doubling into the bonus slot; the burn extension, speed
 *       percent and chance are the {@code furnaceCoalBonus*} config options (defaults in
 *       {@link MachineBonus}); recipes only start when both output slots have room.</li>
 * </ul>
 */
public final class LavaFurnaceBlockEntity extends AbstractFurnaceBlockEntity {
    /** Fourth container slot (the vanilla furnace uses 0-2); bonus output only. */
    public static final int SLOT_BONUS = 3;

    /** Total container slots: the vanilla three plus {@link #SLOT_BONUS}. */
    public static final int CONTAINER_SIZE = SLOT_BONUS + 1;

    /** Cooking totals are tracked ×100 so integer speed percentages divide evenly. */
    public static final int TICK_SCALE = 100;

    // Extended data indices (0-3 are the vanilla furnace slots shared with the GUI's
    // burn/cook progress bars; 4-6 power the info fly-out and Jade tooltip).
    public static final int DATA_SPEED_PERCENT = 4;
    public static final int DATA_ITEMS_LEFT = 5;
    public static final int DATA_FUEL_BONUS = 6;
    public static final int DATA_COUNT = 7;

    private final LavaFurnaceTier tier;
    private final RecipeManager.CachedCheck<SingleRecipeInput, ? extends AbstractCookingRecipe> quickCheck =
            RecipeManager.createCheck(RecipeType.SMELTING);

    // Replicated timers: the parent's equivalents are private and untouched (its tick never
    // runs for this block entity), so we keep our own and persist them under our own keys.
    private int litTimeRemaining;
    private int litTotalTime;
    private int cookingTimer;
    private int cookingTotalTime;

    /** True while the current fuel cycle was ignited by Lava-Infused Coal. */
    private boolean bonusFuelActive;

    private final ContainerData furnaceDataAccess = new ContainerData() {
        @Override
        public int get(final int dataId) {
            switch (dataId) {
                case DATA_LIT_TIME:
                    return LavaFurnaceBlockEntity.this.litTimeRemaining;
                case DATA_LIT_DURATION:
                    return Math.min(LavaFurnaceBlockEntity.this.litTotalTime, Short.MAX_VALUE);
                case DATA_COOKING_PROGRESS:
                    return LavaFurnaceBlockEntity.this.cookingTimer;
                case DATA_COOKING_TOTAL_TIME:
                    return LavaFurnaceBlockEntity.this.cookingTotalTime;
                case DATA_SPEED_PERCENT:
                    return effectiveSpeedPercent();
                case DATA_ITEMS_LEFT:
                    return itemsLeftToBurn();
                case DATA_FUEL_BONUS:
                    return bonusFuelActive ? 1 : 0;
                default:
                    return 0;
            }
        }

        @Override
        public void set(final int dataId, final int value) {
            switch (dataId) {
                case DATA_LIT_TIME -> LavaFurnaceBlockEntity.this.litTimeRemaining = value;
                case DATA_LIT_DURATION -> LavaFurnaceBlockEntity.this.litTotalTime = value;
                case DATA_COOKING_PROGRESS -> LavaFurnaceBlockEntity.this.cookingTimer = value;
                case DATA_COOKING_TOTAL_TIME -> LavaFurnaceBlockEntity.this.cookingTotalTime = value;
                // 4/5/6 are server-derived: the menus sync them via SyncedContainerData
                // caches on the client, so they are never written back into the block entity
                default -> {}
            }
        }

        @Override
        public int getCount() {
            return DATA_COUNT;
        }
    };

    public LavaFurnaceBlockEntity(final BlockEntityType<?> type, final BlockPos pos,
                                  final BlockState state, final LavaFurnaceTier tier) {
        super(type, pos, state, RecipeType.SMELTING);
        this.tier = tier;
        // The vanilla list backing slots 0-2 is fixed-size (NonNullList.withSize uses
        // Arrays.asList in 26.1 — add() throws UnsupportedOperationException and crashed
        // placement), so grow it the way vanilla's own loadAdditional resizes: replace it
        // with a withSize list that includes the bonus slot. getContainerSize() follows
        // items.size(), and load re-creates withSize(getContainerSize()) from here on.
        this.items = NonNullList.withSize(CONTAINER_SIZE, ItemStack.EMPTY);
    }

    public LavaFurnaceTier getTier() {
        return tier;
    }

    /** Current configured smelting speed of this furnace, as a percentage of vanilla. */
    public int getSpeedPercent() {
        return Config.furnaceSpeed(tier);
    }

    /** Configured speed plus the Lava-Infused Coal bonus while that fuel is active. */
    public int effectiveSpeedPercent() {
        return getSpeedPercent() + (bonusFuelActive ? Config.furnaceCoalBonusSpeedPercent() : 0);
    }

    /** True while the active fuel cycle is Lava-Infused Coal (bonus output possible). */
    public boolean isBonusFuelActive() {
        return bonusFuelActive;
    }

    /** Number of whole items the remaining fuel can finish at the current speed. */
    public int itemsLeftToBurn() {
        if (litTimeRemaining <= 0) {
            return 0;
        }
        int total = cookingTotalTime > 0 ? cookingTotalTime : 200 * TICK_SCALE;
        return (int) ((long) litTimeRemaining * effectiveSpeedPercent() / total);
    }

    public ContainerData getFurnaceData() {
        return furnaceDataAccess;
    }

    // ------------------------------------------------------------------ persistence

    @Override
    protected void loadAdditional(final ValueInput input) {
        super.loadAdditional(input);
        this.cookingTimer = input.getIntOr("lava_cooking_time_spent", 0);
        this.cookingTotalTime = input.getIntOr("lava_cooking_total_time", 0);
        this.litTimeRemaining = input.getIntOr("lava_lit_time_remaining", 0);
        this.litTotalTime = input.getIntOr("lava_lit_total_time", 0);
        // the bonus flag only means anything while the fuel cycle that set it is still lit
        this.bonusFuelActive = input.getBooleanOr("lava_bonus_fuel", false) && this.litTimeRemaining > 0;
    }

    @Override
    protected void saveAdditional(final ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("lava_cooking_time_spent", this.cookingTimer);
        output.putInt("lava_cooking_total_time", this.cookingTotalTime);
        output.putInt("lava_lit_time_remaining", this.litTimeRemaining);
        output.putInt("lava_lit_total_time", this.litTotalTime);
        output.putBoolean("lava_bonus_fuel", this.bonusFuelActive);
    }

    // ------------------------------------------------------------------ ticking

    /** Server tick replicating vanilla's furnace tick with tier-speed progress. */
    public static void serverTick(final ServerLevel level, final BlockPos pos, final BlockState state,
                                  final LavaFurnaceBlockEntity entity) {
        boolean changed = false;
        final boolean wasLit;
        boolean isLit;
        if (entity.litTimeRemaining > 0) {
            wasLit = true;
            entity.litTimeRemaining--;
            isLit = entity.litTimeRemaining > 0;
            if (!isLit) {
                entity.bonusFuelActive = false;
            }
        } else {
            wasLit = false;
            isLit = false;
        }

        final NonNullList<ItemStack> items = entity.items;
        final ItemStack fuel = items.get(SLOT_FUEL);
        final ItemStack ingredient = items.get(SLOT_INPUT);
        final boolean hasIngredient = !ingredient.isEmpty();
        final boolean hasFuel = !fuel.isEmpty();

        if (isLit || hasFuel && hasIngredient) {
            if (hasIngredient) {
                final SingleRecipeInput input = new SingleRecipeInput(ingredient);
                final RecipeHolder<? extends AbstractCookingRecipe> recipe =
                        entity.quickCheck.getRecipeFor(input, level).orElse(null);
                if (recipe != null) {
                    final ItemStack burnResult = recipe.value().assemble(input);
                    // recipes only run while both the result slot and the bonus slot have room
                    final boolean bothSlotsFree = canOutput(items, entity.getMaxStackSize(), burnResult, SLOT_RESULT)
                            && canOutput(items, entity.getMaxStackSize(), burnResult, SLOT_BONUS);
                    if (!burnResult.isEmpty() && bothSlotsFree) {
                        if (!isLit) {
                            // No fuel is consumed until there is something to cook onto,
                            // so an idle furnace wastes nothing (same rule as vanilla).
                            final int newLitTime = entity.getBurnDuration(level.fuelValues(), fuel);
                            entity.litTimeRemaining = newLitTime;
                            entity.litTotalTime = newLitTime;
                            if (newLitTime > 0) {
                                entity.bonusFuelActive = MachineBonus.isBonusFuel(fuel);
                                consumeFuel(items, fuel);
                                isLit = true;
                                changed = true;
                            }
                        }
                        if (isLit) {
                            if (entity.cookingTotalTime <= 0) {
                                // legacy/partially-written saves can hold a fitted input
                                // with the total never seeded; re-seed it from the matched
                                // recipe so progress can never stall forever
                                entity.cookingTotalTime = recipe.value().cookingTime() * TICK_SCALE;
                            }
                            entity.cookingTimer += entity.effectiveSpeedPercent();
                            if (entity.cookingTotalTime > 0 && entity.cookingTimer >= entity.cookingTotalTime) {
                                entity.cookingTimer = 0;
                                entity.cookingTotalTime = recipe.value().cookingTime() * TICK_SCALE;
                                burn(items, ingredient, burnResult);
                                if (entity.bonusFuelActive
                                        && level.getRandom().nextFloat() < Config.furnaceCoalBonusOutputChance()) {
                                    addOutput(items, SLOT_BONUS, burnResult);
                                }
                                entity.setRecipeUsed(recipe);
                                changed = true;
                            }
                        } else {
                            entity.cookingTimer = 0;
                        }
                    } else {
                        entity.cookingTimer = 0;
                    }
                }
            } else {
                entity.cookingTimer = 0;
            }
        } else if (entity.cookingTimer > 0) {
            // partial progress decays while unlit, like vanilla
            entity.cookingTimer = Mth.clamp(entity.cookingTimer - BURN_COOL_SPEED * TICK_SCALE,
                    0, entity.cookingTotalTime);
        }

        if (wasLit != isLit) {
            changed = true;
            level.setBlock(pos, state.setValue(AbstractFurnaceBlock.LIT, isLit), 3);
        }
        if (changed) {
            setChanged(level, pos, state);
        }
    }

    /**
     * Adjusts vanilla fuel burn time for the tier's configured speed when
     * {@code adjustFurnaceFuelToSpeed} is enabled, so every tier smelts the same number of
     * items per fuel item.
     */
    @Override
    protected int getBurnDuration(final FuelValues fuelValues, final ItemStack stack) {
        final boolean bonus = MachineBonus.isBonusFuel(stack);
        final int bonusTicks = Config.furnaceCoalBonusBurnTicks();
        int duration = bonus && bonusTicks > 0
                ? bonusTicks
                : super.getBurnDuration(fuelValues, stack);
        if (duration > 0 && Config.ADJUST_FURNACE_FUEL_TO_SPEED.get()) {
            int speed = getSpeedPercent() + (bonus ? Config.furnaceCoalBonusSpeedPercent() : 0);
            duration = Math.max(1, (int) Math.ceil(duration * (double) TICK_SCALE / speed));
        }
        return duration;
    }

    // ------------------------------------------------------------------ input handling

    @Override
    public void setItem(final int slot, final ItemStack stack, final boolean insideTransaction) {
        final ItemStack previous = this.items.get(slot);
        final boolean same = !stack.isEmpty() && ItemStack.isSameItemSameComponents(previous, stack);
        super.setItem(slot, stack, insideTransaction);
        if (slot == SLOT_INPUT && !same && !insideTransaction && this.level instanceof ServerLevel serverLevel) {
            this.cookingTotalTime = getTotalCookTime(serverLevel);
            this.cookingTimer = 0;
            this.setChanged();
        }
    }

    @Override
    public void onTransfer(final int slot, final int amountChange,
                           final net.neoforged.neoforge.transfer.transaction.TransactionContext transaction) {
        super.onTransfer(slot, amountChange, transaction);
        // keep our replicated totals in sync with hopper-driven input changes
        if (slot == SLOT_INPUT && this.level instanceof ServerLevel serverLevel) {
            this.cookingTotalTime = getTotalCookTime(serverLevel);
            this.cookingTimer = 0;
        }
    }

    private int getTotalCookTime(final ServerLevel level) {
        return this.quickCheck.getRecipeFor(new SingleRecipeInput(this.getItem(SLOT_INPUT)), level)
                .map(holder -> holder.value().cookingTime() * TICK_SCALE)
                .orElse(200 * TICK_SCALE);
    }

    // ------------------------------------------------------------------ hopper faces

    @Override
    public int[] getSlotsForFace(final Direction side) {
        // insert into the input from above/sides, pull the bonus chest first, then the
        // regular output, then fuel, all through the bottom face (vanilla furnace order plus
        // the bonus slot)
        if (side == Direction.DOWN) {
            return new int[]{SLOT_BONUS, SLOT_RESULT, SLOT_FUEL};
        }
        return super.getSlotsForFace(side);
    }

    @Override
    public boolean canPlaceItem(final int slot, final ItemStack stack) {
        return slot != SLOT_BONUS && super.canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(final int slot, final ItemStack stack, final Direction direction) {
        return direction == Direction.DOWN && (slot == SLOT_RESULT || slot == SLOT_BONUS);
    }

    // ------------------------------------------------------------------ menu

    /**
     * GUI title for this tier: vanilla's static "Furnace" would show on every tier, so
     * each furnace names itself (Furnace / Iron Furnace / Golden Furnace / Diamond
     * Furnace). The block/item name keeps the "Lava-Infused" prefix.
     */
    @Override
    protected Component getDefaultName() {
        return Component.translatable("lava_infused_redux.container." + tier.containerKey());
    }

    @Override
    protected AbstractContainerMenu createMenu(final int containerId, final Inventory inventory) {
        return new LavaFurnaceMenu(containerId, inventory, this);
    }

    // ------------------------------------------------------------------ item movement (mirrors vanilla)

    private static void consumeFuel(final NonNullList<ItemStack> items, final ItemStack fuel) {
        final net.minecraft.world.item.ItemStackTemplate remainder = fuel.getCraftingRemainder();
        fuel.shrink(1);
        if (fuel.isEmpty()) {
            items.set(SLOT_FUEL, remainder != null ? remainder.create() : ItemStack.EMPTY);
        }
    }

    private static boolean canOutput(final NonNullList<ItemStack> items, final int maxStackSize,
                                     final ItemStack burnResult, final int slot) {
        final ItemStack result = items.get(slot);
        if (result.isEmpty()) {
            return true;
        }
        if (!ItemStack.isSameItemSameComponents(result, burnResult)) {
            return false;
        }
        return result.getCount() + burnResult.count() <= Math.min(maxStackSize, burnResult.getMaxStackSize());
    }

    private static void addOutput(final NonNullList<ItemStack> items, final int slot, final ItemStack result) {
        final ItemStack existing = items.get(slot);
        if (existing.isEmpty()) {
            items.set(slot, result.copy());
        } else {
            existing.grow(result.count());
        }
    }

    private static void burn(final NonNullList<ItemStack> items, final ItemStack input,
                             final ItemStack result) {
        addOutput(items, SLOT_RESULT, result);
        // vanilla quirk: drying a wet sponge with a bucket of fuel yields a water bucket
        if (input.is(Items.WET_SPONGE) && !items.get(SLOT_FUEL).isEmpty() && items.get(SLOT_FUEL).is(Items.BUCKET)) {
            items.set(SLOT_FUEL, new ItemStack(Items.WATER_BUCKET));
        }
        input.shrink(1);
    }

    // ------------------------------------------------------------------ Jade tooltip support

    /** Snapshot of the live stats Jade shows when looking at one of the furnaces. */
    public record FurnaceStats(int speedPercent, int litTimeRemaining, int itemsLeft, boolean bonusFuelActive) {
    }

    public FurnaceStats jadeStats() {
        return new FurnaceStats(effectiveSpeedPercent(), litTimeRemaining, itemsLeftToBurn(), bonusFuelActive);
    }

}
