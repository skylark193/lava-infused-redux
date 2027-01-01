package com.skylark193.lava_infused_redux.client;

import com.skylark193.lava_infused_redux.Config;
import com.skylark193.lava_infused_redux.crusher.CrusherMenu;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.common.NeoForge;
import org.jspecify.annotations.Nullable;

/**
 * GUI for all four crusher tiers, drawn with the exact vanilla furnace look (same panel
 * texture, same flame/burn-arrow sprites, same slot layout) so every machine in the mod
 * reads as one family. The tier's GUI title (e.g. "Iron Crusher") replaces the old
 * "Lava-Infused ..." block name, and like the furnaces it carries an "i" button in the
 * top-right corner toggling a stats fly-out on the right-hand side (speed, items left on
 * the current fuel, remaining fuel time and time-per-item), painted above JEI via the
 * shared fly-out renderer.
 */
public final class CrusherScreen extends AbstractContainerScreen<CrusherMenu> {
    private static final Identifier LIT_PROGRESS_SPRITE = Identifier.withDefaultNamespace("container/furnace/lit_progress");
    private static final Identifier BURN_PROGRESS_SPRITE = Identifier.withDefaultNamespace("container/furnace/burn_progress");
    private static final Identifier TEXTURE = Identifier.withDefaultNamespace("textures/gui/container/furnace.png");
    /** Standard slot recess — the vanilla panel texture has no recess at the bonus slot. */
    private static final Identifier SLOT_RECESS_SPRITE = Identifier.withDefaultNamespace("container/slot");

    // fly-out geometry, matching LavaFurnaceScreen
    public static final int FLYOUT_GAP = 4;
    public static final int FLYOUT_WIDTH = 112;

    // Fly-out open state is remembered across GUI re-opens (static per screen type);
    // client-side only, reset when the game restarts.
    private static boolean statsOpen;
    private @Nullable LavaReduxFlyoutRenderer flyoutRenderer;

    public CrusherScreen(final CrusherMenu menu, final Inventory inventory, final Component title) {
        super(menu, inventory, title, 176, 166);
    }

    @Override
    public void init() {
        super.init();
        // center the tier title, like vanilla centers the furnace GUI title
        this.titleLabelX = (this.imageWidth - this.font.width(this.title)) / 2;
        this.addRenderableWidget(Button.builder(Component.literal("i"), button -> statsOpen = !statsOpen)
                .bounds(this.leftPos + this.imageWidth - 16, this.topPos + 5, 12, 12)
                .tooltip(Tooltip.create(Component.translatable("lava_infused_redux.gui.crusher.info")))
                .build());
        // Register lazily on screen open so the listener runs after JEI's and paints the
        // fly-out above its panel (see LavaReduxFlyoutRenderer's javadoc pattern).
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
        // the vanilla furnace panel: slot recesses, static arrow art, inventory section
        graphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, this.leftPos, this.topPos,
                0.0F, 0.0F, this.imageWidth, this.imageHeight, 256, 256);

        // flame over the fuel slot (fuel burn), exactly like vanilla's furnace screen
        if (this.menu.isLit()) {
            final int litProgressHeight = Mth.ceil(this.menu.getLitProgress() * 13.0F) + 1;
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, LIT_PROGRESS_SPRITE,
                    14, 14, 0, 14 - litProgressHeight,
                    this.leftPos + 56, this.topPos + 36 + 14 - litProgressHeight, 14, litProgressHeight);
        }

        // progress arrow between the slots: crush progress instead of cook progress
        final int burnProgressWidth = Mth.ceil(this.menu.getBurnProgress() * 24.0F);
        if (burnProgressWidth > 0) {
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, BURN_PROGRESS_SPRITE,
                    24, 16, 0, 0, this.leftPos + 79, this.topPos + 34, burnProgressWidth, 16);
        }

        // bonus output slot: the panel texture has no recess out here, so draw the
        // standard one behind it (its item renders over this in the slot pass), with a
        // faint gold "+" while it is empty
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, SLOT_RECESS_SPRITE,
                this.leftPos + CrusherMenu.BONUS_SLOT_X - 1,
                this.topPos + CrusherMenu.BONUS_SLOT_Y - 1, 18, 18);
        if (this.menu.slots.get(CrusherMenu.BONUS_SLOT).getItem().isEmpty()) {
            drawBonusPlus(graphics, this.leftPos + CrusherMenu.BONUS_SLOT_X,
                    this.topPos + CrusherMenu.BONUS_SLOT_Y);
        }
    }

    /** Faint gold plus marking the bonus output slot while it is empty. */
    static void drawBonusPlus(final GuiGraphicsExtractor graphics, final int x, final int y) {
        graphics.fill(x + 7, y + 3, x + 9, y + 13, 0x59FFB84C);
        graphics.fill(x + 3, y + 7, x + 13, y + 9, 0x59FFB84C);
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

        final CrusherMenu menu = this.menu;
        final int textX = x + 8;
        final int textWidth = width - 16;
        int textY = y + 9;
        final int titleColor = 0xFFFFB84C;
        final int lineColor = 0xFFE0DCD6;

        textY = LavaFurnaceScreen.drawFlyoutLine(graphics, this.font,
                Component.translatable("lava_infused_redux.gui.crusher.stats"), textX, textY, titleColor,
                textWidth) + 4;
        textY = LavaFurnaceScreen.drawFlyoutLine(graphics, this.font,
                Component.translatable("lava_infused_redux.gui.crusher.speed", menu.getSpeedPercent()),
                textX, textY, lineColor, textWidth) + 2;
        textY = LavaFurnaceScreen.drawFlyoutLine(graphics, this.font,
                Component.translatable("lava_infused_redux.gui.crusher.items_left", menu.getItemsLeft()),
                textX, textY, lineColor, textWidth) + 2;
        textY = LavaFurnaceScreen.drawFlyoutLine(graphics, this.font,
                Component.translatable("lava_infused_redux.gui.crusher.fuel_time", menu.getFuelSeconds()),
                textX, textY, lineColor, textWidth) + 2;
        textY = LavaFurnaceScreen.drawFlyoutLine(graphics, this.font,
                Component.translatable("lava_infused_redux.gui.crusher.crush_time",
                        String.format("%.1f", menu.getCrushSeconds())),
                textX, textY, lineColor, textWidth) + 2;
        textY = LavaFurnaceScreen.drawFlyoutLine(graphics, this.font,
                Component.translatable(Config.ADJUST_CRUSHER_FUEL_TO_SPEED.get()
                        ? "lava_infused_redux.gui.crusher.fuel_adjustment.on"
                        : "lava_infused_redux.gui.crusher.fuel_adjustment.off"),
                textX, textY, 0xFFA8A29C, textWidth);
        if (menu.isBonusFuelActive()) {
            textY += 12;
            LavaFurnaceScreen.drawFlyoutLine(graphics, this.font,
                    Component.translatable("lava_infused_redux.gui.fuel_bonus",
                            com.skylark193.lava_infused_redux.machine.MachineBonus.SPEED_BONUS_PERCENT),
                    textX, textY, 0xFFFFB84C, textWidth);
        }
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
        return new Rect2i(this.leftPos + this.imageWidth + FLYOUT_GAP, this.topPos,
                FLYOUT_WIDTH, this.imageHeight);
    }
}
