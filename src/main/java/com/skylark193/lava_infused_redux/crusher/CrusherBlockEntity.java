package com.skylark193.lava_infused_redux.crusher;

import com.skylark193.lava_infused_redux.Config;
import com.skylark193.lava_infused_redux.LavaInfusedRedux;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * A tiered Lava-Infused Crusher: one raw-ore input slot (fed from above by hoppers), one
 * output slot (extracted from below). It runs the mod's injected {@link CrushingRecipe}s —
 * raw ore in, 2x dust out — at the tier's configured speed. Unlike the furnaces it needs
 * no fuel: its cost is time.
 */
public final class CrusherBlockEntity extends BlockEntity implements WorldlyContainer, MenuProvider {
    /** Base ticks per crush at 100% speed; totals are tracked x100 like the furnaces. */
    public static final int BASE_CRUSH_TICKS = 100;
    public static final int TICK_SCALE = 100;

    public static final int SLOT_INPUT = 0;
    public static final int SLOT_OUTPUT = 1;

    // synced to the GUI: 0=progress, 1=total, 2=speed percent
    public static final int DATA_PROGRESS = 0;
    public static final int DATA_TOTAL = 1;
    public static final int DATA_SPEED = 2;

    private final CrusherTier tier;
    private final NonNullList<ItemStack> items = NonNullList.withSize(2, ItemStack.EMPTY);
    private final RecipeManager.CachedCheck<SingleRecipeInput, CrushingRecipe> quickCheck =
            RecipeManager.createCheck(LavaInfusedRedux.CRUSHING.get());

    private int crushTimer;

    private final ContainerData dataAccess = new ContainerData() {
        @Override
        public int get(final int dataId) {
            return switch (dataId) {
                case DATA_PROGRESS -> CrusherBlockEntity.this.crushTimer;
                case DATA_TOTAL -> totalCrushTicks();
                case DATA_SPEED -> getSpeedPercent();
                default -> 0;
            };
        }

        @Override
        public void set(final int dataId, final int value) {
            // all read-only from the client's perspective
        }

        @Override
        public int getCount() {
            return 3;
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

    /** Current configured crushing speed of this crusher, as a percentage of the base rate. */
    public int getSpeedPercent() {
        return Config.crusherSpeed(tier);
    }

    private static int totalCrushTicks() {
        return BASE_CRUSH_TICKS * TICK_SCALE;
    }

    public ContainerData getData() {
        return dataAccess;
    }

    // ------------------------------------------------------------------ menu

    @Override
    public Component getDisplayName() {
        return this.getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(final int containerId, final Inventory inventory,
                                            final Player player) {
        return new CrusherMenu(containerId, inventory, this);
    }

    // ------------------------------------------------------------------ ticking

    public static void serverTick(final ServerLevel level, final BlockPos pos, final BlockState state,
                                  final CrusherBlockEntity entity) {
        final ItemStack input = entity.items.get(SLOT_INPUT);
        if (input.isEmpty()) {
            if (entity.crushTimer != 0) {
                entity.crushTimer = 0;
                setChanged(level, pos, state);
            }
            return;
        }

        final CrushingRecipe recipe = entity.quickCheck
                .getRecipeFor(new SingleRecipeInput(input), level)
                .map(holder -> holder.value())
                .orElse(null);
        if (recipe == null) {
            if (entity.crushTimer != 0) {
                entity.crushTimer = 0;
                setChanged(level, pos, state);
            }
            return;
        }

        final ItemStack result = recipe.result().create();
        final ItemStack output = entity.items.get(SLOT_OUTPUT);
        final boolean canOutput = output.isEmpty()
                || (ItemStack.isSameItemSameComponents(output, result)
                        && output.getCount() + result.getCount() <= output.getMaxStackSize());
        if (!canOutput) {
            if (entity.crushTimer != 0) {
                entity.crushTimer = 0;
                setChanged(level, pos, state);
            }
            return;
        }

        entity.crushTimer += entity.getSpeedPercent();
        if (entity.crushTimer >= totalCrushTicks()) {
            entity.crushTimer = 0;
            input.shrink(1);
            if (output.isEmpty()) {
                entity.items.set(SLOT_OUTPUT, result);
            } else {
                output.grow(result.getCount());
            }
        }
        setChanged(level, pos, state);
    }

    // ------------------------------------------------------------------ persistence

    @Override
    protected void saveAdditional(final ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("lava_crush_timer", this.crushTimer);
        ContainerHelper.saveAllItems(output, this.items);
    }

    @Override
    protected void loadAdditional(final ValueInput input) {
        super.loadAdditional(input);
        this.crushTimer = input.getIntOr("lava_crush_timer", 0);
        this.items.clear();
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
        return side == Direction.UP ? new int[]{SLOT_INPUT} : side == Direction.DOWN ? new int[]{SLOT_OUTPUT} : new int[0];
    }

    @Override
    public boolean canPlaceItemThroughFace(final int slot, final ItemStack stack, final Direction side) {
        return slot == SLOT_INPUT && side == Direction.UP;
    }

    @Override
    public boolean canTakeItemThroughFace(final int slot, final ItemStack stack, final Direction side) {
        return slot == SLOT_OUTPUT && side == Direction.DOWN;
    }
}
