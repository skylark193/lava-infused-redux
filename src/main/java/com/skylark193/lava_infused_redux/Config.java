package com.skylark193.lava_infused_redux;

import net.neoforged.neoforge.common.ModConfigSpec;

// Central place for this mod's configuration. Add typed entries below, and remember to add
// translations for user-visible option names to the generated language file (datagen).
public class Config {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    // Retroactive generation toggles. All default to disabled. Retrogen only ever runs when
    // BOTH the master toggle and the matching per-type toggle are enabled (RetrogenHandler).
    public static final ModConfigSpec.BooleanValue RETROGEN_ENABLED = BUILDER
            .comment("Master toggle: allow retroactive generation of Lava-Infused ore in chunks that already exist.",
                    "Individual types are gated by their own toggle below. Each chunk is only ever generated once.",
                    "Existing chunks are (re)visited when they load after this is enabled.")
            .define("retroactiveGeneration", false);

    public static final ModConfigSpec.BooleanValue RETROGEN_STONE = BUILDER
            .comment("Allow retroactive generation of Lava-Infused Stone (replaces plain Stone only).")
            .define("retroactiveStoneGeneration", false);

    public static final ModConfigSpec.BooleanValue RETROGEN_DEEPSLATE = BUILDER
            .comment("Allow retroactive generation of Lava-Infused Deepslate (replaces plain Deepslate only).")
            .define("retroactiveDeepslateGeneration", false);

    public static final ModConfigSpec SPEC = BUILDER.build();
}
