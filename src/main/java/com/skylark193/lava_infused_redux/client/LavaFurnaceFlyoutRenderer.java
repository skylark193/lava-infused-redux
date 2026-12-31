package com.skylark193.lava_infused_redux.client;

import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;

/**
 * Paints the furnace stats fly-out after everything else on screen, including JEI.
 *
 * JEI draws its panel on {@link ScreenEvent.Render.Foreground} at
 * {@link EventPriority#LOWEST} and its per-screen exclusion areas (registered by our JEI
 * plugin) only block its grid slots — the panel's opaque background would otherwise cover
 * anything a container screen draws. Subscriptions at the same priority fire in
 * registration order, so this listener must be registered after JEI's (see
 * {@link LavaFurnaceScreen#init()}, which subscribes when a furnace screen opens).
 */
public final class LavaFurnaceFlyoutRenderer {

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onRenderForeground(final ScreenEvent.Render.Foreground event) {
        if (event.getScreen() instanceof LavaFurnaceScreen screen && screen.isStatsOpen()) {
            screen.extractStatsFlyout(event.getGuiGraphics());
        }
    }
}
