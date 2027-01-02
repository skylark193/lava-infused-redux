package com.skylark193.lava_infused_redux;

import com.skylark193.lava_infused_redux.client.BatteryScreen;
import com.skylark193.lava_infused_redux.client.CrusherScreen;
import com.skylark193.lava_infused_redux.client.GeneratorScreen;
import com.skylark193.lava_infused_redux.client.IsDrillMining;
import com.skylark193.lava_infused_redux.client.LavaFurnaceScreen;
import com.skylark193.lava_infused_redux.client.LavaInfuserScreen;
import com.skylark193.lava_infused_redux.crusher.CrusherTier;
import com.skylark193.lava_infused_redux.fe.BatteryTier;
import com.skylark193.lava_infused_redux.fe.GeneratorTier;
import com.skylark193.lava_infused_redux.furnace.LavaFurnaceTier;
import com.skylark193.lava_infused_redux.infuser.LavaInfuserTier;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.RegisterConditionalItemModelPropertyEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

// This class will not load on dedicated servers. Accessing client side code from here is safe.
@Mod(value = LavaInfusedRedux.MODID, dist = Dist.CLIENT)
public class LavaInfusedReduxClient {
    public LavaInfusedReduxClient(ModContainer container, IEventBus modEventBus) {
        // Allows NeoForge to create a config screen for this mod's configs.
        // The config screen is accessed by going to the Mods screen > clicking on your mod > clicking on config.
        // Do not forget to add translations for your config options to the en_us.json file.
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);

        // Bind the furnace, crusher, infuser and FE machine screens to each tier's menu type.
        modEventBus.addListener((RegisterMenuScreensEvent event) -> {
            for (final LavaFurnaceTier tier : LavaFurnaceTier.values()) {
                event.register(LavaInfusedRedux.menuTypeFor(tier), LavaFurnaceScreen::new);
            }
            for (final CrusherTier tier : CrusherTier.values()) {
                event.register(LavaInfusedRedux.crusherMenuTypeFor(tier), CrusherScreen::new);
            }
            for (final LavaInfuserTier tier : LavaInfuserTier.values()) {
                event.register(LavaInfusedRedux.infuserMenuTypeFor(tier), LavaInfuserScreen::new);
            }
            for (final GeneratorTier tier : GeneratorTier.values()) {
                event.register(LavaInfusedRedux.generatorMenuTypeFor(tier), GeneratorScreen::new);
            }
            for (final BatteryTier tier : BatteryTier.values()) {
                event.register(LavaInfusedRedux.batteryMenuTypeFor(tier), BatteryScreen::new);
            }
        });

        // The "mining" condition of the drill's spin-while-mining item model (the name
        // items/lava_infused_drill.json's condition wrapper refers to) — see IsDrillMining
        modEventBus.addListener((RegisterConditionalItemModelPropertyEvent event) ->
                event.register(LavaInfusedRedux.id("mining"), IsDrillMining.MAP_CODEC));
    }
}
