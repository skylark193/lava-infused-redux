package com.skylark193.lava_infused_redux;

import com.skylark193.lava_infused_redux.crusher.CrusherTier;
import com.skylark193.lava_infused_redux.fe.BatteryTier;
import com.skylark193.lava_infused_redux.fe.CableTier;
import com.skylark193.lava_infused_redux.fe.GeneratorTier;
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

    // Forge Energy blocks. Generators: FE/t produced while burning fuel (fuel burn time
    // itself is unchanged, so higher tiers convert the same fuel faster), the FE/t the
    // machine can push/accept, and the Lava-Infused Coal bonus percent (output + burn-time
    // extension share it). Read live like every other number here.
    public static final ModConfigSpec.IntValue BASE_GENERATOR_GENERATION = BUILDER
            .pop() // leave "infusers" and open the sibling "generators" section
            .push("generators")
            .comment("Lava-Infused Generator FE produced per tick while burning fuel.")
            .defineInRange("baseGeneratorFePerTick", GeneratorTier.BASE.defaultGenerationFePerTick(), 1, 100000);

    public static final ModConfigSpec.IntValue IRON_GENERATOR_GENERATION = BUILDER
            .comment("Iron Lava-Infused Generator FE produced per tick while burning fuel.")
            .defineInRange("ironGeneratorFePerTick", GeneratorTier.IRON.defaultGenerationFePerTick(), 1, 100000);

    public static final ModConfigSpec.IntValue GOLD_GENERATOR_GENERATION = BUILDER
            .comment("Golden Lava-Infused Generator FE produced per tick while burning fuel.")
            .defineInRange("goldGeneratorFePerTick", GeneratorTier.GOLD.defaultGenerationFePerTick(), 1, 100000);

    public static final ModConfigSpec.IntValue DIAMOND_GENERATOR_GENERATION = BUILDER
            .comment("Diamond Lava-Infused Generator FE produced per tick while burning fuel.")
            .defineInRange("diamondGeneratorFePerTick", GeneratorTier.DIAMOND.defaultGenerationFePerTick(), 1, 100000);

    public static final ModConfigSpec.IntValue BASE_GENERATOR_TRANSFER = BUILDER
            .comment("Lava-Infused Generator FE/t it can push out across all faces (generators never accept energy).")
            .defineInRange("baseGeneratorTransferFePerTick", GeneratorTier.BASE.defaultTransferFePerTick(), 1, 100000);

    public static final ModConfigSpec.IntValue IRON_GENERATOR_TRANSFER = BUILDER
            .comment("Iron Lava-Infused Generator FE/t it can push out across all faces (generators never accept energy).")
            .defineInRange("ironGeneratorTransferFePerTick", GeneratorTier.IRON.defaultTransferFePerTick(), 1, 100000);

    public static final ModConfigSpec.IntValue GOLD_GENERATOR_TRANSFER = BUILDER
            .comment("Golden Lava-Infused Generator FE/t it can push out across all faces (generators never accept energy).")
            .defineInRange("goldGeneratorTransferFePerTick", GeneratorTier.GOLD.defaultTransferFePerTick(), 1, 100000);

    public static final ModConfigSpec.IntValue DIAMOND_GENERATOR_TRANSFER = BUILDER
            .comment("Diamond Lava-Infused Generator FE/t it can push out across all faces (generators never accept energy).")
            .defineInRange("diamondGeneratorTransferFePerTick", GeneratorTier.DIAMOND.defaultTransferFePerTick(), 1, 100000);

    public static final ModConfigSpec.IntValue BASE_GENERATOR_COAL_BONUS = BUILDER
            .comment("Lava-Infused Coal bonus for this generator tier: multiplies FE output by",
                    "(100 + this)% and extends the coal's burn time by the same amount.")
            .defineInRange("baseGeneratorCoalBonusPercent", 50, 0, 1000);

    public static final ModConfigSpec.IntValue IRON_GENERATOR_COAL_BONUS = BUILDER
            .comment("Lava-Infused Coal bonus for the Iron generator tier (output and burn %).")
            .defineInRange("ironGeneratorCoalBonusPercent", 50, 0, 1000);

    public static final ModConfigSpec.IntValue GOLD_GENERATOR_COAL_BONUS = BUILDER
            .comment("Lava-Infused Coal bonus for the Golden generator tier (output and burn %).")
            .defineInRange("goldGeneratorCoalBonusPercent", 50, 0, 1000);

    public static final ModConfigSpec.IntValue DIAMOND_GENERATOR_COAL_BONUS = BUILDER
            .comment("Lava-Infused Coal bonus for the Diamond generator tier (output and burn %).")
            .defineInRange("diamondGeneratorCoalBonusPercent", 50, 0, 1000);

    // Batteries: stored FE ceiling and the FE/t they accept/push. Capacity changes shrink
    // (never destroy) the stored amount on the fly; the bolt fill re-syncs automatically.
    public static final ModConfigSpec.IntValue BASE_BATTERY_CAPACITY = BUILDER
            .pop() // leave "generators" and open the sibling "batteries" section
            .push("batteries")
            .comment("Lava-Infused Battery FE buffer capacity.")
            .defineInRange("baseBatteryCapacityFe", BatteryTier.BASE.defaultCapacityFe(), 1000, 100000000);

    public static final ModConfigSpec.IntValue IRON_BATTERY_CAPACITY = BUILDER
            .comment("Iron Lava-Infused Battery FE buffer capacity.")
            .defineInRange("ironBatteryCapacityFe", BatteryTier.IRON.defaultCapacityFe(), 1000, 100000000);

    public static final ModConfigSpec.IntValue GOLD_BATTERY_CAPACITY = BUILDER
            .comment("Golden Lava-Infused Battery FE buffer capacity.")
            .defineInRange("goldBatteryCapacityFe", BatteryTier.GOLD.defaultCapacityFe(), 1000, 100000000);

    public static final ModConfigSpec.IntValue DIAMOND_BATTERY_CAPACITY = BUILDER
            .comment("Diamond Lava-Infused Battery FE buffer capacity.")
            .defineInRange("diamondBatteryCapacityFe", BatteryTier.DIAMOND.defaultCapacityFe(), 1000, 100000000);

    public static final ModConfigSpec.IntValue BASE_BATTERY_TRANSFER = BUILDER
            .comment("Lava-Infused Battery FE/t accepted into and pushed out of the buffer.")
            .defineInRange("baseBatteryTransferFePerTick", BatteryTier.BASE.defaultTransferFePerTick(), 1, 1000000);

    public static final ModConfigSpec.IntValue IRON_BATTERY_TRANSFER = BUILDER
            .comment("Iron Lava-Infused Battery FE/t accepted into and pushed out of the buffer.")
            .defineInRange("ironBatteryTransferFePerTick", BatteryTier.IRON.defaultTransferFePerTick(), 1, 1000000);

    public static final ModConfigSpec.IntValue GOLD_BATTERY_TRANSFER = BUILDER
            .comment("Golden Lava-Infused Battery FE/t accepted into and pushed out of the buffer.")
            .defineInRange("goldBatteryTransferFePerTick", BatteryTier.GOLD.defaultTransferFePerTick(), 1, 1000000);

    public static final ModConfigSpec.IntValue DIAMOND_BATTERY_TRANSFER = BUILDER
            .comment("Diamond Lava-Infused Battery FE/t accepted into and pushed out of the buffer.")
            .defineInRange("diamondBatteryTransferFePerTick", BatteryTier.DIAMOND.defaultTransferFePerTick(), 1, 1000000);

    // Cables: FE/t carried past per insert. The transfer mode (First Found / Round-Robin
    // / Random Fill) is set in-world per cable with a wrench right-click, not in config.
    public static final ModConfigSpec.IntValue BASE_CABLE_TRANSFER = BUILDER
            .pop() // leave "batteries" and open the sibling "cables" section
            .push("cables")
            .comment("Lava-Infused Energy Cable FE/t carried past in one insert.")
            .defineInRange("baseCableTransferFePerTick", CableTier.BASE.defaultTransferFePerTick(), 1, 1000000);

    public static final ModConfigSpec.IntValue IRON_CABLE_TRANSFER = BUILDER
            .comment("Iron Lava-Infused Energy Cable FE/t carried past in one insert.")
            .defineInRange("ironCableTransferFePerTick", CableTier.IRON.defaultTransferFePerTick(), 1, 1000000);

    public static final ModConfigSpec.IntValue GOLD_CABLE_TRANSFER = BUILDER
            .comment("Golden Lava-Infused Energy Cable FE/t carried past in one insert.")
            .defineInRange("goldCableTransferFePerTick", CableTier.GOLD.defaultTransferFePerTick(), 1, 1000000);

    public static final ModConfigSpec.IntValue DIAMOND_CABLE_TRANSFER = BUILDER
            .comment("Diamond Lava-Infused Energy Cable FE/t carried past in one insert.")
            .defineInRange("diamondCableTransferFePerTick", CableTier.DIAMOND.defaultTransferFePerTick(), 1, 1000000);

    static {
        BUILDER.pop(); // closes the "cables" section (generators/batteries closed above)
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

    /** Configured FE/t produced while burning fuel by a generator tier. */
    public static int generatorGeneration(final GeneratorTier tier) {
        return switch (tier) {
            case BASE -> BASE_GENERATOR_GENERATION.get();
            case IRON -> IRON_GENERATOR_GENERATION.get();
            case GOLD -> GOLD_GENERATOR_GENERATION.get();
            case DIAMOND -> DIAMOND_GENERATOR_GENERATION.get();
        };
    }

    /** Configured FE/t a generator tier can move across its faces. */
    public static int generatorTransfer(final GeneratorTier tier) {
        return switch (tier) {
            case BASE -> BASE_GENERATOR_TRANSFER.get();
            case IRON -> IRON_GENERATOR_TRANSFER.get();
            case GOLD -> GOLD_GENERATOR_TRANSFER.get();
            case DIAMOND -> DIAMOND_GENERATOR_TRANSFER.get();
        };
    }

    /** Configured Lava-Infused Coal bonus percent (output and burn time) for a generator tier. */
    public static int generatorCoalBonus(final GeneratorTier tier) {
        return switch (tier) {
            case BASE -> BASE_GENERATOR_COAL_BONUS.get();
            case IRON -> IRON_GENERATOR_COAL_BONUS.get();
            case GOLD -> GOLD_GENERATOR_COAL_BONUS.get();
            case DIAMOND -> DIAMOND_GENERATOR_COAL_BONUS.get();
        };
    }

    /** Configured FE buffer capacity of a battery tier. */
    public static int batteryCapacity(final BatteryTier tier) {
        return switch (tier) {
            case BASE -> BASE_BATTERY_CAPACITY.get();
            case IRON -> IRON_BATTERY_CAPACITY.get();
            case GOLD -> GOLD_BATTERY_CAPACITY.get();
            case DIAMOND -> DIAMOND_BATTERY_CAPACITY.get();
        };
    }

    /** Configured FE/t a battery tier accepts and pushes. */
    public static int batteryTransfer(final BatteryTier tier) {
        return switch (tier) {
            case BASE -> BASE_BATTERY_TRANSFER.get();
            case IRON -> IRON_BATTERY_TRANSFER.get();
            case GOLD -> GOLD_BATTERY_TRANSFER.get();
            case DIAMOND -> DIAMOND_BATTERY_TRANSFER.get();
        };
    }

    /** Configured FE/t a cable tier carries past in one insert. */
    public static int cableTransfer(final CableTier tier) {
        return switch (tier) {
            case BASE -> BASE_CABLE_TRANSFER.get();
            case IRON -> IRON_CABLE_TRANSFER.get();
            case GOLD -> GOLD_CABLE_TRANSFER.get();
            case DIAMOND -> DIAMOND_CABLE_TRANSFER.get();
        };
    }
}
