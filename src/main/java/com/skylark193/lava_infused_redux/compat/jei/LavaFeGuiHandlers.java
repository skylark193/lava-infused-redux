package com.skylark193.lava_infused_redux.compat.jei;

import java.util.List;

import com.skylark193.lava_infused_redux.client.BatteryScreen;
import com.skylark193.lava_infused_redux.client.GeneratorScreen;

import mezz.jei.api.gui.handlers.IGuiContainerHandler;
import net.minecraft.client.renderer.Rect2i;

/**
 * JEI glue for the FE machine GUIs (generator and battery): the stats fly-out is
 * excluded so the JEI panel never overlaps it. No clickable recipe areas — these
 * machines have no recipe categories of their own.
 */
public final class LavaFeGuiHandlers {
    private LavaFeGuiHandlers() {
    }

    public static final class GeneratorGuiHandler implements IGuiContainerHandler<GeneratorScreen> {
        @Override
        public List<Rect2i> getGuiExtraAreas(final GeneratorScreen screen) {
            return screen.isStatsOpen() ? List.of(screen.statsFlyoutRect()) : List.of();
        }
    }

    public static final class BatteryGuiHandler implements IGuiContainerHandler<BatteryScreen> {
        @Override
        public List<Rect2i> getGuiExtraAreas(final BatteryScreen screen) {
            return screen.isStatsOpen() ? List.of(screen.statsFlyoutRect()) : List.of();
        }
    }
}
