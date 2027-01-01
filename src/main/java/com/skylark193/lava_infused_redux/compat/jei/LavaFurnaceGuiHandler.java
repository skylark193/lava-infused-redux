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
 *   <li>tells JEI the stats fly-out rectangle (absolute screen coords) so the JEI panel
 *       never overlaps it;</li>
 *   <li>the vanilla arrow is clickable to show smelting recipes for this furnace, and
 *       the flame opens this tier's speed-adjusted fuel list.</li>
 * </ul>
 * Note: JEI hands {@code getGuiClickableAreas} mouse coordinates already relative to the
 * GUI's top-left, and offsets the returned areas back to screen space itself — so the
 * clickable areas must be GUI-relative. (Absolute rects silently never match unless the
 * GUI sits at 0,0.)
 */
public final class LavaFurnaceGuiHandler implements IGuiContainerHandler<LavaFurnaceScreen> {

    @Override
    public List<Rect2i> getGuiExtraAreas(final LavaFurnaceScreen screen) {
        return screen.isStatsOpen() ? List.of(screen.statsFlyoutRect()) : List.of();
    }

    @Override
    public Collection<IGuiClickableArea> getGuiClickableAreas(final LavaFurnaceScreen screen,
                                                              final double guiMouseX, final double guiMouseY) {
        final LavaFurnaceTier tier = screen.getMenu().getTier();
        return List.of(
                IGuiClickableArea.createBasic(
                        LavaFurnaceScreen.ARROW_X, LavaFurnaceScreen.ARROW_Y,
                        LavaFurnaceScreen.ARROW_W, LavaFurnaceScreen.ARROW_H,
                        RecipeTypes.SMELTING),
                IGuiClickableArea.createBasic(
                        LavaFurnaceScreen.FLAME_X, LavaFurnaceScreen.FLAME_Y,
                        LavaFurnaceScreen.FLAME_W, LavaFurnaceScreen.FLAME_H,
                        LavaJeiRecipeTypes.of(tier)));
    }
}
