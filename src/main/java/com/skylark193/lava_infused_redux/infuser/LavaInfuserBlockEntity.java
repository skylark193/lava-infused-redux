package com.skylark193.lava_infused_redux.infuser;

import com.skylark193.lava_infused_redux.Config;
import com.skylark193.lava_infused_redux.LavaInfusedRedux;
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
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.FuelValues;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * A tiered Lava-Infuser. Furnace-shaped machinery (same slots and hopper faces, bonus
 * output slot, Lava-Infused Coal bonus fuel with the same longer burn / speed bonus /
 * bonus roll as the furnaces) but it processes <b>only</b> the mod's
 * {@code lava_infused_redux:infusing} recipes: its recipe lookup uses that type
 * exclusively, so standard smelting recipes never run here.
 *
 * <p>Infusing is deliberately slow (see {@link InfusingRecipe#DEFAULT_COOKING_TIME}):
 * progress advances by the tier's speed percent per tick against a total of
 * {@code recipe.cookingTime() * 100}, so at the base tier's 100% an item takes 800
 * ticks — one coal finishes 2 items where a vanilla furnace smelts 8. With
 * {@code adjustInfuserFuelToSpeed} (on by default) fuel burn is divided by the same
 * speed factor, so every tier still infuses 2 items per coal; with it off, faster
 * tiers infuse proportionally more per fuel.</p>
 *
 * <p>Like the furnace's tick (and for the same reasons — vanilla's timer fields are
 * private and its {@code serverTick} can't be speed-scaled), the tick logic is
 * replicated here: fuel is only consumed when a valid recipe's result fits both output
 * slots, partial progress decays while unlit, and a Lava-Infused Coal fuel cycle runs
 * faster (the {@code infuserCoalBonusSpeedPercent} config option) with a chance
 * ({@code infuserCoalBonusOutputChancePercent}) to double each result into the bonus
 * slot; defaults in {@link MachineBonus}.</p>
 */
public final class LavaInfuserBlockEntity extends AbstractFurnaceBlockEntity {
    // Public mirrors of vanilla's protected slot indices so callers outside this
    // class (menus' proxies, game tests) can name the slots.
    public static final int SLOT_INPUT = 0;
    public static final int SLOT_FUEL = 1;
    public static final int SLOT_RESULT = 2;

    /** Fourth container slot (the vanilla furnace uses 0-2); bonus output only. */
    public static final int SLOT_BONUS = 3;

    /** Total container slots: the vanilla three plus {@link #SLOT_BONUS}. */
    public static final int CONTAINER_SIZE = SLOT_BONUS + 1;

    /** Cooking totals are tracked ×100 so integer speed percentages divide evenly. */
    public static final int TICK_SCALE = 100;

    // Extended data indices (0-3 are the vanilla furnace slots shared with the GUI's
    // burn/cook progress bars; 4-6 power the info fly-out).
    public static final int DATA_SPEED_PERCENT = 4;
    public static final int DATA_ITEMS_LEFT = 5;
    public static final int DATA_FUEL_BONUS = 6;
    public static final int DATA_COUNT = 7;

    private final LavaInfuserTier tier;
    private final RecipeManager.CachedCheck<SingleRecipeInput, InfusingRecipe> quickCheck =
            RecipeManager.createCheck(LavaInfusedRedux.INFUSING.get());

    // Replicated timers: the parent's equivalents are private and untouched (its tick never
    // runs for this block entity), so we keep our own and persist them under our own keys.
    private int litTimeRemaining;
    private int litTotalTime;
    private int cookingTimer;
    private int cookingTotalTime;

    /** True while the current fuel cycle was ignited by Lava-Infused Coal. */
    private boolean bonusFuelActive;

    private final ContainerData infuserDataAccess = new ContainerData() {
        @Override
        public int get(final int dataId) {
            switch (dataId) {
                case DATA_LIT_TIME:
                    return LavaInfuserBlockEntity.this.litTimeRemaining;
                case DATA_LIT_DURATION:
                    return Math.min(LavaInfuserBlockEntity.this.litTotalTime, Short.MAX_VALUE);
                case DATA_COOKING_PROGRESS:
                    return LavaInfuserBlockEntity.this.cookingTimer;
                case DATA_COOKING_TOTAL_TIME:
                    return LavaInfuserBlockEntity.this.cookingTotalTime;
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
                case DATA_LIT_TIME -> LavaInfuserBlockEntity.this.litTimeRemaining = value;
                case DATA_LIT_DURATION -> LavaInfuserBlockEntity.this.litTotalTime = value;
                case DATA_COOKING_PROGRESS -> LavaInfuserBlockEntity.this.cookingTimer = value;
                case DATA_COOKING_TOTAL_TIME -> LavaInfuserBlockEntity.this.cookingTotalTime = value;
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

    public LavaInfuserBlockEntity(final BlockEntityType<?> type, final BlockPos pos,
                                  final BlockState state, final LavaInfuserTier tier) {
        super(type, pos, state, LavaInfusedRedux.INFUSING.get());
        this.tier = tier;
        // the vanilla 0-2 list is fixed-size in 26.1 (see the furnace's identical comment);
        // grow it the way vanilla's own loadAdditional resizes
        this.items = NonNullList.withSize(CONTAINER_SIZE, ItemStack.EMPTY);
    }

    public LavaInfuserTier getTier() {
        return tier;
    }

    /** Current configured infusing speed of this infuser, as a percentage of its base. */
    public int getSpeedPercent() {
        return Config.infuserSpeed(tier);
    }

    /** Configured speed plus the Lava-Infused Coal bonus while that fuel is active. */
    public int effectiveSpeedPercent() {
        return getSpeedPercent() + (bonusFuelActive ? Config.infuserCoalBonusSpeedPercent() : 0);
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
        int total = cookingTotalTime > 0 ? cookingTotalTime
                : InfusingRecipe.DEFAULT_COOKING_TIME * TICK_SCALE;
        return (int) ((long) litTimeRemaining * effectiveSpeedPercent() / total);
    }

    public ContainerData getInfuserData() {
        return infuserDataAccess;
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

    /** Server tick replicating vanilla's furnace tick with infusing-only lookups and tier speed. */
    public static void serverTick(final ServerLevel level, final BlockPos pos, final BlockState state,
                                  final LavaInfuserBlockEntity entity) {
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
                final RecipeHolder<InfusingRecipe> recipe =
                        entity.quickCheck.getRecipeFor(input, level).orElse(null);
                if (recipe != null) {
                    final ItemStack result = recipe.value().assemble(input);
                    // recipes only run while both the result slot and the bonus slot have room
                    final boolean bothSlotsFree = canOutput(items, entity.getMaxStackSize(), result, SLOT_RESULT)
                            && canOutput(items, entity.getMaxStackSize(), result, SLOT_BONUS);
                    if (!result.isEmpty() && bothSlotsFree) {
                        if (!isLit) {
                            // No fuel is consumed until there is something to infuse onto,
                            // so an idle infuser wastes nothing (same rule as vanilla).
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
                                addOutput(items, SLOT_RESULT, result);
                                if (entity.bonusFuelActive
                                        && level.getRandom().nextFloat() < Config.infuserCoalBonusOutputChance()) {
                                    addOutput(items, SLOT_BONUS, result);
                                }
                                // infusing recipes are single-ingredient: consume one input,
                                // like vanilla's burn (no wet-sponge quirk needed here)
                                ingredient.shrink(1);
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
     * Adjusts fuel burn time for the tier's configured speed when
     * {@code adjustInfuserFuelToSpeed} is enabled, so every tier infuses the same number
     * of items per fuel item (2 per coal at defaults). Lava-Infused Coal burns its usual
     * extended {@code infuserCoalBonusBurnTicks} here (0 skips the extension).
     */
    @Override
    protected int getBurnDuration(final FuelValues fuelValues, final ItemStack stack) {
        final boolean bonus = MachineBonus.isBonusFuel(stack);
        final int bonusTicks = Config.infuserCoalBonusBurnTicks();
        int duration = bonus && bonusTicks > 0
                ? bonusTicks
                : super.getBurnDuration(fuelValues, stack);
        if (duration > 0 && Config.ADJUST_INFUSER_FUEL_TO_SPEED.get()) {
            int speed = getSpeedPercent() + (bonus ? Config.infuserCoalBonusSpeedPercent() : 0);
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
                .orElse(InfusingRecipe.DEFAULT_COOKING_TIME * TICK_SCALE);
    }

    // ------------------------------------------------------------------ hopper faces

    @Override
    public int[] getSlotsForFace(final Direction side) {
        // insert into the input from above/sides, pull the bonus output first, then the
        // regular output, then fuel, all through the bottom face (vanilla furnace order
        // plus the bonus slot)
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

    /** GUI title for this tier (Infuser / Iron Infuser / Golden Infuser / Diamond Infuser). */
    @Override
    protected Component getDefaultName() {
        return Component.translatable("lava_infused_redux.container." + tier.containerKey());
    }

    @Override
    protected AbstractContainerMenu createMenu(final int containerId, final Inventory inventory) {
        return new LavaInfuserMenu(containerId, inventory, this);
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
                                     final ItemStack result, final int slot) {
        final ItemStack existing = items.get(slot);
        if (existing.isEmpty()) {
            return true;
        }
        if (!ItemStack.isSameItemSameComponents(existing, result)) {
            return false;
        }
        return existing.getCount() + result.count() <= Math.min(maxStackSize, result.getMaxStackSize());
    }

    private static void addOutput(final NonNullList<ItemStack> items, final int slot, final ItemStack result) {
        final ItemStack existing = items.get(slot);
        if (existing.isEmpty()) {
            items.set(slot, result.copy());
        } else {
            existing.grow(result.count());
        }
    }

    // ------------------------------------------------------------------ Jade tooltip support

    /** Snapshot of the live stats Jade shows when looking at one of the infusers. */
    public record InfuserStats(int speedPercent, int litTimeRemaining, int itemsLeft, boolean bonusFuelActive) {
    }

    public InfuserStats jadeStats() {
        return new InfuserStats(effectiveSpeedPercent(), litTimeRemaining, itemsLeftToBurn(), bonusFuelActive);
    }
}
