package com.skylark193.lava_infused_redux.client;

import java.util.List;

import com.skylark193.lava_infused_redux.furnace.LavaFurnaceMenu;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractFurnaceScreen;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import net.minecraft.client.gui.screens.recipebook.SearchRecipeBookCategory;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeBookCategories;

/**
 * GUI for all four Lava-Infused furnace tiers — vanilla furnace look and recipe book,
 * plus an "i" info button in the top-right corner that toggles a stats fly-out panel on
 * the right-hand side (speed, items left on the current fuel, remaining fuel time and
 * time-per-item). The fly-out rectangle is exposed so the JEI plugin can keep its panel
 * clear of it.
 */
public final class LavaFurnaceScreen extends AbstractFurnaceScreen<LavaFurnaceMenu> {
    private static final Identifier LIT_PROGRESS_SPRITE = Identifier.withDefaultNamespace("container/furnace/lit_progress");
    private static final Identifier BURN_PROGRESS_SPRITE = Identifier.withDefaultNamespace("container/furnace/burn_progress");
    private static final Identifier TEXTURE = Identifier.withDefaultNamespace("textures/gui/container/furnace.png");
    private static final Component FILTER_NAME = Component.translatable("gui.recipebook.toggleRecipes.smeltable");
    private static final List<RecipeBookComponent.TabInfo> TABS = List.of(
            new RecipeBookComponent.TabInfo(SearchRecipeBookCategory.FURNACE),
            new RecipeBookComponent.TabInfo(Items.PORKCHOP, RecipeBookCategories.FURNACE_FOOD),
            new RecipeBookComponent.TabInfo(Items.STONE, RecipeBookCategories.FURNACE_BLOCKS),
            new RecipeBookComponent.TabInfo(Items.LAVA_BUCKET, Items.EMERALD, RecipeBookCategories.FURNACE_MISC)
    );

    // fly-out geometry (JEI excludes this area when it is open)
    public static final int FLYOUT_GAP = 4;
    public static final int FLYOUT_WIDTH = 100;

    // clickable zones over the vanilla GUI's arrow and flame art (relative to GUI top-left)
    public static final int ARROW_X = 83, ARROW_Y = 26, ARROW_W = 23, ARROW_H = 16;
    public static final int FLAME_X = 25, FLAME_Y = 52, FLAME_W = 13, FLAME_H = 13;

    private boolean statsOpen;

    public LavaFurnaceScreen(final LavaFurnaceMenu menu, final Inventory inventory, final Component title) {
        super(menu, inventory, title, FILTER_NAME, TEXTURE, LIT_PROGRESS_SPRITE, BURN_PROGRESS_SPRITE, TABS);
    }

    @Override
    public void init() {
        super.init();
        this.addRenderableWidget(Button.builder(Component.literal("i"), button -> this.statsOpen = !this.statsOpen)
                .bounds(this.leftPos + this.imageWidth - 16, this.topPos + 5, 12, 12)
                .tooltip(Tooltip.create(Component.translatable("lava_infused_redux.gui.furnace.info")))
                .build());
    }

    @Override
    public void extractContents(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY,
                                final float partialTick) {
        super.extractContents(graphics, mouseX, mouseY, partialTick);
        if (this.statsOpen) {
            this.extractStatsFlyout(graphics);
        }
    }

    private void extractStatsFlyout(final GuiGraphicsExtractor graphics) {
        final int x = this.leftPos + this.imageWidth + FLYOUT_GAP;
        final int y = this.topPos;
        final int width = FLYOUT_WIDTH;
        final int height = this.imageHeight;
        graphics.fill(x, y, x + width, y + height, 0xF0141012);
        graphics.fill(x, y, x + width, y + 1, 0xFF7A5230);
        graphics.fill(x, y + height - 1, x + width, y + height, 0xFF7A5230);
        graphics.fill(x, y, x + 1, y + height, 0xFF7A5230);
        graphics.fill(x + width - 1, y, x + width, y + height, 0xFF7A5230);

        final LavaFurnaceMenu menu = this.menu;
        final int textX = x + 8;
        int textY = y + 9;
        final int titleColor = 0xFFFFB84C;
        final int lineColor = 0xFFE0DCD6;

        graphics.text(this.font, Component.translatable("lava_infused_redux.gui.furnace.stats"), textX, textY, titleColor);
        textY += 14;
        graphics.text(this.font, Component.translatable("lava_infused_redux.gui.furnace.speed", menu.getSpeedPercent()),
                textX, textY, lineColor);
        textY += 12;
        graphics.text(this.font, Component.translatable("lava_infused_redux.gui.furnace.items_left", menu.getItemsLeft()),
                textX, textY, lineColor);
        textY += 12;
        graphics.text(this.font, Component.translatable("lava_infused_redux.gui.furnace.fuel_time", menu.getFuelSeconds()),
                textX, textY, lineColor);
        textY += 12;
        graphics.text(this.font, Component.translatable("lava_infused_redux.gui.furnace.cook_time",
                        String.format("%.1f", menu.getCookSeconds())),
                textX, textY, lineColor);
        textY += 12;
        graphics.text(this.font, Component.translatable(fuelAdjustmentEnabled()
                        ? "lava_infused_redux.gui.furnace.fuel_adjustment.on"
                        : "lava_infused_redux.gui.furnace.fuel_adjustment.off"),
                textX, textY, 0xFFA8A29C);
    }

    private static boolean fuelAdjustmentEnabled() {
        return com.skylark193.lava_infused_redux.Config.ADJUST_FURNACE_FUEL_TO_SPEED.get();
    }

    public boolean isStatsOpen() {
        return statsOpen;
    }

    public int getGuiLeft() {
        return this.leftPos;
    }

    public int getGuiTop() {
        return this.topPos;
    }

    /** Absolute screen rectangle of the stats fly-out (used by the JEI area exclusion). */
    public Rect2i statsFlyoutRect() {
        return new Rect2i(this.leftPos + this.imageWidth + FLYOUT_GAP, this.topPos, FLYOUT_WIDTH, this.imageHeight);
    }
}
