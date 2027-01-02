package com.skylark193.lava_infused_redux.client;

import com.skylark193.lava_infused_redux.fe.EnergyIoMode;
import com.skylark193.lava_infused_redux.fe.GeneratorMenu;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.common.NeoForge;
import org.jspecify.annotations.Nullable;

/**
 * GUI for all four generator tiers, drawn on a vanilla-grey machine panel like the other
 * machines' screens: a fuel slot with the vanilla burn flame over it, a vertical energy
 * bar that fills with the output buffer, and two top-right buttons — "i" toggling the
 * live-stats fly-out, "s" toggling the <em>face configuration fly-out</em>. The faces
 * fly-out (painted above JEI by {@link LavaReduxFlyoutRenderer}, and excluded from JEI
 * via {@code LavaFeGuiHandlers}) lists all six sides with their mode, a colour chip and
 * an icon preview of whatever block sits on that face; clicking a row cycles that face
 * Out ⇄ Off on the real block (generators are source-only).
 */
public final class GeneratorScreen extends AbstractContainerScreen<GeneratorMenu> {
    private static final Identifier LIT_PROGRESS_SPRITE =
            Identifier.withDefaultNamespace("container/furnace/lit_progress");
    /** Standard slot recess — our panel draws one behind every slot. */
    private static final Identifier SLOT_RECESS_SPRITE =
            Identifier.withDefaultNamespace("container/slot");

    // fly-out geometry, matching the other machine screens
    public static final int FLYOUT_GAP = 4;
    public static final int FLYOUT_WIDTH = 112;

    /** Faces fly-out row layout (relative to the fly-out's top-left). */
    private static final int ROWS_Y0 = 24;
    private static final int ROW_HEIGHT = 20;

    // panel style: vanilla GUI greys, matching the furnace/crusher/infuser panels
    private static final int PANEL_FILL = 0xFFC6C6C6;
    private static final int PANEL_BORDER = 0xFF555555;
    private static final int PANEL_DIVIDER = 0xFF8B8B8B;
    private static final int BAR_BG = 0xFF2B2B2B;
    private static final int BAR_FILL = 0xFFFFB84C;

    // stats fly-out keeps the mod's dark fly-out style used by every machine
    private static final int FLYOUT_FILL = 0xF0141012;
    private static final int FLYOUT_BORDER = 0xFF7A5230;

    /** Energy bar rectangle inside the panel (x from left edge, y from top, w, h). */
    private static final int BAR_X = 80;
    private static final int BAR_Y = 18;
    private static final int BAR_WIDTH = 12;
    private static final int BAR_HEIGHT = 52;

    /** Row order in the faces fly-out. */
    private static final Direction[] FACE_ORDER = {
            Direction.UP, Direction.DOWN, Direction.NORTH,
            Direction.SOUTH, Direction.WEST, Direction.EAST};

    // Fly-out open state is remembered across GUI re-opens (static per screen type):
    // opening a fly-out and leaving the GUI keeps it open next time, until the player
    // closes it themselves. Client-side only, reset when the game restarts.
    private static boolean statsOpen;
    private static boolean facesOpen;
    private int hoveredFaceRow = -1;
    private @Nullable LavaReduxFlyoutRenderer flyoutRenderer;

    public GeneratorScreen(final GeneratorMenu menu, final Inventory inventory, final Component title) {
        super(menu, inventory, title, 176, 166);
    }

    @Override
    public void init() {
        super.init();
        this.titleLabelX = (this.imageWidth - this.font.width(this.title)) / 2;
        this.addRenderableWidget(Button.builder(Component.literal("i"), button -> {
                    statsOpen = !statsOpen;
                    facesOpen = false;
                })
                .bounds(this.leftPos + this.imageWidth - 16, this.topPos + 5, 12, 12)
                .tooltip(Tooltip.create(Component.translatable("lava_infused_redux.gui.generator.info")))
                .build());
        this.addRenderableWidget(Button.builder(Component.literal("s"), button -> {
                    facesOpen = !facesOpen;
                    statsOpen = false;
                })
                .bounds(this.leftPos + this.imageWidth - 30, this.topPos + 5, 12, 12)
                .tooltip(Tooltip.create(Component.translatable("lava_infused_redux.gui.fe.faces")))
                .build());

        // Register lazily on screen open so the listener runs after JEI's and paints the
        // fly-outs above its panel (see LavaReduxFlyoutRenderer's javadoc pattern).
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

    // ------------------------------------------------------------------ panel

    @Override
    public void extractBackground(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY,
                                  final float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);

        final int x = this.leftPos;
        final int y = this.topPos;
        final int width = this.imageWidth;
        final int height = this.imageHeight;

        // vanilla-grey machine panel with a dark bevel, like the other machines' screens
        graphics.fill(x, y, x + width, y + height, PANEL_FILL);
        graphics.fill(x, y, x + width, y + 1, PANEL_BORDER);
        graphics.fill(x, y + height - 1, x + width, y + height, PANEL_BORDER);
        graphics.fill(x, y, x + 1, y + height, PANEL_BORDER);
        graphics.fill(x + width - 1, y, x + width, y + height, PANEL_BORDER);
        // divider above the player-inventory rows
        graphics.fill(x + 4, y + 79, x + width - 4, y + 80, PANEL_DIVIDER);

        // slot recesses behind every slot (machine + player), vanilla sprite
        for (final var slot : this.menu.slots) {
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, SLOT_RECESS_SPRITE,
                    x + slot.x - 1, y + slot.y - 1, 18, 18);
        }

        // burn flame over the fuel slot, vanilla furnace sprite (full flame while lit);
        // seconds left print centred UNDER the fuel slot — beside the flame it read as a
        // label glued to the icon, below the slot it stays legible at a glance without
        // opening the stats fly-out
        if (this.menu.isLit()) {
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, LIT_PROGRESS_SPRITE,
                    14, 14, 0, 0,
                    x + GeneratorMenu.FUEL_SLOT_X, y + 20, 14, 14);
            final Component fuelLeft = Component.translatable("lava_infused_redux.gui.fe.fuel_left",
                    this.menu.getFuelSeconds());
            graphics.text(this.font, fuelLeft,
                    x + GeneratorMenu.FUEL_SLOT_X + 9 - this.font.width(fuelLeft) / 2,
                    y + GeneratorMenu.FUEL_SLOT_Y + 21, 0xFF3A3A3A);
        }

        // energy bar: capacity frame, dark well, fill grows from the bottom
        graphics.fill(x + BAR_X - 1, y + BAR_Y - 1,
                x + BAR_X + BAR_WIDTH + 1, y + BAR_Y + BAR_HEIGHT + 1, PANEL_BORDER);
        graphics.fill(x + BAR_X, y + BAR_Y, x + BAR_X + BAR_WIDTH, y + BAR_Y + BAR_HEIGHT, BAR_BG);
        final int fillHeight = Mth.floor(this.menu.getEnergyFill() * (BAR_HEIGHT - 2));
        if (fillHeight > 0) {
            graphics.fill(x + BAR_X + 1, y + BAR_Y + BAR_HEIGHT - 1 - fillHeight,
                    x + BAR_X + BAR_WIDTH - 1, y + BAR_Y + BAR_HEIGHT - 1, BAR_FILL);
        }
    }

    // ------------------------------------------------------------------ mouse -> face rows

    @Override
    public boolean mouseClicked(final MouseButtonEvent event, final boolean doubleClick) {
        if (facesOpen && event.button() == 0) {
            final int row = rowAt(event.x(), event.y());
            if (row >= 0) {
                this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId,
                        GeneratorMenu.FACE_BUTTON_BASE + FACE_ORDER[row].ordinal());
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public void mouseMoved(final double mouseX, final double mouseY) {
        this.hoveredFaceRow = facesOpen ? rowAt(mouseX, mouseY) : -1;
        super.mouseMoved(mouseX, mouseY);
    }

    /** Faces fly-out row hit-test: 0..5 for a row, -1 outside. */
    private int rowAt(final double mouseX, final double mouseY) {
        final int x = this.leftPos + this.imageWidth + FLYOUT_GAP;
        final int y = this.topPos;
        if (mouseX < x || mouseX >= x + FLYOUT_WIDTH || mouseY < y || mouseY >= y + this.imageHeight) {
            return -1;
        }
        final int row = (int) ((mouseY - (y + ROWS_Y0)) / ROW_HEIGHT);
        return row >= 0 && row < FACE_ORDER.length && mouseY >= y + ROWS_Y0 ? row : -1;
    }

    static int modeColor(final EnergyIoMode mode) {
        return switch (mode) {
            case INPUT -> 0xFF7BD385;
            case OUTPUT -> 0xFFFFC94A;
            case IN_OUT -> 0xFFFF8A4C;
            case OFF -> 0xFF6E6A66;
        };
    }

    // ------------------------------------------------------------------ stats fly-out

    void extractStatsFlyout(final GuiGraphicsExtractor graphics) {
        drawFlyoutFrame(graphics);

        final GeneratorMenu menu = this.menu;
        final int x = this.leftPos + this.imageWidth + FLYOUT_GAP;
        final int textX = x + 8;
        final int textWidth = FLYOUT_WIDTH - 16;
        int textY = this.topPos + 9;
        final int titleColor = 0xFFFFB84C;
        final int lineColor = 0xFFE0DCD6;

        textY = LavaFurnaceScreen.drawFlyoutLine(graphics, this.font,
                Component.translatable("lava_infused_redux.gui.generator.stats"), textX, textY,
                titleColor, textWidth) + 4;
        textY = LavaFurnaceScreen.drawFlyoutLine(graphics, this.font,
                Component.translatable("lava_infused_redux.jade.fe.stored",
                        menu.getEnergyStored(), menu.getBufferCapacity()),
                textX, textY, lineColor, textWidth) + 2;
        textY = LavaFurnaceScreen.drawFlyoutLine(graphics, this.font,
                Component.translatable("lava_infused_redux.jade.fe.generator.rate", menu.getFePerTick()),
                textX, textY, lineColor, textWidth) + 2;
        textY = LavaFurnaceScreen.drawFlyoutLine(graphics, this.font,
                Component.translatable("lava_infused_redux.jade.fe.transfer", menu.getTransferFePerTick()),
                textX, textY, lineColor, textWidth) + 2;
        textY = LavaFurnaceScreen.drawFlyoutLine(graphics, this.font,
                Component.translatable("lava_infused_redux.jade.fe.generator.burning", menu.getFuelSeconds()),
                textX, textY, lineColor, textWidth) + 2;
        final int[] sides = faceCounts(menu);
        textY = LavaFurnaceScreen.drawFlyoutLine(graphics, this.font,
                Component.translatable("lava_infused_redux.gui.fe.sides",
                        sides[0], sides[1], sides[2], sides[3]),
                textX, textY, lineColor, textWidth);
        if (menu.isBonusFuelActive()) {
            textY += 12;
            LavaFurnaceScreen.drawFlyoutLine(graphics, this.font,
                    Component.translatable("lava_infused_redux.gui.fe.coal_bonus",
                            menu.getBonusPercent()),
                    textX, textY, 0xFFFFB84C, textWidth);
        }
    }

    // ------------------------------------------------------------------ faces fly-out

    void extractFacesFlyout(final GuiGraphicsExtractor graphics) {
        final int x = drawFlyoutFrame(graphics);

        final int iconX = x + FLYOUT_WIDTH - 22;
        final int textX = x + 16;
        graphics.text(this.font, Component.translatable("lava_infused_redux.gui.fe.faces_title"),
                x + 8, this.topPos + 8, 0xFFFFB84C);

        final @Nullable BlockPos machinePos = this.menu.getBlockPos();
        for (int row = 0; row < FACE_ORDER.length; row++) {
            final Direction face = FACE_ORDER[row];
            final int ry = this.topPos + ROWS_Y0 + row * ROW_HEIGHT;

            if (row == this.hoveredFaceRow) {
                graphics.fill(x + 4, ry - 2, x + FLYOUT_WIDTH - 4, ry + ROW_HEIGHT - 3, 0x28FFFFFF);
            }

            final EnergyIoMode mode = this.menu.faceMode(face);
            graphics.fill(x + 8, ry + 1, x + 11, ry + 13, modeColor(mode));

            graphics.text(this.font, Component.translatable("lava_infused_redux.fe.face." + face.getName()),
                    textX, ry + 1, 0xFFE0DCD6);
            final Component modeName = mode.displayName();
            graphics.text(this.font, modeName, iconX - 3 - this.font.width(modeName), ry + 1,
                    modeColor(mode));

            // preview: the block sitting on that face, if any
            final ItemStack preview = previewStack(machinePos, face);
            if (preview.isEmpty()) {
                graphics.fill(iconX + 3, ry + 7, iconX + 13, ry + 8, 0xFF6E6A66);
            } else {
                graphics.item(preview, iconX, ry);
            }
        }

        // bottom line: click hint, or the hovered face's full connection name — clipped
        // with an ellipsis so long block names (e.g. "Diamond Lava-Infused Energy Cable")
        // never print past the panel edge
        final int hintY = this.topPos + this.imageHeight - 14;
        final String footer;
        if (this.hoveredFaceRow >= 0) {
            final ItemStack preview = previewStack(machinePos, FACE_ORDER[this.hoveredFaceRow]);
            footer = preview.isEmpty()
                    ? Component.translatable("lava_infused_redux.gui.fe.faces_none").getString()
                    : preview.getHoverName().getString();
        } else {
            footer = Component.translatable("lava_infused_redux.gui.fe.faces_hint").getString();
        }
        graphics.text(this.font, fitToWidth(this.font, footer, FLYOUT_WIDTH - 16),
                x + 8, hintY, 0xFFA8A29C);
    }

    /** Ellipsis-truncate {@code text} to at most {@code maxWidth} px (fly-out text containment). */
    static String fitToWidth(final net.minecraft.client.gui.Font font, final String text,
                             final int maxWidth) {
        if (font.width(text) <= maxWidth) {
            return text;
        }
        int end = text.length();
        while (end > 0 && font.width(text.substring(0, end) + "...") > maxWidth) {
            end--;
        }
        return text.substring(0, end) + "...";
    }

    /** Icon for whatever block occupies the face's neighbour position (empty = nothing). */
    private ItemStack previewStack(final @Nullable BlockPos machinePos, final Direction face) {
        if (machinePos == null || this.minecraft.level == null) {
            return ItemStack.EMPTY;
        }
        final BlockState neighbour = this.minecraft.level.getBlockState(machinePos.relative(face));
        if (neighbour.isAir() || neighbour.getBlock().asItem() == Items.AIR) {
            return ItemStack.EMPTY;
        }
        return new ItemStack(neighbour.getBlock().asItem());
    }

    /** Paints the shared dark fly-out frame; returns its left x. */
    private int drawFlyoutFrame(final GuiGraphicsExtractor graphics) {
        final int x = this.leftPos + this.imageWidth + FLYOUT_GAP;
        final int y = this.topPos;
        final int width = FLYOUT_WIDTH;
        final int height = this.imageHeight;
        graphics.fill(x, y, x + width, y + height, FLYOUT_FILL);
        graphics.fill(x, y, x + width, y + 1, FLYOUT_BORDER);
        graphics.fill(x, y + height - 1, x + width, y + height, FLYOUT_BORDER);
        graphics.fill(x, y, x + 1, y + height, FLYOUT_BORDER);
        graphics.fill(x + width - 1, y, x + width, y + height, FLYOUT_BORDER);
        return x;
    }

    private int[] faceCounts(final GeneratorMenu menu) {
        int inputs = 0;
        int outputs = 0;
        int inOut = 0;
        int off = 0;
        for (final Direction face : Direction.values()) {
            switch (menu.faceMode(face)) {
                case INPUT -> inputs++;
                case OUTPUT -> outputs++;
                case IN_OUT -> inOut++;
                case OFF -> off++;
            }
        }
        return new int[]{inputs, outputs, inOut, off};
    }

    public boolean isStatsOpen() {
        return statsOpen;
    }

    public boolean isFacesOpen() {
        return facesOpen;
    }

    public int getGuiLeft() {
        return this.leftPos;
    }

    public int getGuiTop() {
        return this.topPos;
    }

    /** Absolute screen rectangle of the open fly-out — stats or faces (JEI exclusion). */
    public Rect2i flyoutRect() {
        return new Rect2i(this.leftPos + this.imageWidth + FLYOUT_GAP, this.topPos,
                FLYOUT_WIDTH, this.imageHeight);
    }
}
