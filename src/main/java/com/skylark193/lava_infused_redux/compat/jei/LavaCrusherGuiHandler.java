package com.skylark193.lava_infused_redux.compat.jei;

import java.util.Collection;
import java.util.List;

import com.skylark193.lava_infused_redux.client.CrusherScreen;
import com.skylark193.lava_infused_redux.client.LavaFurnaceScreen;

import mezz.jei.api.gui.handlers.IGuiClickableArea;
import mezz.jei.api.gui.handlers.IGuiContainerHandler;
import net.minecraft.client.renderer.Rect2i;

/**
 * JEI glue for the Lava-Infused crusher GUI:
 * <ul>
 *   <li>tells JEI the stats fly-out rectangle so the JEI panel never overlaps it;</li>
 *   <li>the progress arrow is clickable to show this crusher's crushing recipes, and
 *       the flame opens this tier's speed-adjusted fuel list.</li>
 * </ul>
 * The crusher draws the exact vanilla furnace panel, so the arrow/flame zones reuse the
 * furnace screen's clickable-area constants.
 */
public final class LavaCrusherGuiHandler implements IGuiContainerHandler<CrusherScreen> {

    @Override
    public List<Rect2i> getGuiExtraAreas(final CrusherScreen screen) {
        return screen.isStatsOpen() ? List.of(screen.statsFlyoutRect()) : List.of();
    }

    @Override
    public Collection<IGuiClickableArea> getGuiClickableAreas(final CrusherScreen screen,
                                                              final double mouse_x, final double mouse_y) {
        final int left = screen.getGuiLeft();
        final int top = screen.getGuiTop();
        return List.of(
                IGuiClickableArea.createBasic(
                        left + LavaFurnaceScreen.ARROW_X, top + LavaFurnaceScreen.ARROW_Y,
                        LavaFurnaceScreen.ARROW_W, LavaFurnaceScreen.ARROW_H,
                        LavaJeiRecipeTypes.CRUSHING),
                IGuiClickableArea.createBasic(
                        left + LavaFurnaceScreen.FLAME_X, top + LavaFurnaceScreen.FLAME_Y,
                        LavaFurnaceScreen.FLAME_W, LavaFurnaceScreen.FLAME_H,
                        LavaJeiRecipeTypes.crusherFuelOf(screen.getMenu().getTier())));
    }
}
