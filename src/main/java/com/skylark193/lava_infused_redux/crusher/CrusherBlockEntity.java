package com.skylark193.lava_infused_redux.crusher;

import com.skylark193.lava_infused_redux.Config;
import com.skylark193.lava_infused_redux.LavaInfusedRedux;
import com.skylark193.lava_infused_redux.machine.MachineBonus;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.FuelValues;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/**
 * A tiered Lava-Infused Crusher: raw-ore input slot (fed from above by hoppers), fuel slot
 * (fed from the sides, any furnace fuel works) and a dust output slot (extracted from
 * below), plus a fourth bonus output slot that only the Lava-Infused Coal fuel cycle feeds
 * (see {@link com.skylark193.lava_infused_redux.machine.MachineBonus}; recipes are gated on
 * both output slots having room). It runs the mod's injected {@link CrushingRecipe}s — raw
 * ore in, 2x dust out — at the tier's configured speed, paced like its same-tier furnace
 * (one ore per furnace-smelt at equal settings), consuming fuel like the furnaces do: the burn timer only
 * runs while there is something to crush onto, and with
 * {@code adjustCrusherFuelToSpeed} (default) every tier crushes the same number of items
 * per fuel item. While the machine is actually processing, the block's
 * {@link CrusherBlock#RUNNING} property is true, which swaps the blender top texture from
 * the spinning animation to a static face.
 */
public final class CrusherBlockEntity extends BlockEntity implements WorldlyContainer, MenuProvider {
    /**
     * Base ticks per crush at 100% speed: 200, the same per-item pace as a vanilla
     * furnace's standard smelt — with matching speed settings a crusher always keeps pace
     * with, and burns the same items-per-fuel as, its same-tier furnace. Totals are
     * tracked x100 like the furnaces.
     */
    public static final int BASE_CRUSH_TICKS = 200;
    public static final int TICK_SCALE = 100;
    /** Progress decay per tick while unlit, mirroring the furnaces' cool-down. */
    private static final int CRUSH_COOL_SPEED = 2;

    public static final int SLOT_INPUT = 0;
    public static final int SLOT_FUEL = 1;
    public static final int SLOT_OUTPUT = 2;
    /** Bonus output slot fed by the Lava-Infused Coal double-output chance. */
    public static final int SLOT_BONUS = 3;

    // Synced data, index-identical to the furnaces so both GUIs read fuel/progress the
    // same way: 0=lit time remaining, 1=lit total, 2=progress, 3=total, 4=speed percent,
    // 5=items left on current fuel, 6=lava-coal fuel bonus active.
    public static final int DATA_LIT_TIME = 0;
    public static final int DATA_LIT_TOTAL = 1;
    public static final int DATA_PROGRESS = 2;
    public static final int DATA_TOTAL = 3;
    public static final int DATA_SPEED = 4;
    public static final int DATA_ITEMS_LEFT = 5;
    public static final int DATA_FUEL_BONUS = 6;
    public static final int DATA_COUNT = 7;

    private final CrusherTier tier;
    private final NonNullList<ItemStack> items = NonNullList.withSize(4, ItemStack.EMPTY);
    private final RecipeManager.CachedCheck<SingleRecipeInput, CrushingRecipe> quickCheck =
            RecipeManager.createCheck(LavaInfusedRedux.CRUSHING.get());

    private int crushTimer;
    private int litTimeRemaining;
    private int litTotalTime;
    /** True while the current fuel cycle burns Lava-Infused Coal (speed + bonus roll). */
    private boolean bonusFuelActive;

    private final ContainerData dataAccess = new ContainerData() {
        @Override
        public int get(final int dataId) {
            return switch (dataId) {
                case DATA_LIT_TIME -> CrusherBlockEntity.this.litTimeRemaining;
                case DATA_LIT_TOTAL -> Math.min(CrusherBlockEntity.this.litTotalTime, Short.MAX_VALUE);
                case DATA_PROGRESS -> CrusherBlockEntity.this.crushTimer;
                case DATA_TOTAL -> totalCrushTicks();
                case DATA_SPEED -> CrusherBlockEntity.this.effectiveSpeedPercent();
                case DATA_ITEMS_LEFT -> itemsLeftToCrush();
                case DATA_FUEL_BONUS -> CrusherBlockEntity.this.bonusFuelActive ? 1 : 0;
                default -> 0;
            };
        }

        @Override
        public void set(final int dataId, final int value) {
            // Kept for the ContainerData contract: the menus read/sync through
            // SyncedContainerData views (which cache on the client), so these writes
            // are effectively unused; indices 3-6 stay server-derived.
            switch (dataId) {
                case DATA_LIT_TIME -> CrusherBlockEntity.this.litTimeRemaining = value;
                case DATA_LIT_TOTAL -> CrusherBlockEntity.this.litTotalTime = value;
                case DATA_PROGRESS -> CrusherBlockEntity.this.crushTimer = value;
                default -> {}
            }
        }

        @Override
        public int getCount() {
            return DATA_COUNT;
        }
    };

    public CrusherBlockEntity(final BlockEntityType<?> type, final BlockPos pos,
                              final BlockState state, final CrusherTier tier) {
        super(type, pos, state);
        this.tier = tier;
    }

    public CrusherTier getTier() {
        return tier;
    }

    /** Configured crushing speed of this crusher, as a percentage of the base rate. */
    public int getSpeedPercent() {
        return Config.crusherSpeed(tier);
    }

    /**
     * Speed actually driving progress: the configured percent plus the configured
     * {@code crusherCoalBonusSpeedPercent} while the current fuel cycle burns
     * Lava-Infused Coal (e.g. 150% -> 175% at defaults). GUI, fly-out and Jade read
     * this value.
     */
    public int effectiveSpeedPercent() {
        return getSpeedPercent() + (bonusFuelActive ? Config.crusherCoalBonusSpeedPercent() : 0);
    }

    /** True while the current fuel cycle burns Lava-Infused Coal. */
    public boolean isBonusFuelActive() {
        return bonusFuelActive;
    }

    private static int totalCrushTicks() {
        return BASE_CRUSH_TICKS * TICK_SCALE;
    }

    /** Number of whole items the remaining fuel can finish at the current speed. */
    public int itemsLeftToCrush() {
        if (litTimeRemaining <= 0) {
            return 0;
        }
        return (int) ((long) litTimeRemaining * effectiveSpeedPercent() / totalCrushTicks());
    }

    /** True when the stack can burn in a crusher (any vanilla-furnace fuel works). */
    public static boolean isFuel(final Level level, final ItemStack stack) {
        return !stack.isEmpty() && stack.getBurnTime(RecipeType.SMELTING, level.fuelValues()) > 0;
    }

    public ContainerData getData() {
        return dataAccess;
    }

    // ------------------------------------------------------------------ menu

    @Override
    public Component getDisplayName() {
        return Component.translatable("lava_infused_redux.container." + tier.containerKey());
    }

    @Override
    public AbstractContainerMenu createMenu(final int containerId, final Inventory inventory,
                                            final Player player) {
        return new CrusherMenu(containerId, inventory, this);
    }

    // ------------------------------------------------------------------ ticking

    public static void serverTick(final ServerLevel level, final BlockPos pos, final BlockState state,
                                  final CrusherBlockEntity entity) {
        boolean changed = false;
        boolean isLit;
        if (entity.litTimeRemaining > 0) {
            entity.litTimeRemaining--;
            isLit = entity.litTimeRemaining > 0;
            if (!isLit) {
                // the fuel cycle that granted the Lava-coal bonuses has ended
                entity.bonusFuelActive = false;
            }
        } else {
            isLit = false;
        }

        final NonNullList<ItemStack> items = entity.items;
        final ItemStack fuel = items.get(SLOT_FUEL);
        final ItemStack input = items.get(SLOT_INPUT);
        final boolean hasFuel = !fuel.isEmpty();

        boolean running = false;
        if (isLit || (hasFuel && !input.isEmpty())) {
            final CrushingRecipe recipe = input.isEmpty() ? null
                    : entity.quickCheck.getRecipeFor(new SingleRecipeInput(input), level)
                            .map(holder -> holder.value()).orElse(null);
            if (recipe != null) {
                final ItemStack result = recipe.result().create();
                // a crush only starts when BOTH output slots could hold the result, so
                // the bonus roll can never be wasted
                if (!result.isEmpty() && canOutput(items, result, SLOT_OUTPUT) && canOutput(items, result, SLOT_BONUS)) {
                    if (!isLit) {
                        // No fuel is consumed until there is something to crush onto,
                        // so an idle crusher wastes nothing (same rule as the furnaces).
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
                        running = true;
                        entity.crushTimer += entity.effectiveSpeedPercent();
                        if (entity.crushTimer >= totalCrushTicks()) {
                            entity.crushTimer = 0;
                            input.shrink(1);
                            addOutput(items, SLOT_OUTPUT, result);
                            if (entity.bonusFuelActive
                                    && level.getRandom().nextFloat() < Config.crusherCoalBonusOutputChance()) {
                                addOutput(items, SLOT_BONUS, recipe.result().create());
                            }
                            changed = true;
                        }
                    } else {
                        entity.crushTimer = 0;
                    }
                } else {
                    entity.crushTimer = 0;
                }
            } else {
                entity.crushTimer = 0;
            }
        } else if (entity.crushTimer > 0) {
            // partial progress decays while unlit, like the furnaces
            entity.crushTimer = Mth.clamp(entity.crushTimer - CRUSH_COOL_SPEED * TICK_SCALE,
                    0, totalCrushTicks());
        }

        if (state.getValue(CrusherBlock.RUNNING) != running) {
            changed = true;
            level.setBlock(pos, state.setValue(CrusherBlock.RUNNING, running), 3);
        }
        if (changed) {
            setChanged(level, pos, state);
        }
    }

    /**
     * Fuel burn time for this crusher: vanilla furnace fuel values, divided by the speed
     * factor while {@code adjustCrusherFuelToSpeed} is enabled so every tier crushes the
     * same number of items per fuel item.
     */
    private int getBurnDuration(final FuelValues fuelValues, final ItemStack stack) {
        // Lava-Infused Coal burns longer in our machines than its standard smelting
        // value (crusherCoalBonusBurnTicks; 0 skips the extension)
        final boolean bonus = MachineBonus.isBonusFuel(stack);
        final int bonusTicks = Config.crusherCoalBonusBurnTicks();
        int duration = bonus && bonusTicks > 0
                ? bonusTicks
                : stack.getBurnTime(RecipeType.SMELTING, fuelValues);
        if (duration > 0 && Config.ADJUST_CRUSHER_FUEL_TO_SPEED.get()) {
            // divide by the speed that will actually run the cycle, so the same number of
            // items per fuel holds with and without the Lava-coal speed bonus
            final int speed = getSpeedPercent()
                    + (bonus ? Config.crusherCoalBonusSpeedPercent() : 0);
            duration = Math.max(1, (int) Math.ceil(duration * (double) TICK_SCALE / speed));
        }
        return duration;
    }

    // ------------------------------------------------------------------ persistence

    @Override
    protected void saveAdditional(final ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("lava_crush_timer", this.crushTimer);
        output.putInt("lava_lit_time_remaining", this.litTimeRemaining);
        output.putInt("lava_lit_time_total", this.litTotalTime);
        output.putBoolean("lava_bonus_fuel", this.bonusFuelActive);
        ContainerHelper.saveAllItems(output, this.items);
    }

    @Override
    protected void loadAdditional(final ValueInput input) {
        super.loadAdditional(input);
        this.crushTimer = input.getIntOr("lava_crush_timer", 0);
        this.litTimeRemaining = input.getIntOr("lava_lit_time_remaining", 0);
        this.litTotalTime = input.getIntOr("lava_lit_time_total", 0);
        this.bonusFuelActive = this.litTimeRemaining > 0 && input.getBooleanOr("lava_bonus_fuel", false);
        // no clear() here: loadAllItems guards every write with the list's size, so a
        // cleared fixed-size list would silently drop the whole saved inventory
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
        // vanilla furnace face mapping: ore in from above, fuel from the sides, dust out
        // below — the bonus output slot drains from below too, bonus first so the main
        // output stack stays merge-friendly
        if (side == Direction.DOWN) {
            return new int[]{SLOT_BONUS, SLOT_OUTPUT};
        }
        return side == Direction.UP ? new int[]{SLOT_INPUT} : new int[]{SLOT_FUEL};
    }

    @Override
    public boolean canPlaceItemThroughFace(final int slot, final ItemStack stack, final @Nullable Direction side) {
        if (slot == SLOT_INPUT) {
            return side == Direction.UP;
        }
        return slot == SLOT_FUEL && side != null && side.getAxis().isHorizontal()
                && this.level != null && isFuel(this.level, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(final int slot, final ItemStack stack, final Direction side) {
        return (slot == SLOT_OUTPUT || slot == SLOT_BONUS) && side == Direction.DOWN;
    }

    // ------------------------------------------------------------------ item movement helpers

    /** True when {@code slot} could accept {@code result} on top of its current content. */
    private static boolean canOutput(final NonNullList<ItemStack> items, final ItemStack result, final int slot) {
        final ItemStack output = items.get(slot);
        if (output.isEmpty()) {
            return true;
        }
        if (!ItemStack.isSameItemSameComponents(output, result)) {
            return false;
        }
        return output.getCount() + result.getCount() <= output.getMaxStackSize();
    }

    private static void addOutput(final NonNullList<ItemStack> items, final int slot, final ItemStack result) {
        final ItemStack existing = items.get(slot);
        if (existing.isEmpty()) {
            items.set(slot, result.copy());
        } else {
            existing.grow(result.getCount());
        }
    }

    private static void consumeFuel(final NonNullList<ItemStack> items, final ItemStack fuel) {
        final ItemStackTemplate remainder = fuel.getCraftingRemainder();
        fuel.shrink(1);
        if (fuel.isEmpty()) {
            items.set(SLOT_FUEL, remainder != null ? remainder.create() : ItemStack.EMPTY);
        }
    }

    // ------------------------------------------------------------------ Jade tooltip support

    /** Snapshot of the live stats Jade shows when looking at one of the crushers. */
    public record CrusherStats(int speedPercent, int litTimeRemaining, int itemsLeft, boolean bonusFuelActive) {
    }

    public CrusherStats jadeStats() {
        return new CrusherStats(effectiveSpeedPercent(), litTimeRemaining, itemsLeftToCrush(), bonusFuelActive);
    }
}
