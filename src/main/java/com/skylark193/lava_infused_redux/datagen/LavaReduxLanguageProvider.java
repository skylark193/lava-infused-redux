package com.skylark193.lava_infused_redux.datagen;

import com.skylark193.lava_infused_redux.LavaInfusedRedux;

import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.common.data.LanguageProvider;

/**
 * The mod's en_us language file: block names, the creative tab title, and config screen
 * labels (including the retroactive generation toggles).
 */
public final class LavaReduxLanguageProvider extends LanguageProvider {
    public LavaReduxLanguageProvider(final PackOutput output) {
        super(output, LavaInfusedRedux.MODID, "en_us");
    }

    @Override
    protected void addTranslations() {
        add("itemGroup.lava_infused_redux", "Lava Infused Redux");

        add(LavaInfusedRedux.LAVA_INFUSED_STONE.get(), "Lava-Infused Stone");
        add(LavaInfusedRedux.LAVA_INFUSED_COBBLESTONE.get(), "Lava-Infused Cobblestone");
        add(LavaInfusedRedux.LAVA_INFUSED_DEEPSLATE.get(), "Lava-Infused Deepslate");
        add(LavaInfusedRedux.LAVA_INFUSED_COBBLED_DEEPSLATE.get(), "Lava-Infused Cobbled Deepslate");

        // furnaces
        add("block.lava_infused_redux.lava_infused_furnace", "Lava-Infused Furnace");
        add("block.lava_infused_redux.lava_infused_furnace_iron", "Iron Lava-Infused Furnace");
        add("block.lava_infused_redux.lava_infused_furnace_gold", "Golden Lava-Infused Furnace");
        add("block.lava_infused_redux.lava_infused_furnace_diamond", "Diamond Lava-Infused Furnace");

        // furnace GUI stats fly-out
        add("lava_infused_redux.gui.furnace.info", "Toggle furnace stats");
        add("lava_infused_redux.gui.furnace.stats", "Furnace Stats");
        add("lava_infused_redux.gui.furnace.speed", "Smelting speed: %s%%");
        add("lava_infused_redux.gui.furnace.items_left", "Items left to smelt: %s");
        add("lava_infused_redux.gui.furnace.fuel_time", "Fuel remaining: %ss");
        add("lava_infused_redux.gui.furnace.cook_time", "Time per item: %ss");
        add("lava_infused_redux.gui.furnace.fuel_adjustment.on", "Fuel adjusted to speed (same items per fuel)");
        add("lava_infused_redux.gui.furnace.fuel_adjustment.off", "Fuel not adjusted (faster tiers gain output)");

        // Jade tooltip
        add("lava_infused_redux.jade.speed", "Smelting speed: %s%%");
        add("lava_infused_redux.jade.items_left", "Items left to smelt: %s");
        add("lava_infused_redux.jade.fuel_time", "Fuel remaining: %ss");

        // JEI categories and fuel tooltips
        add("lava_infused_redux.jei.category.fuels.base", "Lava-Infused Furnace Fuels");
        add("lava_infused_redux.jei.category.fuels.iron", "Iron Lava-Infused Furnace Fuels");
        add("lava_infused_redux.jei.category.fuels.gold", "Golden Lava-Infused Furnace Fuels");
        add("lava_infused_redux.jei.category.fuels.diamond", "Diamond Lava-Infused Furnace Fuels");
        add("lava_infused_redux.jei.fuel.base_time", "Vanilla burn time: %s ticks");
        add("lava_infused_redux.jei.fuel.adjusted_time", "Burn time in this furnace: %s ticks");
        add("lava_infused_redux.jei.fuel.items_per_fuel", "Items smelted per fuel: %s");

        add("lava_infused_redux.configuration.title", "Lava Infused Redux Configs");
        add("lava_infused_redux.configuration.section.lava_infused_redux.common.toml", "Lava Infused Redux Configs");
        add("lava_infused_redux.configuration.section.lava_infused_redux.common.toml.title", "Lava Infused Redux Configs");
        add("lava_infused_redux.configuration.retroactiveGeneration", "Retroactive Generation");
        add("lava_infused_redux.configuration.retroactiveStoneGeneration", "Retroactive Stone Generation");
        add("lava_infused_redux.configuration.retroactiveDeepslateGeneration", "Retroactive Deepslate Generation");
        add("lava_infused_redux.configuration.furnaces", "Furnaces");
        add("lava_infused_redux.configuration.baseFurnaceSpeedPercent", "Base Furnace Speed (%)");
        add("lava_infused_redux.configuration.ironFurnaceSpeedPercent", "Iron Furnace Speed (%)");
        add("lava_infused_redux.configuration.goldFurnaceSpeedPercent", "Golden Furnace Speed (%)");
        add("lava_infused_redux.configuration.diamondFurnaceSpeedPercent", "Diamond Furnace Speed (%)");
        add("lava_infused_redux.configuration.adjustFurnaceFuelToSpeed", "Adjust Furnace Fuel to Speed");
    }
}
