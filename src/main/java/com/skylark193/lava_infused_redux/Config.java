package com.skylark193.lava_infused_redux;

import com.skylark193.lava_infused_redux.crusher.CrusherTier;
import com.skylark193.lava_infused_redux.fe.BatteryTier;
import com.skylark193.lava_infused_redux.fe.CableTier;
import com.skylark193.lava_infused_redux.fe.GeneratorTier;
import com.skylark193.lava_infused_redux.furnace.LavaFurnaceTier;
import com.skylark193.lava_infused_redux.infuser.LavaInfuserTier;
import com.skylark193.lava_infused_redux.machine.MachineBonus;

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

    // Lava-Infused Coal bonus kit, per machine family (MachineBonus holds the defaults):
    // how long the coal burns inside these machines, the extra speed percent while its
    // fuel cycle runs, and the percent chance a finished recipe also fills the bonus
    // output slot. Read live like every other number here.
    public static final ModConfigSpec.IntValue FURNACE_COAL_BONUS_BURN_TICKS = BUILDER
            .comment("Lava-Infused Coal burn time inside furnaces, in ticks (3200 = 16 items).",
                    "0 skips the extended burn and uses the fuel's normal burn time instead.")
            .defineInRange("furnaceCoalBonusBurnTicks", MachineBonus.DEFAULT_BONUS_BURN_TICKS, 0, 20000);

    public static final ModConfigSpec.IntValue FURNACE_COAL_BONUS_SPEED = BUILDER
            .comment("Extra furnace speed percent while the current fuel cycle burns",
                    "Lava-Infused Coal (25 = +25% on top of the tier speed).")
            .defineInRange("furnaceCoalBonusSpeedPercent", MachineBonus.DEFAULT_SPEED_BONUS_PERCENT, 0, 400);

    public static final ModConfigSpec.IntValue FURNACE_COAL_BONUS_OUTPUT_CHANCE = BUILDER
            .comment("Percent chance a finished furnace recipe also fills the bonus output",
                    "slot while Lava-Infused Coal is burning (0 = never double).")
            .defineInRange("furnaceCoalBonusOutputChancePercent",
                    (int) (MachineBonus.DEFAULT_DOUBLE_OUTPUT_CHANCE * 100), 0, 100);

    // Crusher speeds. Percentages of the base crushing rate (100% = 200 ticks per raw ore
    // — the per-item pace of a vanilla furnace, so each crusher matches its same-tier
    // furnace), allowed range 100-400, read live like the furnace speeds and shown in the
    // crusher GUI.
    public static final ModConfigSpec.IntValue BASE_CRUSHER_SPEED = BUILDER
            .pop() // leave "furnaces" and open the sibling "crushers" section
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

    public static final ModConfigSpec.IntValue CRUSHER_COAL_BONUS_BURN_TICKS = BUILDER
            .comment("Lava-Infused Coal burn time inside crushers, in ticks (3200 = 16 items).",
                    "0 skips the extended burn and uses the fuel's normal burn time instead.")
            .defineInRange("crusherCoalBonusBurnTicks", MachineBonus.DEFAULT_BONUS_BURN_TICKS, 0, 20000);

    public static final ModConfigSpec.IntValue CRUSHER_COAL_BONUS_SPEED = BUILDER
            .comment("Extra crusher speed percent while the current fuel cycle burns",
                    "Lava-Infused Coal (25 = +25% on top of the tier speed).")
            .defineInRange("crusherCoalBonusSpeedPercent", MachineBonus.DEFAULT_SPEED_BONUS_PERCENT, 0, 400);

    public static final ModConfigSpec.IntValue CRUSHER_COAL_BONUS_OUTPUT_CHANCE = BUILDER
            .comment("Percent chance a finished crusher recipe also fills the bonus output",
                    "slot while Lava-Infused Coal is burning (0 = never double).")
            .defineInRange("crusherCoalBonusOutputChancePercent",
                    (int) (MachineBonus.DEFAULT_DOUBLE_OUTPUT_CHANCE * 100), 0, 100);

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

    public static final ModConfigSpec.IntValue INFUSER_COAL_BONUS_BURN_TICKS = BUILDER
            .comment("Lava-Infused Coal burn time inside infusers, in ticks (3200 = 16 items).",
                    "0 skips the extended burn and uses the fuel's normal burn time instead.")
            .defineInRange("infuserCoalBonusBurnTicks", MachineBonus.DEFAULT_BONUS_BURN_TICKS, 0, 20000);

    public static final ModConfigSpec.IntValue INFUSER_COAL_BONUS_SPEED = BUILDER
            .comment("Extra infuser speed percent while the current fuel cycle burns",
                    "Lava-Infused Coal (25 = +25% on top of the tier speed).")
            .defineInRange("infuserCoalBonusSpeedPercent", MachineBonus.DEFAULT_SPEED_BONUS_PERCENT, 0, 400);

    public static final ModConfigSpec.IntValue INFUSER_COAL_BONUS_OUTPUT_CHANCE = BUILDER
            .comment("Percent chance a finished infusing recipe also fills the bonus output",
                    "slot while Lava-Infused Coal is burning (0 = never double).")
            .defineInRange("infuserCoalBonusOutputChancePercent",
                    (int) (MachineBonus.DEFAULT_DOUBLE_OUTPUT_CHANCE * 100), 0, 100);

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

    public static final ModConfigSpec SPEC = BUILDER.pop() // closes the "cables" section
            .build();

    // ------------------------------------------------------------------ chat commands

    /**
     * The command-addressable view of every option above: dotted spec path -> typed
     * value (+ integer bounds where the option was defined with defineInRange).
     * {@code ModCommands} drives {@code /lavaconfig} from this list. The
     * {@code config_command_roundtrip} gametest asserts it covers exactly the spec's
     * leaves, so a new option without a registry entry fails loudly.
     */
    public record CommandOption<T>(String path, ModConfigSpec.ConfigValue<T> value, Integer min, Integer max) {
    }

    private static CommandOption<Boolean> bool(final String path, final ModConfigSpec.BooleanValue value) {
        return new CommandOption<>(path, value, null, null);
    }

    private static CommandOption<Integer> integer(final String path, final ModConfigSpec.IntValue value,
                                                  final int min, final int max) {
        return new CommandOption<>(path, value, min, max);
    }

    public static final java.util.List<CommandOption<?>> COMMAND_OPTIONS = java.util.List.of(
            bool("retroactiveGeneration", RETROGEN_ENABLED),
            bool("retroactiveStoneGeneration", RETROGEN_STONE),
            bool("retroactiveDeepslateGeneration", RETROGEN_DEEPSLATE),

            integer("furnaces.baseFurnaceSpeedPercent", BASE_FURNACE_SPEED, 100, 400),
            integer("furnaces.ironFurnaceSpeedPercent", IRON_FURNACE_SPEED, 100, 400),
            integer("furnaces.goldFurnaceSpeedPercent", GOLD_FURNACE_SPEED, 100, 400),
            integer("furnaces.diamondFurnaceSpeedPercent", DIAMOND_FURNACE_SPEED, 100, 400),
            bool("furnaces.adjustFurnaceFuelToSpeed", ADJUST_FURNACE_FUEL_TO_SPEED),
            integer("furnaces.furnaceCoalBonusBurnTicks", FURNACE_COAL_BONUS_BURN_TICKS, 0, 20000),
            integer("furnaces.furnaceCoalBonusSpeedPercent", FURNACE_COAL_BONUS_SPEED, 0, 400),
            integer("furnaces.furnaceCoalBonusOutputChancePercent", FURNACE_COAL_BONUS_OUTPUT_CHANCE, 0, 100),

            integer("crushers.baseCrusherSpeedPercent", BASE_CRUSHER_SPEED, 100, 400),
            integer("crushers.ironCrusherSpeedPercent", IRON_CRUSHER_SPEED, 100, 400),
            integer("crushers.goldCrusherSpeedPercent", GOLD_CRUSHER_SPEED, 100, 400),
            integer("crushers.diamondCrusherSpeedPercent", DIAMOND_CRUSHER_SPEED, 100, 400),
            bool("crushers.adjustCrusherFuelToSpeed", ADJUST_CRUSHER_FUEL_TO_SPEED),
            integer("crushers.crusherCoalBonusBurnTicks", CRUSHER_COAL_BONUS_BURN_TICKS, 0, 20000),
            integer("crushers.crusherCoalBonusSpeedPercent", CRUSHER_COAL_BONUS_SPEED, 0, 400),
            integer("crushers.crusherCoalBonusOutputChancePercent", CRUSHER_COAL_BONUS_OUTPUT_CHANCE, 0, 100),

            integer("infusers.baseInfuserSpeedPercent", BASE_INFUSER_SPEED, 100, 400),
            integer("infusers.ironInfuserSpeedPercent", IRON_INFUSER_SPEED, 100, 400),
            integer("infusers.goldInfuserSpeedPercent", GOLD_INFUSER_SPEED, 100, 400),
            integer("infusers.diamondInfuserSpeedPercent", DIAMOND_INFUSER_SPEED, 100, 400),
            bool("infusers.adjustInfuserFuelToSpeed", ADJUST_INFUSER_FUEL_TO_SPEED),
            integer("infusers.infuserCoalBonusBurnTicks", INFUSER_COAL_BONUS_BURN_TICKS, 0, 20000),
            integer("infusers.infuserCoalBonusSpeedPercent", INFUSER_COAL_BONUS_SPEED, 0, 400),
            integer("infusers.infuserCoalBonusOutputChancePercent", INFUSER_COAL_BONUS_OUTPUT_CHANCE, 0, 100),

            integer("generators.baseGeneratorFePerTick", BASE_GENERATOR_GENERATION, 1, 100000),
            integer("generators.ironGeneratorFePerTick", IRON_GENERATOR_GENERATION, 1, 100000),
            integer("generators.goldGeneratorFePerTick", GOLD_GENERATOR_GENERATION, 1, 100000),
            integer("generators.diamondGeneratorFePerTick", DIAMOND_GENERATOR_GENERATION, 1, 100000),
            integer("generators.baseGeneratorTransferFePerTick", BASE_GENERATOR_TRANSFER, 1, 100000),
            integer("generators.ironGeneratorTransferFePerTick", IRON_GENERATOR_TRANSFER, 1, 100000),
            integer("generators.goldGeneratorTransferFePerTick", GOLD_GENERATOR_TRANSFER, 1, 100000),
            integer("generators.diamondGeneratorTransferFePerTick", DIAMOND_GENERATOR_TRANSFER, 1, 100000),
            integer("generators.baseGeneratorCoalBonusPercent", BASE_GENERATOR_COAL_BONUS, 0, 1000),
            integer("generators.ironGeneratorCoalBonusPercent", IRON_GENERATOR_COAL_BONUS, 0, 1000),
            integer("generators.goldGeneratorCoalBonusPercent", GOLD_GENERATOR_COAL_BONUS, 0, 1000),
            integer("generators.diamondGeneratorCoalBonusPercent", DIAMOND_GENERATOR_COAL_BONUS, 0, 1000),

            integer("batteries.baseBatteryCapacityFe", BASE_BATTERY_CAPACITY, 1000, 100000000),
            integer("batteries.ironBatteryCapacityFe", IRON_BATTERY_CAPACITY, 1000, 100000000),
            integer("batteries.goldBatteryCapacityFe", GOLD_BATTERY_CAPACITY, 1000, 100000000),
            integer("batteries.diamondBatteryCapacityFe", DIAMOND_BATTERY_CAPACITY, 1000, 100000000),
            integer("batteries.baseBatteryTransferFePerTick", BASE_BATTERY_TRANSFER, 1, 1000000),
            integer("batteries.ironBatteryTransferFePerTick", IRON_BATTERY_TRANSFER, 1, 1000000),
            integer("batteries.goldBatteryTransferFePerTick", GOLD_BATTERY_TRANSFER, 1, 1000000),
            integer("batteries.diamondBatteryTransferFePerTick", DIAMOND_BATTERY_TRANSFER, 1, 1000000),

            integer("cables.baseCableTransferFePerTick", BASE_CABLE_TRANSFER, 1, 1000000),
            integer("cables.ironCableTransferFePerTick", IRON_CABLE_TRANSFER, 1, 1000000),
            integer("cables.goldCableTransferFePerTick", GOLD_CABLE_TRANSFER, 1, 1000000),
            integer("cables.diamondCableTransferFePerTick", DIAMOND_CABLE_TRANSFER, 1, 1000000));

    /** The registry entry for a dotted option path, or {@code null} when unknown. */
    public static @org.jspecify.annotations.Nullable CommandOption<?> findOption(final String path) {
        for (final CommandOption<?> option : COMMAND_OPTIONS) {
            if (option.path().equals(path)) {
                return option;
            }
        }
        return null;
    }

    /** The configured smelting speed percentage (100-400) for a furnace tier. */
    public static int furnaceSpeed(final LavaFurnaceTier tier) {
        return switch (tier) {
            case BASE -> BASE_FURNACE_SPEED.get();
            case IRON -> IRON_FURNACE_SPEED.get();
            case GOLD -> GOLD_FURNACE_SPEED.get();
            case DIAMOND -> DIAMOND_FURNACE_SPEED.get();
        };
    }

    /** Configured Lava-Infused Coal burn time (ticks) inside furnaces (0 = normal burn). */
    public static int furnaceCoalBonusBurnTicks() {
        return FURNACE_COAL_BONUS_BURN_TICKS.get();
    }

    /** Configured extra speed percent while furnaces burn Lava-Infused Coal. */
    public static int furnaceCoalBonusSpeedPercent() {
        return FURNACE_COAL_BONUS_SPEED.get();
    }

    /** Configured furnace bonus-slot double-output chance, as a fraction 0..1. */
    public static double furnaceCoalBonusOutputChance() {
        return FURNACE_COAL_BONUS_OUTPUT_CHANCE.get() / 100.0;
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

    /** Configured Lava-Infused Coal burn time (ticks) inside crushers (0 = normal burn). */
    public static int crusherCoalBonusBurnTicks() {
        return CRUSHER_COAL_BONUS_BURN_TICKS.get();
    }

    /** Configured extra speed percent while crushers burn Lava-Infused Coal. */
    public static int crusherCoalBonusSpeedPercent() {
        return CRUSHER_COAL_BONUS_SPEED.get();
    }

    /** Configured crusher bonus-slot double-output chance, as a fraction 0..1. */
    public static double crusherCoalBonusOutputChance() {
        return CRUSHER_COAL_BONUS_OUTPUT_CHANCE.get() / 100.0;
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

    /** Configured Lava-Infused Coal burn time (ticks) inside infusers (0 = normal burn). */
    public static int infuserCoalBonusBurnTicks() {
        return INFUSER_COAL_BONUS_BURN_TICKS.get();
    }

    /** Configured extra speed percent while infusers burn Lava-Infused Coal. */
    public static int infuserCoalBonusSpeedPercent() {
        return INFUSER_COAL_BONUS_SPEED.get();
    }

    /** Configured infuser bonus-slot double-output chance, as a fraction 0..1. */
    public static double infuserCoalBonusOutputChance() {
        return INFUSER_COAL_BONUS_OUTPUT_CHANCE.get() / 100.0;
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
