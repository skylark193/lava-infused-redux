package com.skylark193.lava_infused_redux.client;

import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;

/**
 * Paints the machine stats fly-outs (and the FE screens' face configuration fly-outs)
 * after everything else on screen, including JEI, for the furnace screens
 * ({@link LavaFurnaceScreen}), the crusher screens ({@link CrusherScreen}), the infuser
 * screens ({@link LavaInfuserScreen}) and the FE screens ({@link GeneratorScreen},
 * {@link BatteryScreen}).
 *
 * JEI draws its panel on {@link ScreenEvent.Render.Foreground} at
 * {@link EventPriority#LOWEST} and its per-screen exclusion areas (registered by our JEI
 * plugin) only block its grid slots — the panel's opaque background would otherwise cover
 * anything a container screen draws. Subscriptions at the same priority fire in
 * registration order, so this listener must be registered after JEI's (each screen
 * subscribes one instance when it opens, well after JEI's mod-construction registration).
 */
public final class LavaReduxFlyoutRenderer {

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onRenderForeground(final ScreenEvent.Render.Foreground event) {
        if (event.getScreen() instanceof LavaFurnaceScreen screen && screen.isStatsOpen()) {
            screen.extractStatsFlyout(event.getGuiGraphics());
        } else if (event.getScreen() instanceof CrusherScreen screen && screen.isStatsOpen()) {
            screen.extractStatsFlyout(event.getGuiGraphics());
        } else if (event.getScreen() instanceof LavaInfuserScreen screen && screen.isStatsOpen()) {
            screen.extractStatsFlyout(event.getGuiGraphics());
        } else if (event.getScreen() instanceof GeneratorScreen screen) {
            if (screen.isFacesOpen()) {
                screen.extractFacesFlyout(event.getGuiGraphics());
            } else if (screen.isStatsOpen()) {
                screen.extractStatsFlyout(event.getGuiGraphics());
            }
        } else if (event.getScreen() instanceof BatteryScreen screen) {
            if (screen.isFacesOpen()) {
                screen.extractFacesFlyout(event.getGuiGraphics());
            } else if (screen.isStatsOpen()) {
                screen.extractStatsFlyout(event.getGuiGraphics());
            }
        }
    }
}
