package com.skylark193.lava_infused_redux.compat.jei;

import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

/**
 * The text behind the mod's eight JEI description pages, in one place.
 *
 * <p>The same strings feed two consumers: the datagen language provider (they ship as
 * {@code lava_infused_redux.jei.desc.*} lang entries, so translations win when present)
 * and {@link #page(String, Object...)}, which builds the page Components with
 * {@code translatableWithFallback}.</p>
 *
 * <p>The fallback is not decorative: JEI flattens description Components into literal
 * text while it builds its recipe list (StringUtil.expandNewlines visits each Component
 * at registration time), so whatever {@code Language} resolves at that moment is baked
 * in for the whole session — and without a fallback, a key that is not resolvable then
 * renders as its own raw key forever. The fallback makes raw-key pages impossible.</p>
 */
public final class JeiDescriptions {
    /** Lang-key prefix shared with the datagen language provider. */
    public static final String KEY_PREFIX = "lava_infused_redux.jei.";

    /** Ordered suffix key -> English text; {@code .body} keys take {@code %s} slots. */
    private static final Map<String, String> TEXT = new LinkedHashMap<>();

    static {
        TEXT.put("desc.worldgen", "Lava-Infused Worldgen");
        TEXT.put("desc.worldgen.body",
                "Lava-Infused ores never add new veins: 25%% of every vanilla coal, redstone, lapis, "
                + "diamond, iron and gold vein attempt in the overworld places the glowing Lava-Infused "
                + "ore instead — same positions, sizes and rates.\n\n"
                + "Mining them behaves exactly like their vanilla counterpart: Silk Touch keeps the ore, "
                + "Fortune applies, and iron/gold ores drop their Raw Lava-Infused ore.\n\n"
                + "The Lava-Infused stone family forms its own glowing veins and only ever replaces "
                + "plain stone or deepslate. Retroactive generation for existing chunks can be enabled "
                + "in the config (all off by default).");
        TEXT.put("desc.chain", "Raw, Dust and Ingots");
        TEXT.put("desc.chain.body",
                "Lava-Infused iron and gold follow vanilla's raw-ore cycle, every step shown in JEI:\n\n"
                + "Ore block — drops Raw Lava-Infused ore (silk keeps the ore, Fortune boosts it); "
                + "crushes for 3 dust\n"
                + "Raw ore — smelt or blast into the ingot, or crush for 2 dust\n"
                + "Dust — smelt or blast into the ingot\n\n"
                + "9 ingots pack into a glowing storage block and unpack back. Crushers run on dust "
                + "recipes automatically — see the Crusher page.");
        TEXT.put("desc.furnace", "Lava-Infused Furnace");
        TEXT.put("desc.furnace.body",
                "Smelts at %s%% speed — every tier configurable; fuel burn scales with the speed by "
                + "default, so one coal still finishes 12 items.\n\n"
                + "Fueled with Lava-Infused Coal it runs %s%% faster while that fuel burns and rolls a "
                + "%s%% chance of a second output in the bonus slot beside the normal one.\n\n"
                + "Click the progress arrow in its GUI to see its recipes in JEI; click the flame to "
                + "see its fuels with live burn times.");
        TEXT.put("desc.crusher", "Lava-Infused Crusher");
        TEXT.put("desc.crusher.body",
                "Turns 1 raw ore into 2 dust at %s%% speed — configurable, and it keeps pace with the "
                + "same-tier furnace.\n\n"
                + "Fueled with Lava-Infused Coal it runs %s%% faster while that fuel burns and rolls a "
                + "%s%% chance of a second output in the bonus slot beside the normal one.\n\n"
                + "Raw ores and dusts from every mod are detected automatically, including 1:1 dust "
                + "conversions between this mod's dusts and another mod's. Lava-Infused ore blocks "
                + "crush for a bonus yield: 3 of their material (3 dust for iron/gold).\n\n"
                + "Hoppers feed ore in from above and pull dust out below (bonus slot first). Click the "
                + "arrow in its GUI to browse every crushing recipe; click the flame for its fuels.");
        TEXT.put("desc.infuser", "Lava-Infuser");
        TEXT.put("desc.infuser.body",
                "Infuses vanilla coal, iron, gold, redstone, lapis lazuli and diamond into their "
                + "Lava-Infused copies at %s%% speed — every tier configurable.\n\n"
                + "Deliberately slow: the base tier needs 40 seconds per item, so one coal finishes "
                + "2 infusions where a vanilla furnace smelts 8. Fuel burn scales with the speed by "
                + "default, so every tier still gets the same 2 infusions per coal.\n\n"
                + "Fueled with Lava-Infused Coal it runs %s%% faster while that fuel burns (its "
                + "extended burn time still applies) and rolls a %s%% chance of a second output in "
                + "the bonus slot beside the normal one.\n\n"
                + "Click the progress arrow in its GUI to see its recipes in JEI; click the flame to "
                + "see its fuels with live burn times.");
        TEXT.put("desc.fuel", "Bonus Fuel");
        TEXT.put("desc.fuel.body",
                "Lava-Infused Coal is this mod's bonus fuel. In vanilla furnaces it burns like normal "
                + "coal, for 12 items.\n\n"
                + "In this mod's machines it (values shown are the furnace family's):\n"
                + "— burns for %s items,\n"
                + "— runs the machine %s%% faster while that fuel burns,\n"
                + "— rolls a %s%% chance of a second output into the bonus slot for every finished "
                + "recipe.\n\n"
                + "Furnaces, crushers and infusers each have their own burn-time, speed and chance "
                + "config options (see /lavaconfig). Recipes only start while both output slots have "
                + "room, so bonus results are never voided.");
        TEXT.put("desc.tools", "Lava-Infused Tools");
        TEXT.put("desc.tools.body",
                "Every Lava-Infused tool keeps its vanilla tier's mining level and attack damage, but "
                + "gets:\n"
                + "— +50%% durability,\n"
                + "— +25%% mining speed,\n"
                + "— enchantability 22 (gold-tier) on every tier.\n\n"
                + "Crafted with vanilla's patterns from Lava-Infused materials (stone tier: "
                + "Lava-Infused Cobblestone or Cobbled Deepslate). Tools repair only with their "
                + "Lava-Infused material — and vanilla tools never accept Lava-Infused ones.");
        TEXT.put("desc.material", "Lava-Infused Materials");
        TEXT.put("desc.material.body",
                "Coal, redstone, lapis lazuli and diamond come from their Lava-Infused ores as glowing "
                + "copies of the vanilla items.\n\n"
                + "9 pack into a storage block and unpack back to 9. Ores smelt to the item at vanilla "
                + "XP, and a Crusher turns an ore block into 3 — more total yield per vein, at the "
                + "cost of the furnace XP.\n\n"
                + "Lava-Infused Coal has a second job: it is the mod's bonus fuel — see its page.");
        TEXT.put("desc.stone", "Lava-Infused Stone");
        TEXT.put("desc.stone.body",
                "The glowing stone family: Lava-Infused Stone, Cobblestone, Deepslate and Cobbled "
                + "Deepslate form their own veins in place of plain stone, and drop each other like "
                + "their vanilla counterparts (the stone→cobble step included).\n\n"
                + "Lava-Infused Smooth Stone is the crafting heart of the Forge Energy machinery — "
                + "generators, batteries and cables are built around it. Cobblestone and Cobbled "
                + "Deepslate stand in for vanilla's when crafting Lava-Infused tools.\n\n"
                + "Retroactive generation for chunks you have already visited can be enabled in the "
                + "config (off by default).");
        TEXT.put("desc.generator", "Lava-Infused Generator");
        TEXT.put("desc.generator.body",
                "Burns any furnace fuel at its normal burn time and generates %s FE per tick — each "
                + "tier doubles the one below, every value configurable.\n\n"
                + "Lava-Infused Coal is the best fuel here: it generates %s%% more power and burns "
                + "%s%% longer.\n\n"
                + "Its GUI loads fuel and manages the six faces (right-clicking or left-clicking a "
                + "face in the world with a wrench cycles it too); hoppers can feed fuel from any "
                + "side. A generator is a source "
                + "only: faces output energy by default and cycle Out ⇄ Off — no face ever accepts "
                + "energy, so generators can never be back-fed or backfeed each other. The GUI "
                + "prints remaining burn time beside the flame.\n\n"
                + "The internal buffer holds %s FE (ten ticks of transfer); burning pauses while it "
                + "is full. Stored FE and "
                + "the face setup ride on the drop when you break the generator, and return when you "
                + "place it again. Numbers follow the config — run /jei reload after changing it.");
        TEXT.put("desc.battery", "Lava-Infused Battery");
        TEXT.put("desc.battery.body",
                "Stores up to %s FE and moves up to %s FE per tick — capacity and rate double per "
                + "tier and are configurable.\n\n"
                + "Every face starts as In/Out — receiving and answering extraction, never actively "
                + "pushing; the GUI's side configuration fly-out (or a wrench right- or left-click "
                + "on the face) cycles each face In/Out → Off → In → Out. An Out face actively feeds "
                + "adjacent machines, cables and other batteries; the GUI's slot charges any item "
                + "that stores "
                + "Forge Energy, at up to the tier's transfer rate.\n\n"
                + "Batteries charge batteries: set a battery's far-side face to Out and it relays "
                + "energy between networks — generators → battery → cables → battery → machines. "
                + "Every hop is capped by the transfer rate, so linked batteries equalise instead "
                + "of circulating energy around a loop.\n\n"
                + "Stored energy shows in the bolt on every face, and both it and the face setup ride "
                + "on the drop when you break a battery, returning where you place it. Numbers follow "
                + "the config — run /jei reload after changing it.");
        TEXT.put("desc.wrench", "Lava-Infused Wrench");
        TEXT.put("desc.wrench.body",
                "The wrench services this mod's Forge Energy machinery — crafted from four "
                + "Lava-Infused Iron Ingots laid out in a Y.\n\n"
                + "Right-click a generator or battery face with it to cycle that face's energy "
                + "role (a plain right-click still opens the GUI, and a wrench left-click on a "
                + "face cycles it too, without ever mining the machine); right-click a cable to "
                + "cycle the whole connected run's transfer mode.\n\n"
                + "Sneak-right-click with the wrench to break any FE machine or cable instantly — "
                + "stored FE and face setups ride the drop as usual.\n\n"
                + "The wrench is recognised through shared wrench tags, so other mods' wrenches "
                + "configure these machines, and this one configures theirs.");
        TEXT.put("desc.cable", "Lava-Infused Energy Cable");
        TEXT.put("desc.cable.body",
                "Carries up to %s FE per tick between the blocks it touches — each tier doubles the "
                + "one below, and the limit is configurable.\n\n"
                + "Right-click any cable with a wrench to cycle the whole connected run's transfer "
                + "mode at once — First Found, Round-Robin or Random Fill — and cables you place "
                + "join the mode of the run they join. Sneak-right-click with a wrench breaks the "
                + "cable instantly.\n\n"
                + "A connected run of cables shares one energy buffer: every cable in the run adds "
                + "2× its transfer rate to the pool, producers deposit into it, and while it holds "
                + "anything the run spends it each tick toward every attached consumer — long runs "
                + "ride out bursts without a battery at every drop-off. Energy never bounces "
                + "face-to-face inside a run, generators refuse every incoming insert, and only "
                + "real consumers (batteries, other mods' machines) absorb energy, so cable rings "
                + "are harmless. The buffer survives chunk unloads, and splits and merges conserve "
                + "it.\n\n"
                + "Numbers follow the config — run /jei reload after changing it.");
    }

    private JeiDescriptions() {
    }

    /** The page texts, for the datagen language provider to emit as lang entries. */
    public static Map<String, String> langEntries() {
        return TEXT;
    }

    /**
     * Title + body Components for one page, always renderable even without the lang file.
     * The body carries no colour on purpose: JEI renders description pages on its light
     * grey panel, so the default black text is the readable choice (GRAY was near-invisible
     * there, and gold titles already carry the accent).
     */
    public static Component[] page(final String suffixKey, final Object... bodyArgs) {
        return new Component[]{
                Component.translatableWithFallback(KEY_PREFIX + suffixKey, TEXT.get(suffixKey))
                        .withStyle(ChatFormatting.GOLD),
                Component.translatableWithFallback(KEY_PREFIX + suffixKey + ".body",
                                TEXT.get(suffixKey + ".body"), bodyArgs),
        };
    }
}
