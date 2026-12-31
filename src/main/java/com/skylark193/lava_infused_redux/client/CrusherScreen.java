package com.skylark193.lava_infused_redux.client;

import com.skylark193.lava_infused_redux.crusher.CrusherMenu;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/**
 * GUI for all four Lava-Infused Crusher tiers. There is no GUI texture — the panel, slot
 * recesses and arrow are drawn with flat fills — and the "arrow" doubles as the progress
 * bar: it lights up left-to-right in magma orange as an item is crushed (the block entity
 * syncs its timer every tick, so the client needs no animation of its own).
 */
public final class CrusherScreen extends AbstractContainerScreen<CrusherMenu> {
    private static final int PANEL_BG = 0xFFC6C6C6;
    private static final int PANEL_BORDER = 0xFF2B2B2B;
    private static final int RECESS_BG = 0xFF8B8B8B;
    private static final int RECESS_SHADOW = 0xFF373737;
    private static final int RECESS_HIGHLIGHT = 0xFFDBDBDB;
    private static final int ARROW_IDLE = 0xFF6B6B6B;
    private static final int ARROW_LIT = 0xFFE88C37;

    // arrow art (relative to GUI top-left); input 56,35 output 116,35
    private static final int ARROW_TAIL_X = 80, ARROW_TAIL_Y = 42, ARROW_TAIL_W = 19, ARROW_TAIL_H = 3;
    private static final int ARROW_FULL_W = 25; // tail + head, used to scale the lit overlay

    public CrusherScreen(final CrusherMenu menu, final Inventory inventory, final Component title) {
        super(menu, inventory, title, 176, 166);
    }

    @Override
    public void extractContents(final GuiGraphicsExtractor graphics, final int mouseX,
                                final int mouseY, final float partialTick) {
        drawPanel(graphics);
        super.extractContents(graphics, mouseX, mouseY, partialTick);
    }

    /** Panel and slot recesses, drawn in absolute screen coordinates before the translate. */
    private void drawPanel(final GuiGraphicsExtractor graphics) {
        final int x = this.leftPos;
        final int y = this.topPos;
        graphics.fill(x - 1, y - 1, x + this.imageWidth + 1, y + this.imageHeight + 1, PANEL_BORDER);
        graphics.fill(x, y, x + this.imageWidth, y + this.imageHeight, PANEL_BG);
        drawRecess(graphics, x + 56, y + 35);
        drawRecess(graphics, x + 116, y + 35);
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                drawRecess(graphics, x + 8 + col * 18, y + 84 + row * 18);
            }
        }
        for (int col = 0; col < 9; col++) {
            drawRecess(graphics, x + 8 + col * 18, y + 142);
        }
    }

    /** Furnace-style recessed slot: dark frame, gray floor, shadow top/left, highlight bottom/right. */
    private static void drawRecess(final GuiGraphicsExtractor graphics, final int slotX, final int slotY) {
        graphics.fill(slotX - 1, slotY - 1, slotX + 19, slotY + 19, RECESS_SHADOW);
        graphics.fill(slotX, slotY, slotX + 18, slotY + 18, RECESS_BG);
        graphics.fill(slotX, slotY, slotX + 18, slotY + 1, RECESS_SHADOW);
        graphics.fill(slotX, slotY, slotX + 1, slotY + 18, RECESS_SHADOW);
        graphics.fill(slotX, slotY + 17, slotX + 18, slotY + 18, RECESS_HIGHLIGHT);
        graphics.fill(slotX + 17, slotY, slotX + 18, slotY + 18, RECESS_HIGHLIGHT);
    }

    @Override
    protected void extractLabels(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY) {
        super.extractLabels(graphics, mouseX, mouseY);
        drawArrow(graphics);

        graphics.text(this.font,
                Component.translatable("lava_infused_redux.gui.crusher.speed", this.menu.getSpeedPercent()),
                (this.imageWidth - this.font.width(Component.translatable(
                        "lava_infused_redux.gui.crusher.speed", this.menu.getSpeedPercent()))) / 2,
                60, 0xFF4C4C4C);
    }

    /** Gray arrow shape, lit portion painted magma orange according to the synced timer. */
    private void drawArrow(final GuiGraphicsExtractor graphics) {
        graphics.fill(ARROW_TAIL_X, ARROW_TAIL_Y, ARROW_TAIL_X + ARROW_TAIL_W, ARROW_TAIL_Y + ARROW_TAIL_H, ARROW_IDLE);
        graphics.fill(ARROW_TAIL_X + 19, ARROW_TAIL_Y - 2, ARROW_TAIL_X + 21, ARROW_TAIL_Y + 5, ARROW_IDLE);
        graphics.fill(ARROW_TAIL_X + 21, ARROW_TAIL_Y - 1, ARROW_TAIL_X + 23, ARROW_TAIL_Y + 4, ARROW_IDLE);
        graphics.fill(ARROW_TAIL_X + 23, ARROW_TAIL_Y, ARROW_TAIL_X + 25, ARROW_TAIL_Y + 3, ARROW_IDLE);

        final int total = Math.max(1, this.menu.getTotal());
        final int lit = (int) (ARROW_FULL_W * Math.min(1.0, this.menu.getProgress() / (double) total));
        if (lit > 0) {
            final int litRight = ARROW_TAIL_X + Math.min(lit, 19);
            graphics.fill(ARROW_TAIL_X, ARROW_TAIL_Y, litRight, ARROW_TAIL_Y + ARROW_TAIL_H, ARROW_LIT);
            if (lit > 19) {
                final int headRight = Math.min(ARROW_TAIL_X + lit, ARROW_TAIL_X + 25);
                graphics.fill(ARROW_TAIL_X + 19, ARROW_TAIL_Y - 2, Math.min(headRight, ARROW_TAIL_X + 21), ARROW_TAIL_Y + 5, ARROW_LIT);
                if (lit > 21) {
                    graphics.fill(ARROW_TAIL_X + 21, ARROW_TAIL_Y - 1, Math.min(headRight, ARROW_TAIL_X + 23), ARROW_TAIL_Y + 4, ARROW_LIT);
                }
                if (lit > 23) {
                    graphics.fill(ARROW_TAIL_X + 23, ARROW_TAIL_Y, headRight, ARROW_TAIL_Y + 3, ARROW_LIT);
                }
            }
        }
    }
}
