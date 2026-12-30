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

        add("lava_infused_redux.configuration.title", "Lava Infused Redux Configs");
        add("lava_infused_redux.configuration.section.lava_infused_redux.common.toml", "Lava Infused Redux Configs");
        add("lava_infused_redux.configuration.section.lava_infused_redux.common.toml.title", "Lava Infused Redux Configs");
        add("lava_infused_redux.configuration.retroactiveGeneration", "Retroactive Generation");
        add("lava_infused_redux.configuration.retroactiveStoneGeneration", "Retroactive Stone Generation");
        add("lava_infused_redux.configuration.retroactiveDeepslateGeneration", "Retroactive Deepslate Generation");
    }
}
