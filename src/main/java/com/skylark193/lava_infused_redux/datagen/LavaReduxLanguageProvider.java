package com.skylark193.lava_infused_redux.datagen;

import com.skylark193.lava_infused_redux.LavaInfusedRedux;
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

        // crushers
        add("block.lava_infused_redux.lava_crusher", "Lava-Infused Crusher");
        add("block.lava_infused_redux.lava_crusher_iron", "Iron Lava-Infused Crusher");
        add("block.lava_infused_redux.lava_crusher_gold", "Golden Lava-Infused Crusher");
        add("block.lava_infused_redux.lava_crusher_diamond", "Diamond Lava-Infused Crusher");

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

        // Jade tooltips
        add("lava_infused_redux.jade.speed", "Smelting speed: %s%%");
        add("lava_infused_redux.jade.items_left", "Items left to smelt: %s");
        add("lava_infused_redux.jade.fuel_time", "Fuel remaining: %ss");
        add("lava_infused_redux.jade.crusher.speed", "Crushing speed: %s%%");
        add("lava_infused_redux.jade.crusher.items_left", "Items left to crush: %s");
        add("lava_infused_redux.jade.crusher.fuel_time", "Fuel remaining: %ss");

        // JEI categories and fuel tooltips
        add("lava_infused_redux.jei.category.fuels.base", "Lava-Infused Furnace Fuels");
        add("lava_infused_redux.jei.category.fuels.iron", "Iron Lava-Infused Furnace Fuels");
        add("lava_infused_redux.jei.category.fuels.gold", "Golden Lava-Infused Furnace Fuels");
        add("lava_infused_redux.jei.category.fuels.diamond", "Diamond Lava-Infused Furnace Fuels");
        add("lava_infused_redux.jei.category.crusher_fuels.base", "Crusher Fuels");
        add("lava_infused_redux.jei.category.crusher_fuels.iron", "Iron Crusher Fuels");
        add("lava_infused_redux.jei.category.crusher_fuels.gold", "Golden Crusher Fuels");
        add("lava_infused_redux.jei.category.crusher_fuels.diamond", "Diamond Crusher Fuels");
        add("lava_infused_redux.jei.fuel.base_time", "Base burn time: %s ticks");
        add("lava_infused_redux.jei.fuel.adjusted_time", "Burn time in this machine: %s ticks");
        add("lava_infused_redux.jei.fuel.items_per_fuel", "Items processed per fuel: %s");
        add("lava_infused_redux.jei.fuel.bonus_note", "Bonus fuel: runs %s%% faster and rolls bonus outputs");
        add("lava_infused_redux.jei.category.crushing", "Crushing");

        // JEI description pages (press i on an item): seven themed pages
        add("lava_infused_redux.jei.desc.worldgen", "Lava-Infused Worldgen");
        add("lava_infused_redux.jei.desc.worldgen.body",
                "Lava-Infused ores never add new veins: 25%% of every vanilla coal, redstone, lapis, diamond, iron and gold vein attempt in the overworld places the glowing Lava-Infused ore instead — same positions, sizes and rates.\n\nMining them behaves exactly like their vanilla counterpart: Silk Touch keeps the ore, Fortune applies, and iron/gold ores drop their Raw Lava-Infused ore.\n\nThe Lava-Infused stone family forms its own glowing veins and only ever replaces plain stone or deepslate. Retroactive generation for existing chunks can be enabled in the config (all off by default).");
        add("lava_infused_redux.jei.desc.chain", "Raw, Dust and Ingots");
        add("lava_infused_redux.jei.desc.chain.body",
                "Lava-Infused iron and gold follow vanilla's raw-ore cycle, every step shown in JEI:\n\nOre block — drops Raw Lava-Infused ore (silk keeps the ore, Fortune boosts it); crushes for 3 dust\nRaw ore — smelt or blast into the ingot, or crush for 2 dust\nDust — smelt or blast into the ingot\n\n9 ingots pack into a glowing storage block and unpack back. Crushers run on dust recipes automatically — see the Crusher page.");
        add("lava_infused_redux.jei.desc.furnace", "Lava-Infused Furnace");
        add("lava_infused_redux.jei.desc.furnace.body",
                "Smelts at %s%% speed — every tier configurable; fuel burn scales with the speed by default, so one coal still finishes 12 items.\n\nFueled with Lava-Infused Coal it runs %s%% faster while that fuel burns and rolls a %s%% chance of a second output in the bonus slot beside the normal one.\n\nClick the progress arrow in its GUI to see its recipes in JEI; click the flame to see its fuels with live burn times.");
        add("lava_infused_redux.jei.desc.crusher", "Lava-Infused Crusher");
        add("lava_infused_redux.jei.desc.crusher.body",
                "Turns 1 raw ore into 2 dust at %s%% speed — configurable, and it keeps pace with the same-tier furnace.\n\nRaw ores and dusts from every mod are detected automatically, including 1:1 dust conversions between this mod's dusts and another mod's. Lava-Infused ore blocks crush for a bonus yield: 3 of their material (3 dust for iron/gold).\n\nHoppers feed ore in from above and pull dust out below (bonus slot first). Click the arrow in its GUI to browse every crushing recipe; click the flame for its fuels.");
        add("lava_infused_redux.jei.desc.fuel", "Bonus Fuel");
        add("lava_infused_redux.jei.desc.fuel.body",
                "Lava-Infused Coal is this mod's bonus fuel. In vanilla furnaces it burns like normal coal, for 12 items.\n\nIn Lava-Infused furnaces and crushers it:\n— burns for %s items,\n— runs the machine %s%% faster while that fuel burns,\n— rolls a %s%% chance of a second output into the bonus slot for every finished recipe.\n\nRecipes only start while both output slots have room, so bonus results are never voided.");
        add("lava_infused_redux.jei.desc.tools", "Lava-Infused Tools");
        add("lava_infused_redux.jei.desc.tools.body",
                "Every Lava-Infused tool keeps its vanilla tier's mining level and attack damage, but gets:\n— +50%% durability,\n— +25%% mining speed,\n— enchantability 22 (gold-tier) on every tier.\n\nCrafted with vanilla's patterns from Lava-Infused materials (stone tier: Lava-Infused Cobblestone or Cobbled Deepslate). Tools repair only with their Lava-Infused material — and vanilla tools never accept Lava-Infused ones.");
        add("lava_infused_redux.jei.desc.material", "Lava-Infused Materials");
        add("lava_infused_redux.jei.desc.material.body",
                "Coal, redstone, lapis lazuli and diamond come from their Lava-Infused ores as glowing copies of the vanilla items.\n\n9 pack into a storage block and unpack back to 9. Ores smelt to the item at vanilla XP, and a Crusher turns an ore block into 3 — more total yield per vein, at the cost of the furnace XP.\n\nLava-Infused Coal has a second job: it is the mod's bonus fuel — see its page.");

        // player-facing info lines appended to every mod item's tooltip (inventories and JEI)
        add("lava_infused_redux.tooltip.stone.glow", "Glows with light level 4");
        add("lava_infused_redux.tooltip.cobble.smelt", "Smelts into %s; glows with light level 4");
        add("lava_infused_redux.tooltip.ore.replaces", "Replaces 25%% of vanilla %s veins in the overworld");
        add("lava_infused_redux.tooltip.ore.drops", "Drops %s — Silk Touch keeps the ore, Fortune applies");
        add("lava_infused_redux.tooltip.ore.process", "Smelt for 1 %s, or crush the ore block into 3 %s");
        add("lava_infused_redux.tooltip.storage", "Glows with light level 4; packs 9 items into a block and unpacks back");
        add("lava_infused_redux.tooltip.raw.cook", "Smelts or blasts into %s");
        add("lava_infused_redux.tooltip.raw.crush", "Crushes into 2 %s");
        add("lava_infused_redux.tooltip.dust.cook", "Smelts or blasts into %s");
        add("lava_infused_redux.tooltip.dust.made", "Made by crushing %s (one ore into two dust)");
        add("lava_infused_redux.tooltip.tool", "Lava-Infused tier: +50%% durability, +25%% mining speed, enchantability 22");
        add("lava_infused_redux.tooltip.tool.level", "Mines at the vanilla %s tier; repairs only with Lava-Infused materials");
        add("lava_infused_redux.tooltip.furnace.speed", "Smelts at %s%% speed (configurable)");
        add("lava_infused_redux.tooltip.furnace.bonus", "Bonus output slot: fueled with Lava-Infused Coal, %s%% chance of extra output");
        add("lava_infused_redux.tooltip.furnace.jei", "In its GUI: click the progress arrow for recipes, the flame for fuels (JEI)");
        add("lava_infused_redux.tooltip.crusher.speed", "Crushes 1 raw ore into 2 dust at %s%% speed (configurable)");
        add("lava_infused_redux.tooltip.crusher.hopper", "Hoppers feed ore in and pull dust out; the bonus slot drains first");
        add("lava_infused_redux.tooltip.crusher.jei", "In its GUI: click the progress arrow for crushing recipes, the flame for fuels (JEI)");
        add("lava_infused_redux.tooltip.coal.vanilla", "Fuel for %s items in vanilla furnaces");
        add("lava_infused_redux.tooltip.coal.bonus", "In mod machines: fuel for %s items, +%s%% speed while burning, %s%% bonus output roll");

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
        add("lava_infused_redux.configuration.crushers", "Crushers");
        add("lava_infused_redux.configuration.baseCrusherSpeedPercent", "Base Crusher Speed (%)");
        add("lava_infused_redux.configuration.ironCrusherSpeedPercent", "Iron Crusher Speed (%)");
        add("lava_infused_redux.configuration.goldCrusherSpeedPercent", "Golden Crusher Speed (%)");
        add("lava_infused_redux.configuration.diamondCrusherSpeedPercent", "Diamond Crusher Speed (%)");
        add("lava_infused_redux.configuration.adjustCrusherFuelToSpeed", "Adjust Crusher Fuel to Speed");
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
