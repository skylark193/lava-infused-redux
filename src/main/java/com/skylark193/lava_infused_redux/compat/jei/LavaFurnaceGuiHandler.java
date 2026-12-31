package com.skylark193.lava_infused_redux.compat.jei;

import java.util.Collection;
import java.util.List;

import com.skylark193.lava_infused_redux.client.LavaFurnaceScreen;
import com.skylark193.lava_infused_redux.furnace.LavaFurnaceTier;

import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.gui.handlers.IGuiClickableArea;
import mezz.jei.api.gui.handlers.IGuiContainerHandler;
import net.minecraft.client.renderer.Rect2i;

/**
 * JEI glue for the Lava-Infused furnace GUI:
 * <ul>
 *   <li>tells JEI the stats fly-out rectangle so the JEI panel never overlaps it;</li>
 *   <li>the vanilla arrow is clickable to show smelting recipes for this furnace, and
 *       the flame opens this tier's speed-adjusted fuel list.</li>
 * </ul>
 */
public final class LavaFurnaceGuiHandler implements IGuiContainerHandler<LavaFurnaceScreen> {

    @Override
    public List<Rect2i> getGuiExtraAreas(final LavaFurnaceScreen screen) {
        return screen.isStatsOpen() ? List.of(screen.statsFlyoutRect()) : List.of();
    }

    @Override
    public Collection<IGuiClickableArea> getGuiClickableAreas(final LavaFurnaceScreen screen,
                                                              final double mouse_x, final double mouse_y) {
        final LavaFurnaceTier tier = screen.getMenu().getTier();
        final int left = screen.getGuiLeft();
        final int top = screen.getGuiTop();
        return List.of(
                IGuiClickableArea.createBasic(
                        left + LavaFurnaceScreen.ARROW_X, top + LavaFurnaceScreen.ARROW_Y,
                        LavaFurnaceScreen.ARROW_W, LavaFurnaceScreen.ARROW_H,
                        RecipeTypes.SMELTING),
                IGuiClickableArea.createBasic(
                        left + LavaFurnaceScreen.FLAME_X, top + LavaFurnaceScreen.FLAME_Y,
                        LavaFurnaceScreen.FLAME_W, LavaFurnaceScreen.FLAME_H,
                        LavaJeiRecipeTypes.of(tier)));
    }
}
