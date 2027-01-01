package com.skylark193.lava_infused_redux;

import com.skylark193.lava_infused_redux.crusher.CrusherTier;
import com.skylark193.lava_infused_redux.furnace.LavaFurnaceTier;
import com.skylark193.lava_infused_redux.infuser.LavaInfuserTier;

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

    // Furnace speeds. Values are percentages of vanilla smelting speed (100 = vanilla),
    // allowed range 100-400. Read live every tick, so changes apply without a restart and
    // are reflected in the furnace GUI's info panel.
    public static final ModConfigSpec.IntValue BASE_FURNACE_SPEED = BUILDER
            .push("furnaces")
            .comment("Lava-Infused Furnace smelting speed as a percentage of vanilla (100-400).")
            .defineInRange("baseFurnaceSpeedPercent", LavaFurnaceTier.BASE.defaultSpeedPercent(), 100, 400);

    public static final ModConfigSpec.IntValue IRON_FURNACE_SPEED = BUILDER
            .comment("Iron Lava-Infused Furnace smelting speed as a percentage of vanilla (100-400).")
            .defineInRange("ironFurnaceSpeedPercent", LavaFurnaceTier.IRON.defaultSpeedPercent(), 100, 400);

    public static final ModConfigSpec.IntValue GOLD_FURNACE_SPEED = BUILDER
            .comment("Golden Lava-Infused Furnace smelting speed as a percentage of vanilla (100-400).")
            .defineInRange("goldFurnaceSpeedPercent", LavaFurnaceTier.GOLD.defaultSpeedPercent(), 100, 400);

    public static final ModConfigSpec.IntValue DIAMOND_FURNACE_SPEED = BUILDER
            .comment("Diamond Lava-Infused Furnace smelting speed as a percentage of vanilla (100-400).")
            .defineInRange("diamondFurnaceSpeedPercent", LavaFurnaceTier.DIAMOND.defaultSpeedPercent(), 100, 400);

    public static final ModConfigSpec.BooleanValue ADJUST_FURNACE_FUEL_TO_SPEED = BUILDER
            .comment("When true (default), each furnace tier burns fuel faster so that every tier",
                    "smelts the same total number of items per fuel item as a vanilla furnace.",
                    "When false, fuel burns at its normal rate and faster tiers smelt proportionally",
                    "more items per fuel.")
            .define("adjustFurnaceFuelToSpeed", true);

    // Crusher speeds. Percentages of the base crushing rate (100% = 200 ticks per raw ore
    // — the per-item pace of a vanilla furnace, so each crusher matches its same-tier
    // furnace), allowed range 100-400, read live like the furnace speeds and shown in the
    // crusher GUI.
    public static final ModConfigSpec.IntValue BASE_CRUSHER_SPEED = BUILDER
            .push("crushers")
            .comment("Lava-Infused Crusher crushing speed as a percentage of the base rate (100-400).")
            .defineInRange("baseCrusherSpeedPercent", CrusherTier.BASE.defaultSpeedPercent(), 100, 400);

    public static final ModConfigSpec.IntValue IRON_CRUSHER_SPEED = BUILDER
            .comment("Iron Lava-Infused Crusher crushing speed as a percentage of the base rate (100-400).")
            .defineInRange("ironCrusherSpeedPercent", CrusherTier.IRON.defaultSpeedPercent(), 100, 400);

    public static final ModConfigSpec.IntValue GOLD_CRUSHER_SPEED = BUILDER
            .comment("Golden Lava-Infused Crusher crushing speed as a percentage of the base rate (100-400).")
            .defineInRange("goldCrusherSpeedPercent", CrusherTier.GOLD.defaultSpeedPercent(), 100, 400);

    public static final ModConfigSpec.IntValue DIAMOND_CRUSHER_SPEED = BUILDER
            .comment("Diamond Lava-Infused Crusher crushing speed as a percentage of the base rate (100-400).")
            .defineInRange("diamondCrusherSpeedPercent", CrusherTier.DIAMOND.defaultSpeedPercent(), 100, 400);

    public static final ModConfigSpec.BooleanValue ADJUST_CRUSHER_FUEL_TO_SPEED = BUILDER
            .comment("When true (default), each crusher tier burns fuel faster so that every tier",
                    "crushes the same total number of items per fuel item.",
                    "When false, fuel burns at its normal rate and faster tiers crush proportionally",
                    "more items per fuel.")
            .define("adjustCrusherFuelToSpeed", true);

    // Infuser speeds. Percentages of the base infusing rate (100% = 800 ticks per item:
    // infusing is deliberately slow, and one Lava-Infused Coal finishes 2 items in the base
    // tier), allowed range 100-400, read live like the furnace/crusher speeds and shown in
    // the infuser GUI.
    public static final ModConfigSpec.IntValue BASE_INFUSER_SPEED = BUILDER
            .pop() // leave "crushers" and open the sibling "infusers" section
            .push("infusers")
            .comment("Lava-Infuser infusing speed as a percentage of the base rate (100-400).")
            .defineInRange("baseInfuserSpeedPercent", LavaInfuserTier.BASE.defaultSpeedPercent(), 100, 400);

    public static final ModConfigSpec.IntValue IRON_INFUSER_SPEED = BUILDER
            .comment("Iron Lava-Infuser infusing speed as a percentage of the base rate (100-400).")
            .defineInRange("ironInfuserSpeedPercent", LavaInfuserTier.IRON.defaultSpeedPercent(), 100, 400);

    public static final ModConfigSpec.IntValue GOLD_INFUSER_SPEED = BUILDER
            .comment("Golden Lava-Infuser infusing speed as a percentage of the base rate (100-400).")
            .defineInRange("goldInfuserSpeedPercent", LavaInfuserTier.GOLD.defaultSpeedPercent(), 100, 400);

    public static final ModConfigSpec.IntValue DIAMOND_INFUSER_SPEED = BUILDER
            .comment("Diamond Lava-Infuser infusing speed as a percentage of the base rate (100-400).")
            .defineInRange("diamondInfuserSpeedPercent", LavaInfuserTier.DIAMOND.defaultSpeedPercent(), 100, 400);

    public static final ModConfigSpec.BooleanValue ADJUST_INFUSER_FUEL_TO_SPEED = BUILDER
            .comment("When true (default), each infuser tier burns fuel faster so that every tier",
                    "infuses the same total number of items per fuel item (2 per Lava-Infused Coal).",
                    "When false, fuel burns at its normal rate and faster tiers infuse proportionally",
                    "more items per fuel.")
            .define("adjustInfuserFuelToSpeed", true);

    static {
        BUILDER.pop(); // closes the "infusers" section (crushers was closed above)
    }

    public static final ModConfigSpec SPEC = BUILDER.pop().build();

    /** The configured smelting speed percentage (100-400) for a furnace tier. */
    public static int furnaceSpeed(final LavaFurnaceTier tier) {
        return switch (tier) {
            case BASE -> BASE_FURNACE_SPEED.get();
            case IRON -> IRON_FURNACE_SPEED.get();
            case GOLD -> GOLD_FURNACE_SPEED.get();
            case DIAMOND -> DIAMOND_FURNACE_SPEED.get();
        };
    }

    /** The configured crushing speed percentage (100-400) for a crusher tier. */
    public static int crusherSpeed(final CrusherTier tier) {
        return switch (tier) {
            case BASE -> BASE_CRUSHER_SPEED.get();
            case IRON -> IRON_CRUSHER_SPEED.get();
            case GOLD -> GOLD_CRUSHER_SPEED.get();
            case DIAMOND -> DIAMOND_CRUSHER_SPEED.get();
        };
    }

    /** The configured infusing speed percentage (100-400) for an infuser tier. */
    public static int infuserSpeed(final LavaInfuserTier tier) {
        return switch (tier) {
            case BASE -> BASE_INFUSER_SPEED.get();
            case IRON -> IRON_INFUSER_SPEED.get();
            case GOLD -> GOLD_INFUSER_SPEED.get();
            case DIAMOND -> DIAMOND_INFUSER_SPEED.get();
        };
    }
}
