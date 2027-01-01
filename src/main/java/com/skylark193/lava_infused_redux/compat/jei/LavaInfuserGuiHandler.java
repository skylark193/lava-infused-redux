package com.skylark193.lava_infused_redux.compat.jei;

import java.util.Collection;
import java.util.List;

import com.skylark193.lava_infused_redux.client.LavaFurnaceScreen;
import com.skylark193.lava_infused_redux.client.LavaInfuserScreen;
import com.skylark193.lava_infused_redux.infuser.LavaInfuserTier;

import mezz.jei.api.gui.handlers.IGuiClickableArea;
import mezz.jei.api.gui.handlers.IGuiContainerHandler;
import net.minecraft.client.renderer.Rect2i;

/**
 * JEI glue for the Lava-Infuser GUI:
 * <ul>
 *   <li>tells JEI the stats fly-out rectangle so the JEI panel never overlaps it;</li>
 *   <li>the (furnace-style) arrow is clickable to show the infusing category, and the
 *       flame opens this tier's speed-adjusted fuel list.</li>
 * </ul>
 */
public final class LavaInfuserGuiHandler implements IGuiContainerHandler<LavaInfuserScreen> {

    @Override
    public List<Rect2i> getGuiExtraAreas(final LavaInfuserScreen screen) {
        return screen.isStatsOpen() ? List.of(screen.statsFlyoutRect()) : List.of();
    }

    @Override
    public Collection<IGuiClickableArea> getGuiClickableAreas(final LavaInfuserScreen screen,
                                                              final double mouse_x, final double mouse_y) {
        final LavaInfuserTier tier = screen.getMenu().getTier();
        final int left = screen.getGuiLeft();
        final int top = screen.getGuiTop();
        return List.of(
                IGuiClickableArea.createBasic(
                        left + LavaFurnaceScreen.ARROW_X, top + LavaFurnaceScreen.ARROW_Y,
                        LavaFurnaceScreen.ARROW_W, LavaFurnaceScreen.ARROW_H,
                        LavaJeiRecipeTypes.INFUSING),
                IGuiClickableArea.createBasic(
                        left + LavaFurnaceScreen.FLAME_X, top + LavaFurnaceScreen.FLAME_Y,
                        LavaFurnaceScreen.FLAME_W, LavaFurnaceScreen.FLAME_H,
                        LavaJeiRecipeTypes.infuserFuelOf(tier)));
    }
}
