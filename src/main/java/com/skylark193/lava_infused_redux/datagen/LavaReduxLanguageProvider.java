package com.skylark193.lava_infused_redux.datagen;

import com.skylark193.lava_infused_redux.LavaInfusedRedux;
import com.skylark193.lava_infused_redux.compat.jei.JeiDescriptions;
import com.skylark193.lava_infused_redux.crusher.CrusherTier;
import com.skylark193.lava_infused_redux.dust.DustItems;
import com.skylark193.lava_infused_redux.material.LavaInfusedMaterial;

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

        // smooth stone
        add(LavaInfusedRedux.LAVA_INFUSED_SMOOTH_STONE.get(), "Lava-Infused Smooth Stone");

        // crushers
        add("block.lava_infused_redux.lava_crusher", "Lava-Infused Crusher");
        add("block.lava_infused_redux.lava_crusher_iron", "Iron Lava-Infused Crusher");
        add("block.lava_infused_redux.lava_crusher_gold", "Golden Lava-Infused Crusher");
        add("block.lava_infused_redux.lava_crusher_diamond", "Diamond Lava-Infused Crusher");

        // infusers
        add("block.lava_infused_redux.lava_infuser", "Lava-Infuser");
        add("block.lava_infused_redux.lava_infuser_iron", "Iron Lava-Infuser");
        add("block.lava_infused_redux.lava_infuser_gold", "Golden Lava-Infuser");
        add("block.lava_infused_redux.lava_infuser_diamond", "Diamond Lava-Infuser");

        // Forge Energy machinery: generators, batteries, energy cables
        for (final com.skylark193.lava_infused_redux.fe.GeneratorTier tier
                : com.skylark193.lava_infused_redux.fe.GeneratorTier.values()) {
            add("block.lava_infused_redux." + tier.blockName(),
                    tier.name().toLowerCase(java.util.Locale.ROOT).equals("base")
                            ? "Lava-Infused Generator"
                            : tierAdjective(tier.name()) + " Lava-Infused Generator");
        }
        for (final com.skylark193.lava_infused_redux.fe.BatteryTier tier
                : com.skylark193.lava_infused_redux.fe.BatteryTier.values()) {
            add("block.lava_infused_redux." + tier.blockName(),
                    tier.name().toLowerCase(java.util.Locale.ROOT).equals("base")
                            ? "Lava-Infused Battery"
                            : tierAdjective(tier.name()) + " Lava-Infused Battery");
        }
        for (final com.skylark193.lava_infused_redux.fe.CableTier tier
                : com.skylark193.lava_infused_redux.fe.CableTier.values()) {
            add("block.lava_infused_redux." + tier.blockName(),
                    tier.name().toLowerCase(java.util.Locale.ROOT).equals("base")
                            ? "Lava-Infused Energy Cable"
                            : tierAdjective(tier.name()) + " Lava-Infused Energy Cable");
        }

        // Lava-Infused materials: names mirror the vanilla counterparts' display names
        // ("Lapis Lazuli Ore" but "Block of Lapis", "Iron Ingot") with the Lava-Infused
        // prefix added
        for (final LavaInfusedMaterial material : LavaInfusedMaterial.values()) {
            add(LavaInfusedRedux.oreBlockFor(material).get(), "Lava-Infused " + material.displayName() + " Ore");
            add(LavaInfusedRedux.itemFor(material).get(), "Lava-Infused " + material.itemName());
            add(LavaInfusedRedux.storageBlockFor(material).get(),
                    "Lava-Infused Block of " + (material == LavaInfusedMaterial.LAPIS
                            ? "Lapis" : material.displayName()));
            if (material.rawId() != null) {
                // "Raw Lava-Infused Iron" — vanilla's "Raw Iron" wording, our prefix
                add(LavaInfusedRedux.rawItemFor(material).get(),
                        "Raw Lava-Infused " + material.displayName());
                add(LavaInfusedRedux.lavaDustItem(material),
                        "Lava-Infused " + material.displayName() + " Dust");
            }
        }

        // Lava-Infused tools: "Lava-Infused <Tier> <Tool>" ("Golden" reads like vanilla's
        // "Golden Sword")
        for (final com.skylark193.lava_infused_redux.material.LavaInfusedToolTier tier
                : com.skylark193.lava_infused_redux.material.LavaInfusedToolTier.values()) {
            for (final com.skylark193.lava_infused_redux.material.ToolKind kind
                    : com.skylark193.lava_infused_redux.material.ToolKind.values()) {
                add(LavaInfusedRedux.toolItemFor(tier, kind).get(),
                        "Lava-Infused " + tier.displayName() + " " + kind.displayName());
            }
        }

        // the FE service wrench
        add(LavaInfusedRedux.LAVA_WRENCH.get(), "Lava-Infused Wrench");

        // the FE-powered drill (test content: no crafting recipe yet) and its tooltip
        add(LavaInfusedRedux.LAVA_DRILL.get(), "Lava-Infused Drill");
        add("lava_infused_redux.item.drill.charge", "Charge: %s / %s FE");
        add("lava_infused_redux.item.drill.cost", "Energy: %s FE per block");
        add("lava_infused_redux.item.drill.low", "Recharge in a battery — not enough FE to mine.");

        // dust items registered for auto-detected raw ores — including legacy dusts kept
        // alive for old saves (reused cross-mod dusts carry their own translations);
        // "<Material> Dust" from the detected material name. The ingot materials' lava
        // dusts got their "Lava-Infused <Material> Dust" names in the loop above.
        DustItems.ourDustIds().forEach((material, dustId) -> {
            if (material.startsWith("lava_infused_")) {
                return;
            }
            add("item." + dustId.getNamespace() + "." + dustId.getPath(), titleCase(material) + " Dust");
        });

        // GUI container titles: tiers show in the window title ("Iron Crusher"), while
        // the block/item names above keep the "Lava-Infused" prefix
        add("lava_infused_redux.container.furnace", "Furnace");
        add("lava_infused_redux.container.furnace_iron", "Iron Furnace");
        add("lava_infused_redux.container.furnace_gold", "Golden Furnace");
        add("lava_infused_redux.container.furnace_diamond", "Diamond Furnace");
        add("lava_infused_redux.container.crusher", "Crusher");
        add("lava_infused_redux.container.crusher_iron", "Iron Crusher");
        add("lava_infused_redux.container.crusher_gold", "Golden Crusher");
        add("lava_infused_redux.container.crusher_diamond", "Diamond Crusher");
        add("lava_infused_redux.container.infuser", "Infuser");
        add("lava_infused_redux.container.infuser_iron", "Iron Infuser");
        add("lava_infused_redux.container.infuser_gold", "Golden Infuser");
        add("lava_infused_redux.container.infuser_diamond", "Diamond Infuser");
        add("lava_infused_redux.container.generator", "Generator");
        add("lava_infused_redux.container.generator_iron", "Iron Generator");
        add("lava_infused_redux.container.generator_gold", "Golden Generator");
        add("lava_infused_redux.container.generator_diamond", "Diamond Generator");
        add("lava_infused_redux.container.battery", "Battery");
        add("lava_infused_redux.container.battery_iron", "Iron Battery");
        add("lava_infused_redux.container.battery_gold", "Golden Battery");
        add("lava_infused_redux.container.battery_diamond", "Diamond Battery");

        // crusher GUI stats fly-out
        add("lava_infused_redux.gui.crusher.info", "Toggle crusher stats");
        add("lava_infused_redux.gui.crusher.stats", "Crusher Stats");
        add("lava_infused_redux.gui.crusher.speed", "Speed: %s%%");
        add("lava_infused_redux.gui.crusher.items_left", "Items left: %s");
        add("lava_infused_redux.gui.crusher.fuel_time", "Fuel left: %ss");
        add("lava_infused_redux.gui.crusher.crush_time", "Time/item: %ss");
        add("lava_infused_redux.gui.crusher.fuel_adjustment.on", "Fuel: balanced");
        add("lava_infused_redux.gui.crusher.fuel_adjustment.off", "Fuel: speed bonus");

        // shared bonus-fuel line shown in both machine fly-outs and Jade tooltips
        add("lava_infused_redux.gui.fuel_bonus", "Lava Coal: +%s%% speed, bonus output");
        add("lava_infused_redux.jade.fuel_bonus", "Burning Lava-Infused Coal (+25%, bonus output)");

        // furnace GUI stats fly-out
        add("lava_infused_redux.gui.furnace.info", "Toggle furnace stats");
        add("lava_infused_redux.gui.furnace.stats", "Furnace Stats");
        add("lava_infused_redux.gui.furnace.speed", "Speed: %s%%");
        add("lava_infused_redux.gui.furnace.items_left", "Items left: %s");
        add("lava_infused_redux.gui.furnace.fuel_time", "Fuel left: %ss");
        add("lava_infused_redux.gui.furnace.cook_time", "Time/item: %ss");
        add("lava_infused_redux.gui.furnace.fuel_adjustment.on", "Fuel: balanced");
        add("lava_infused_redux.gui.furnace.fuel_adjustment.off", "Fuel: speed bonus");

        // infuser GUI stats fly-out
        add("lava_infused_redux.gui.infuser.info", "Toggle infuser stats");
        add("lava_infused_redux.gui.infuser.stats", "Infuser Stats");
        add("lava_infused_redux.gui.infuser.speed", "Speed: %s%%");
        add("lava_infused_redux.gui.infuser.items_left", "Items left: %s");
        add("lava_infused_redux.gui.infuser.fuel_time", "Fuel left: %ss");
        add("lava_infused_redux.gui.infuser.cook_time", "Time/item: %ss");
        add("lava_infused_redux.gui.infuser.fuel_adjustment.on", "Fuel: balanced");
        add("lava_infused_redux.gui.infuser.fuel_adjustment.off", "Fuel: speed bonus");

        // FE machine GUIs: info buttons, fly-outs and the face buttons
        add("lava_infused_redux.gui.generator.info", "Toggle generator stats");
        add("lava_infused_redux.gui.generator.stats", "Generator Stats");
        add("lava_infused_redux.gui.battery.info", "Toggle battery stats");
        add("lava_infused_redux.gui.battery.stats", "Battery Stats");
        add("lava_infused_redux.gui.fe.charging", "Charging item: %s FE/t");
        add("lava_infused_redux.gui.fe.charge_hint",
                "Items in the slot charge from the buffer at up to the transfer rate.");
        add("lava_infused_redux.gui.fe.faces", "Toggle side configuration");
        add("lava_infused_redux.gui.fe.faces_title", "Side Configuration");
        add("lava_infused_redux.gui.fe.faces_hint", "Click a side to change its mode.");
        add("lava_infused_redux.gui.fe.faces_none", "Nothing connected");
        add("lava_infused_redux.gui.fe.fuel_left", "%ss");
        add("lava_infused_redux.gui.fe.sides", "Sides: %s in, %s out, %s in/out, %s off");
        add("lava_infused_redux.gui.fe.coal_bonus", "Lava Coal: +%s%% output and burn");

        // Jade tooltips
        add("lava_infused_redux.jade.speed", "Smelting speed: %s%%");
        add("lava_infused_redux.jade.items_left", "Items left to smelt: %s");
        add("lava_infused_redux.jade.fuel_time", "Fuel remaining: %ss");
        add("lava_infused_redux.jade.crusher.speed", "Crushing speed: %s%%");
        add("lava_infused_redux.jade.crusher.items_left", "Items left to crush: %s");
        add("lava_infused_redux.jade.crusher.fuel_time", "Fuel remaining: %ss");
        add("lava_infused_redux.jade.infuser.speed", "Infusing speed: %s%%");
        add("lava_infused_redux.jade.infuser.items_left", "Items left to infuse: %s");
        add("lava_infused_redux.jade.infuser.fuel_time", "Fuel remaining: %ss");

        // Jade: Forge Energy machinery
        add("lava_infused_redux.jade.fe.stored", "Energy: %s / %s FE");
        add("lava_infused_redux.jade.fe.generator.rate", "Generation: %s FE/t");
        add("lava_infused_redux.jade.fe.generator.burning", "Fuel remaining: %ss");
        add("lava_infused_redux.jade.fe.transfer", "Transfer: %s FE/t");
        add("lava_infused_redux.jade.fe.face_mode", "Looking at %s face: %s");
        add("lava_infused_redux.jade.fe.cable.network", "Network buffer: %s / %s FE");
        add("lava_infused_redux.jade.fe.battery.sides", "Sides: %s in, %s out, %s in/out, %s off");
        add("lava_infused_redux.jade.fe.cable.mode", "Transfer mode: %s");

        // In-world feedback for the wrench mode cycling
        add("lava_infused_redux.fe.io.input", "In");
        add("lava_infused_redux.fe.io.output", "Out");
        add("lava_infused_redux.fe.io.off", "Off");
        add("lava_infused_redux.fe.io.in_out", "In/Out");
        add("lava_infused_redux.fe.io_set", "Face energy mode: %s");
        add("lava_infused_redux.fe.face.down", "Down");
        add("lava_infused_redux.fe.face.up", "Up");
        add("lava_infused_redux.fe.face.north", "North");
        add("lava_infused_redux.fe.face.south", "South");
        add("lava_infused_redux.fe.face.west", "West");
        add("lava_infused_redux.fe.face.east", "East");
        add("lava_infused_redux.fe.cable_mode.first_found", "First Found");
        add("lava_infused_redux.fe.cable_mode.round_robin", "Round-Robin");
        add("lava_infused_redux.fe.cable_mode.random_fill", "Random Fill");
        add("lava_infused_redux.fe.cable_mode_set", "Cable transfer mode: %s");

        // JEI categories and fuel tooltips
        add("lava_infused_redux.jei.category.fuels.base", "Lava-Infused Furnace Fuels");
        add("lava_infused_redux.jei.category.fuels.iron", "Iron Lava-Infused Furnace Fuels");
        add("lava_infused_redux.jei.category.fuels.gold", "Golden Lava-Infused Furnace Fuels");
        add("lava_infused_redux.jei.category.fuels.diamond", "Diamond Lava-Infused Furnace Fuels");
        add("lava_infused_redux.jei.category.crusher_fuels.base", "Crusher Fuels");
        add("lava_infused_redux.jei.category.crusher_fuels.iron", "Iron Crusher Fuels");
        add("lava_infused_redux.jei.category.crusher_fuels.gold", "Golden Crusher Fuels");
        add("lava_infused_redux.jei.category.crusher_fuels.diamond", "Diamond Crusher Fuels");
        add("lava_infused_redux.jei.category.infuser_fuels.base", "Infuser Fuels");
        add("lava_infused_redux.jei.category.infuser_fuels.iron", "Iron Infuser Fuels");
        add("lava_infused_redux.jei.category.infuser_fuels.gold", "Golden Infuser Fuels");
        add("lava_infused_redux.jei.category.infuser_fuels.diamond", "Diamond Infuser Fuels");
        add("lava_infused_redux.jei.fuel.base_time", "Base burn time: %s ticks");
        add("lava_infused_redux.jei.fuel.adjusted_time", "Burn time in this machine: %s ticks");
        add("lava_infused_redux.jei.fuel.items_per_fuel", "Items processed per fuel: %s");
        add("lava_infused_redux.jei.fuel.bonus_note", "Bonus fuel: runs %s%% faster and rolls bonus outputs");
        add("lava_infused_redux.jei.category.crushing", "Crushing");
        add("lava_infused_redux.jei.category.infusing", "Infusing");

        // JEI description pages (press i on an item): eight themed pages. The texts live
        // in JeiDescriptions so the lang entries and the pages' fallback text are the
        // same strings defined in exactly one place.
        JeiDescriptions.langEntries().forEach((suffix, text) ->
                add(JeiDescriptions.KEY_PREFIX + suffix, text));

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
        add("lava_infused_redux.configuration.furnaceCoalBonusBurnTicks", "Furnace Lava-Coal Burn (ticks)");
        add("lava_infused_redux.configuration.furnaceCoalBonusSpeedPercent", "Furnace Lava-Coal Speed Bonus (%)");
        add("lava_infused_redux.configuration.furnaceCoalBonusOutputChancePercent",
                "Furnace Lava-Coal Bonus Output (%)");
        add("lava_infused_redux.configuration.crushers", "Crushers");
        add("lava_infused_redux.configuration.baseCrusherSpeedPercent", "Base Crusher Speed (%)");
        add("lava_infused_redux.configuration.ironCrusherSpeedPercent", "Iron Crusher Speed (%)");
        add("lava_infused_redux.configuration.goldCrusherSpeedPercent", "Golden Crusher Speed (%)");
        add("lava_infused_redux.configuration.diamondCrusherSpeedPercent", "Diamond Crusher Speed (%)");
        add("lava_infused_redux.configuration.adjustCrusherFuelToSpeed", "Adjust Crusher Fuel to Speed");
        add("lava_infused_redux.configuration.crusherCoalBonusBurnTicks", "Crusher Lava-Coal Burn (ticks)");
        add("lava_infused_redux.configuration.crusherCoalBonusSpeedPercent", "Crusher Lava-Coal Speed Bonus (%)");
        add("lava_infused_redux.configuration.crusherCoalBonusOutputChancePercent",
                "Crusher Lava-Coal Bonus Output (%)");
        add("lava_infused_redux.configuration.infusers", "Infusers");
        add("lava_infused_redux.configuration.baseInfuserSpeedPercent", "Base Infuser Speed (%)");
        add("lava_infused_redux.configuration.ironInfuserSpeedPercent", "Iron Infuser Speed (%)");
        add("lava_infused_redux.configuration.goldInfuserSpeedPercent", "Golden Infuser Speed (%)");
        add("lava_infused_redux.configuration.diamondInfuserSpeedPercent", "Diamond Infuser Speed (%)");
        add("lava_infused_redux.configuration.adjustInfuserFuelToSpeed", "Adjust Infuser Fuel to Speed");
        add("lava_infused_redux.configuration.infuserCoalBonusBurnTicks", "Infuser Lava-Coal Burn (ticks)");
        add("lava_infused_redux.configuration.infuserCoalBonusSpeedPercent", "Infuser Lava-Coal Speed Bonus (%)");
        add("lava_infused_redux.configuration.infuserCoalBonusOutputChancePercent",
                "Infuser Lava-Coal Bonus Output (%)");
        add("lava_infused_redux.configuration.generators", "Generators");
        add("lava_infused_redux.configuration.baseGeneratorFePerTick", "Base Generator (FE/t)");
        add("lava_infused_redux.configuration.ironGeneratorFePerTick", "Iron Generator (FE/t)");
        add("lava_infused_redux.configuration.goldGeneratorFePerTick", "Golden Generator (FE/t)");
        add("lava_infused_redux.configuration.diamondGeneratorFePerTick", "Diamond Generator (FE/t)");
        add("lava_infused_redux.configuration.baseGeneratorTransferFePerTick", "Base Generator Transfer (FE/t)");
        add("lava_infused_redux.configuration.ironGeneratorTransferFePerTick", "Iron Generator Transfer (FE/t)");
        add("lava_infused_redux.configuration.goldGeneratorTransferFePerTick", "Golden Generator Transfer (FE/t)");
        add("lava_infused_redux.configuration.diamondGeneratorTransferFePerTick", "Diamond Generator Transfer (FE/t)");
        add("lava_infused_redux.configuration.baseGeneratorCoalBonusPercent", "Base Generator Lava-Coal Bonus (%)");
        add("lava_infused_redux.configuration.ironGeneratorCoalBonusPercent", "Iron Generator Lava-Coal Bonus (%)");
        add("lava_infused_redux.configuration.goldGeneratorCoalBonusPercent", "Golden Generator Lava-Coal Bonus (%)");
        add("lava_infused_redux.configuration.diamondGeneratorCoalBonusPercent", "Diamond Generator Lava-Coal Bonus (%)");
        add("lava_infused_redux.configuration.batteries", "Batteries");
        add("lava_infused_redux.configuration.baseBatteryCapacityFe", "Base Battery Capacity (FE)");
        add("lava_infused_redux.configuration.ironBatteryCapacityFe", "Iron Battery Capacity (FE)");
        add("lava_infused_redux.configuration.goldBatteryCapacityFe", "Golden Battery Capacity (FE)");
        add("lava_infused_redux.configuration.diamondBatteryCapacityFe", "Diamond Battery Capacity (FE)");
        add("lava_infused_redux.configuration.baseBatteryTransferFePerTick", "Base Battery Transfer (FE/t)");
        add("lava_infused_redux.configuration.ironBatteryTransferFePerTick", "Iron Battery Transfer (FE/t)");
        add("lava_infused_redux.configuration.goldBatteryTransferFePerTick", "Golden Battery Transfer (FE/t)");
        add("lava_infused_redux.configuration.diamondBatteryTransferFePerTick", "Diamond Battery Transfer (FE/t)");
        add("lava_infused_redux.configuration.cables", "Cables");
        add("lava_infused_redux.configuration.baseCableTransferFePerTick", "Base Cable Transfer (FE/t)");
        add("lava_infused_redux.configuration.ironCableTransferFePerTick", "Iron Cable Transfer (FE/t)");
        add("lava_infused_redux.configuration.goldCableTransferFePerTick", "Golden Cable Transfer (FE/t)");
        add("lava_infused_redux.configuration.diamondCableTransferFePerTick", "Diamond Cable Transfer (FE/t)");

        // /lavaconfig — chat control over every config option (see ModCommands)
        add("lava_infused_redux.command.config.header", "Lava Infused Redux config — sections:");
        add("lava_infused_redux.command.config.hint", "Browse with /lavaconfig list <section>, "
                + "view with /lavaconfig get <option>, change with /lavaconfig set <option> <value>.");
        add("lava_infused_redux.command.config.unknown", "Unknown option '%s'. "
                + "Use /lavaconfig list to see the sections.");
        add("lava_infused_redux.command.config.unknownsection", "Unknown section '%s'. "
                + "Use /lavaconfig list to see the sections.");
        add("lava_infused_redux.command.config.badvalue", "'%s' is not a valid value for %s.");
        add("lava_infused_redux.command.config.outofrange", "%s must be between %s and %s.");
        add("lava_infused_redux.command.config.changed", "%s set to %s (was %s). Applies immediately.");
        add("lava_infused_redux.command.config.reset", "%s reset to its default %s (was %s).");
        add("lava_infused_redux.command.config.default", "Default: %s");
        add("lava_infused_redux.command.config.range", "Allowed range: %s to %s");
        add("lava_infused_redux.command.config.usage", "Change with /lavaconfig set %s <value>, "
                + "or reset with /lavaconfig reset %s.");
    }

    /** Tier enum name -> vanilla-flavored adjective ("GOLD" -> "Golden"). */
    private static String tierAdjective(final String tier) {
        return switch (tier.toUpperCase(java.util.Locale.ROOT)) {
            case "GOLD" -> "Golden";
            default -> titleCase(tier.toLowerCase(java.util.Locale.ROOT));
        };
    }

    /** "raw material name" style id -> "Raw Material" display text. */
    private static String titleCase(final String material) {
        final StringBuilder out = new StringBuilder();
        for (final String part : material.split("[ _]")) {
            if (part.isEmpty()) {
                continue;
            }
            if (!out.isEmpty()) {
                out.append(' ');
            }
            out.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
        }
        return out.toString();
    }
}
