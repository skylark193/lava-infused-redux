package com.skylark193.lava_infused_redux.client;

import java.util.List;

import com.skylark193.lava_infused_redux.furnace.LavaFurnaceMenu;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractFurnaceScreen;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import net.minecraft.client.gui.screens.recipebook.SearchRecipeBookCategory;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeBookCategories;
import net.neoforged.neoforge.common.NeoForge;
import org.jspecify.annotations.Nullable;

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
    public static final int FLYOUT_WIDTH = 112;

    // clickable zones over the vanilla GUI's arrow and flame art (relative to GUI
    // top-left) — identical art positions in the furnace and crusher GUIs
    public static final int ARROW_X = 79, ARROW_Y = 34, ARROW_W = 24, ARROW_H = 16;
    public static final int FLAME_X = 56, FLAME_Y = 36, FLAME_W = 14, FLAME_H = 14;
    /** Standard slot recess — the vanilla panel texture has no recess at the bonus slot. */
    private static final Identifier SLOT_RECESS_SPRITE = Identifier.withDefaultNamespace("container/slot");

    // Fly-out open state is remembered across GUI re-opens (static per screen type);
    // client-side only, reset when the game restarts.
    private static boolean statsOpen;

    public LavaFurnaceScreen(final LavaFurnaceMenu menu, final Inventory inventory, final Component title) {
        super(menu, inventory, title, FILTER_NAME, TEXTURE, LIT_PROGRESS_SPRITE, BURN_PROGRESS_SPRITE, TABS);
    }

    private @Nullable LavaReduxFlyoutRenderer flyoutRenderer;

    @Override
    public void init() {
        super.init();
        this.addRenderableWidget(Button.builder(Component.literal("i"), button -> statsOpen = !statsOpen)
                .bounds(this.leftPos + this.imageWidth - 16, this.topPos + 5, 12, 12)
                .tooltip(Tooltip.create(Component.translatable("lava_infused_redux.gui.furnace.info")))
                .build());
        // Subscribe lazily, when the first furnace screen opens: JEI draws its panel on
        // ScreenEvent.Render.Foreground at EventPriority.LOWEST, and same-priority listeners
        // fire in registration order. Subscribing now (well after JEI's mod-construction
        // registration) guarantees ours runs last, so the fly-out paints on top of JEI —
        // which is required because JEI's exclusion areas only block its grid slots, while
        // its opaque panel background would otherwise cover anything the screen draws.
        if (this.flyoutRenderer == null) {
            this.flyoutRenderer = new LavaReduxFlyoutRenderer();
            NeoForge.EVENT_BUS.register(this.flyoutRenderer);
        }
    }

    @Override
    public void removed() {
        super.removed();
        if (this.flyoutRenderer != null) {
            NeoForge.EVENT_BUS.unregister(this.flyoutRenderer);
            this.flyoutRenderer = null;
        }
    }

    @Override
    public void extractBackground(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY,
                                  final float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
        // bonus output slot: the panel texture has no recess out here, so draw the
        // standard one behind it (its item renders over this in the slot pass), with a
        // faint gold "+" while it is empty
        graphics.blitSprite(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, SLOT_RECESS_SPRITE,
                this.leftPos + LavaFurnaceMenu.BONUS_SLOT_X - 1,
                this.topPos + LavaFurnaceMenu.BONUS_SLOT_Y - 1, 18, 18);
        if (this.menu.slots.get(LavaFurnaceMenu.BONUS_MENU_SLOT).getItem().isEmpty()) {
            CrusherScreen.drawBonusPlus(graphics, this.leftPos + LavaFurnaceMenu.BONUS_SLOT_X,
                    this.topPos + LavaFurnaceMenu.BONUS_SLOT_Y);
        }
    }

    void extractStatsFlyout(final GuiGraphicsExtractor graphics) {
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
        final int textWidth = width - 16;
        int textY = y + 9;
        final int titleColor = 0xFFFFB84C;
        final int lineColor = 0xFFE0DCD6;

        textY = drawFlyoutLine(graphics, this.font,
                Component.translatable("lava_infused_redux.gui.furnace.stats"), textX, textY, titleColor,
                textWidth) + 4;
        textY = drawFlyoutLine(graphics, this.font,
                Component.translatable("lava_infused_redux.gui.furnace.speed", menu.getSpeedPercent()),
                textX, textY, lineColor, textWidth) + 2;
        textY = drawFlyoutLine(graphics, this.font,
                Component.translatable("lava_infused_redux.gui.furnace.items_left", menu.getItemsLeft()),
                textX, textY, lineColor, textWidth) + 2;
        textY = drawFlyoutLine(graphics, this.font,
                Component.translatable("lava_infused_redux.gui.furnace.fuel_time", menu.getFuelSeconds()),
                textX, textY, lineColor, textWidth) + 2;
        textY = drawFlyoutLine(graphics, this.font,
                Component.translatable("lava_infused_redux.gui.furnace.cook_time",
                        String.format("%.1f", menu.getCookSeconds())),
                textX, textY, lineColor, textWidth) + 2;
        textY = drawFlyoutLine(graphics, this.font, Component.translatable(fuelAdjustmentEnabled()
                        ? "lava_infused_redux.gui.furnace.fuel_adjustment.on"
                        : "lava_infused_redux.gui.furnace.fuel_adjustment.off"),
                textX, textY, 0xFFA8A29C, textWidth);
        if (menu.isBonusFuelActive()) {
            textY += 12;
            drawFlyoutLine(graphics, this.font, Component.translatable("lava_infused_redux.gui.fuel_bonus",
                            com.skylark193.lava_infused_redux.machine.MachineBonus.SPEED_BONUS_PERCENT),
                    textX, textY, 0xFFFFB84C, textWidth);
        }
    }

    /**
     * Draws one fly-out text line, wrapped to the panel's text width so long lines and
     * translations never run past the panel border. Returns the y just below the drawn
     * text (callers add the small inter-line gap on top). Shared with the crusher and
     * infuser fly-outs.
     */
    static int drawFlyoutLine(final GuiGraphicsExtractor graphics, final Font font, final Component text,
                              final int x, final int y, final int color, final int maxWidth) {
        int lineY = y;
        for (final FormattedCharSequence line : font.split(text, maxWidth)) {
            graphics.text(font, line, x, lineY, color);
            lineY += font.lineHeight + 1;
        }
        return lineY;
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
