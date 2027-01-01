package com.skylark193.lava_infused_redux.client;

import java.util.List;

import com.skylark193.lava_infused_redux.Config;
import com.skylark193.lava_infused_redux.infuser.LavaInfuserMenu;
import com.skylark193.lava_infused_redux.machine.MachineBonus;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractFurnaceScreen;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.common.NeoForge;
import org.jspecify.annotations.Nullable;

/**
 * GUI for all four Lava-Infuser tiers. Reuses the vanilla furnace panel look (the infuser
 * is furnace-shaped, and infusing has no vanilla recipe-book category — the book opens
 * empty, since infusing recipes are browsing material in JEI instead), plus an "i" info
 * button toggling the stats fly-out (speed, items left on the current fuel, remaining fuel
 * time and time-per-item), exactly like the furnace/crusher screens. The fly-out rectangle
 * is exposed for the JEI plugin's panel exclusion.
 */
public final class LavaInfuserScreen extends AbstractFurnaceScreen<LavaInfuserMenu> {
    private static final Identifier LIT_PROGRESS_SPRITE = Identifier.withDefaultNamespace("container/furnace/lit_progress");
    private static final Identifier BURN_PROGRESS_SPRITE = Identifier.withDefaultNamespace("container/furnace/burn_progress");
    private static final Identifier TEXTURE = Identifier.withDefaultNamespace("textures/gui/container/furnace.png");
    /** Infusing recipes never appear in the vanilla book, so the book is an empty shell. */
    private static final List<RecipeBookComponent.TabInfo> TABS = List.of();

    /** Standard slot recess — the vanilla panel texture has no recess at the bonus slot. */
    private static final Identifier SLOT_RECESS_SPRITE = Identifier.withDefaultNamespace("container/slot");

    // Fly-out open state is remembered across GUI re-opens (static per screen type);
    // client-side only, reset when the game restarts.
    private static boolean statsOpen;

    public LavaInfuserScreen(final LavaInfuserMenu menu, final Inventory inventory, final Component title) {
        super(menu, inventory, title, Component.empty(), TEXTURE, LIT_PROGRESS_SPRITE,
                BURN_PROGRESS_SPRITE, TABS);
    }

    private @Nullable LavaReduxFlyoutRenderer flyoutRenderer;

    @Override
    public void init() {
        super.init();
        this.addRenderableWidget(Button.builder(Component.literal("i"), button -> statsOpen = !statsOpen)
                .bounds(this.leftPos + this.imageWidth - 16, this.topPos + 5, 12, 12)
                .tooltip(Tooltip.create(Component.translatable("lava_infused_redux.gui.infuser.info")))
                .build());
        // subscribe lazily so the fly-out paints over JEI (see LavaReduxFlyoutRenderer)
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
        // standard one behind it, with a faint gold "+" while it is empty
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, SLOT_RECESS_SPRITE,
                this.leftPos + LavaInfuserMenu.BONUS_SLOT_X - 1,
                this.topPos + LavaInfuserMenu.BONUS_SLOT_Y - 1, 18, 18);
        if (this.menu.slots.get(LavaInfuserMenu.BONUS_MENU_SLOT).getItem().isEmpty()) {
            CrusherScreen.drawBonusPlus(graphics, this.leftPos + LavaInfuserMenu.BONUS_SLOT_X,
                    this.topPos + LavaInfuserMenu.BONUS_SLOT_Y);
        }
    }

    void extractStatsFlyout(final GuiGraphicsExtractor graphics) {
        final int x = this.leftPos + this.imageWidth + LavaFurnaceScreen.FLYOUT_GAP;
        final int y = this.topPos;
        final int width = LavaFurnaceScreen.FLYOUT_WIDTH;
        final int height = this.imageHeight;
        graphics.fill(x, y, x + width, y + height, 0xF0141012);
        graphics.fill(x, y, x + width, y + 1, 0xFF7A5230);
        graphics.fill(x, y + height - 1, x + width, y + height, 0xFF7A5230);
        graphics.fill(x, y, x + 1, y + height, 0xFF7A5230);
        graphics.fill(x + width - 1, y, x + width, y + height, 0xFF7A5230);

        final LavaInfuserMenu menu = this.menu;
        final int textX = x + 8;
        final int textWidth = width - 16;
        int textY = y + 9;
        final int titleColor = 0xFFFFB84C;
        final int lineColor = 0xFFE0DCD6;

        textY = LavaFurnaceScreen.drawFlyoutLine(graphics, this.font,
                Component.translatable("lava_infused_redux.gui.infuser.stats"), textX, textY, titleColor,
                textWidth) + 4;
        textY = LavaFurnaceScreen.drawFlyoutLine(graphics, this.font,
                Component.translatable("lava_infused_redux.gui.infuser.speed", menu.getSpeedPercent()),
                textX, textY, lineColor, textWidth) + 2;
        textY = LavaFurnaceScreen.drawFlyoutLine(graphics, this.font,
                Component.translatable("lava_infused_redux.gui.infuser.items_left", menu.getItemsLeft()),
                textX, textY, lineColor, textWidth) + 2;
        textY = LavaFurnaceScreen.drawFlyoutLine(graphics, this.font,
                Component.translatable("lava_infused_redux.gui.infuser.fuel_time", menu.getFuelSeconds()),
                textX, textY, lineColor, textWidth) + 2;
        textY = LavaFurnaceScreen.drawFlyoutLine(graphics, this.font,
                Component.translatable("lava_infused_redux.gui.infuser.cook_time",
                        String.format("%.1f", menu.getCookSeconds())),
                textX, textY, lineColor, textWidth) + 2;
        textY = LavaFurnaceScreen.drawFlyoutLine(graphics, this.font, Component.translatable(fuelAdjustmentEnabled()
                        ? "lava_infused_redux.gui.infuser.fuel_adjustment.on"
                        : "lava_infused_redux.gui.infuser.fuel_adjustment.off"),
                textX, textY, 0xFFA8A29C, textWidth);
        if (menu.isBonusFuelActive()) {
            textY += 12;
            LavaFurnaceScreen.drawFlyoutLine(graphics, this.font,
                    Component.translatable("lava_infused_redux.gui.fuel_bonus",
                            MachineBonus.SPEED_BONUS_PERCENT),
                    textX, textY, 0xFFFFB84C, textWidth);
        }
    }

    private static boolean fuelAdjustmentEnabled() {
        return Config.ADJUST_INFUSER_FUEL_TO_SPEED.get();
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
        return new Rect2i(this.leftPos + this.imageWidth + LavaFurnaceScreen.FLYOUT_GAP,
                this.topPos, LavaFurnaceScreen.FLYOUT_WIDTH, this.imageHeight);
    }
}
