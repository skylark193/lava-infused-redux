package com.skylark193.lava_infused_redux;

import net.neoforged.neoforge.common.ModConfigSpec;

// Central place for this mod's configuration. Add typed entries below, and remember to add
// translations for user-visible option names to assets/lava_infused_redux/lang/en_us.json.
public class Config {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    // Example:
    // public static final ModConfigSpec.BooleanValue EXAMPLE_OPTION = BUILDER
    //         .comment("An example config option")
    //         .define("exampleOption", true);

    public static final ModConfigSpec SPEC = BUILDER.build();
}
