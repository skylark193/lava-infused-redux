package com.skylark193.lava_infused_redux.client;

import com.skylark193.lava_infused_redux.fe.EnergyIoMode;
import com.skylark193.lava_infused_redux.fe.GeneratorMenu;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.common.NeoForge;
import org.jspecify.annotations.Nullable;

/**
 * GUI for all four generator tiers, drawn on a vanilla-grey machine panel like the other
 * machines' screens: a fuel slot with the vanilla burn flame over it,
 * a vertical energy bar that fills with the output buffer, six face buttons that cycle
 * each side In → Out → In/Out → Off (border tinted by the current mode, tooltip names the
 * face and mode), and the usual "i" button toggling a live-stats fly-out — stored FE,
 * generation and transfer rates, fuel remaining, the Lava-coal bonus and the sides
 * summary — painted above JEI by the shared fly-out renderer.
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

    /** Face-button grid: three columns × two rows of 22×15 buttons. */
    private static final int FACE_BUTTON_WIDTH = 22;
    private static final int FACE_BUTTON_HEIGHT = 15;
    private static final int FACE_BUTTON_X0 = 103;
    private static final int FACE_BUTTON_Y0 = 18;
    private static final int FACE_BUTTON_GAP_X = 23;
    private static final int FACE_BUTTON_GAP_Y = 17;

    /** Grid slot of each Direction (row-major over the six buttons). */
    private static final Direction[] FACE_ORDER = {
            Direction.UP, Direction.DOWN, Direction.NORTH,
            Direction.SOUTH, Direction.WEST, Direction.EAST};

    private boolean statsOpen;
    private @Nullable LavaReduxFlyoutRenderer flyoutRenderer;
    private final Button[] faceButtons = new Button[6];

    public GeneratorScreen(final GeneratorMenu menu, final Inventory inventory, final Component title) {
        super(menu, inventory, title, 176, 166);
    }

    @Override
    public void init() {
        super.init();
        this.titleLabelX = (this.imageWidth - this.font.width(this.title)) / 2;
        this.addRenderableWidget(Button.builder(Component.literal("i"), button -> this.statsOpen = !this.statsOpen)
                .bounds(this.leftPos + this.imageWidth - 16, this.topPos + 5, 12, 12)
                .tooltip(Tooltip.create(Component.translatable("lava_infused_redux.gui.generator.info")))
                .build());

        for (int slot = 0; slot < FACE_ORDER.length; slot++) {
            final Direction face = FACE_ORDER[slot];
            final Button button = Button.builder(Component.literal(faceInitial(face)), b ->
                            this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId,
                                    GeneratorMenu.FACE_BUTTON_BASE + face.ordinal()))
                    .bounds(this.leftPos + faceButtonX(slot), this.topPos + faceButtonY(slot),
                            FACE_BUTTON_WIDTH, FACE_BUTTON_HEIGHT)
                    .build();
            this.faceButtons[slot] = button;
            this.addRenderableWidget(button);
        }

        // Register lazily on screen open so the listener runs after JEI's and paints the
        // fly-out above its panel (see LavaReduxFlyoutRenderer's javadoc pattern).
        if (this.flyoutRenderer == null) {
            this.flyoutRenderer = new LavaReduxFlyoutRenderer();
            NeoForge.EVENT_BUS.register(this.flyoutRenderer);
        }
        refreshFaceButtons();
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
    public void containerTick() {
        super.containerTick();
        refreshFaceButtons();
    }

    /** Re-point every face button's tooltip at the face's current mode. */
    private void refreshFaceButtons() {
        for (int slot = 0; slot < FACE_ORDER.length; slot++) {
            final Direction face = FACE_ORDER[slot];
            final EnergyIoMode mode = this.menu.faceMode(face);
            this.faceButtons[slot].setTooltip(Tooltip.create(Component.translatable(
                    "lava_infused_redux.gui.fe.face_tooltip",
                    Component.translatable("lava_infused_redux.fe.face." + face.getName()),
                    mode.displayName())));
        }
    }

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

        // burn flame over the fuel slot, vanilla furnace sprite (full flame while lit;
        // the exact remaining burn time reads in the fly-out)
        if (this.menu.isLit()) {
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, LIT_PROGRESS_SPRITE,
                    14, 14, 0, 0,
                    x + GeneratorMenu.FUEL_SLOT_X, y + 20, 14, 14);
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

    @Override
    public void extractContents(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY,
                                final float partialTick) {
        // widgets (the face buttons) draw inside super.extractContents; the mode-coloured
        // 1px frame around each goes over them right after, before slots/tooltips
        super.extractContents(graphics, mouseX, mouseY, partialTick);
        for (int slot = 0; slot < FACE_ORDER.length; slot++) {
            final int color = modeColor(this.menu.faceMode(FACE_ORDER[slot]));
            final int bx = this.leftPos + faceButtonX(slot);
            final int by = this.topPos + faceButtonY(slot);
            graphics.fill(bx, by, bx + FACE_BUTTON_WIDTH, by + 1, color);
            graphics.fill(bx, by + FACE_BUTTON_HEIGHT - 1, bx + FACE_BUTTON_WIDTH, by + FACE_BUTTON_HEIGHT, color);
            graphics.fill(bx, by, bx + 1, by + FACE_BUTTON_HEIGHT, color);
            graphics.fill(bx + FACE_BUTTON_WIDTH - 1, by, bx + FACE_BUTTON_WIDTH, by + FACE_BUTTON_HEIGHT, color);
        }
    }

    // ------------------------------------------------------------------ face button geometry

    private static String faceInitial(final Direction face) {
        return switch (face) {
            case DOWN -> "D";
            case UP -> "U";
            case NORTH -> "N";
            case SOUTH -> "S";
            case WEST -> "W";
            case EAST -> "E";
        };
    }

    private static int faceButtonX(final int gridSlot) {
        return FACE_BUTTON_X0 + (gridSlot % 3) * FACE_BUTTON_GAP_X;
    }

    private static int faceButtonY(final int gridSlot) {
        return FACE_BUTTON_Y0 + (gridSlot / 3) * FACE_BUTTON_GAP_Y;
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
        final int x = this.leftPos + this.imageWidth + FLYOUT_GAP;
        final int y = this.topPos;
        final int width = FLYOUT_WIDTH;
        final int height = this.imageHeight;
        graphics.fill(x, y, x + width, y + height, FLYOUT_FILL);
        graphics.fill(x, y, x + width, y + 1, FLYOUT_BORDER);
        graphics.fill(x, y + height - 1, x + width, y + height, FLYOUT_BORDER);
        graphics.fill(x, y, x + 1, y + height, FLYOUT_BORDER);
        graphics.fill(x + width - 1, y, x + width, y + height, FLYOUT_BORDER);

        final GeneratorMenu menu = this.menu;
        final int textX = x + 8;
        final int textWidth = width - 16;
        int textY = y + 9;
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
